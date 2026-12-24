package com.lis.service;

import com.lis.controller.CollectorResultController.CollectorResultItem;
import com.lis.controller.CollectorResultController.CollectorResultRequest;
import com.lis.controller.CollectorResultController.CollectorImageItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;
import java.util.Base64;

@Service
public class CollectorIngestionService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ReferenceRangeService referenceRangeService;

    @Transactional
    public Map<String, Object> ingest(CollectorResultRequest request) {
        Map<String, Object> response = new LinkedHashMap<>();
        if (request == null) {
            response.put("success", false);
            response.put("message", "request body is required");
            return response;
        }
        Integer resolvedInstrumentId = resolveInstrumentId(request);
        if (resolvedInstrumentId == null) {
            response.put("success", false);
            response.put("message", StringUtils.hasText(request.getInstrumentMatchCode())
                    ? "instrument match code not found: " + request.getInstrumentMatchCode()
                    : "instrument match code or instrument id is required");
            return response;
        }
        request.setSbDjid(resolvedInstrumentId);

        String eventId = StringUtils.hasText(request.getEventId())
                ? request.getEventId().trim()
                : UUID.randomUUID().toString();
        List<Map<String, Object>> existingEvents = jdbcTemplate.queryForList(
                "SELECT e.status, e.message, e.cjid, e.brxx_id, e.sample_no, z.brxm " +
                        "FROM sys_cj_event e LEFT JOIN sys_cjysz_zb z ON z.cjid = e.cjid " +
                        "WHERE e.event_id = ? LIMIT 1",
                eventId
        );
        Map<String, Object> existing = existingEvents.isEmpty() ? null : existingEvents.get(0);
        boolean duplicate = existing != null;
        Long existingCjid = duplicate && existing.get("cjid") != null
                ? ((Number) existing.get("cjid")).longValue()
                : null;
        Integer existingBrxxId = duplicate && existing.get("brxx_id") != null
                ? ((Number) existing.get("brxx_id")).intValue()
                : null;
        String existingSampleNo = duplicate && existing.get("sample_no") != null
                ? String.valueOf(existing.get("sample_no"))
                : null;
        if (!StringUtils.hasText(request.getSampleNo()) && StringUtils.hasText(existingSampleNo)) {
            request.setSampleNo(existingSampleNo);
        }
        if (duplicate && !StringUtils.hasText(request.getPatientName()) && existing.get("brxm") != null) {
            request.setPatientName(String.valueOf(existing.get("brxm")));
        }

        List<CollectorResultItem> results = request.getResults() == null ? Collections.emptyList() : request.getResults();
        LocalDateTime testTime = request.getTestTime() == null ? LocalDateTime.now() : request.getTestTime();
        ChannelMap channelMap = loadChannelMap(request.getSbDjid());
        Integer brxxId = resolveSample(request, testTime);
        if (brxxId == null && existingBrxxId != null) {
            brxxId = existingBrxxId;
        }
        if (brxxId == null && StringUtils.hasText(request.getSampleNo())) {
            brxxId = ensurePendingSample(request, testTime);
        }
        int matchedCount = 0;
        int lockedCount = 0;
        List<String> unmatchedChannels = new ArrayList<>();
        boolean businessResultsLocked = brxxId != null
                && isBusinessResultLocked(brxxId, request.getSbDjid());
        long cjid = existingCjid != null
                ? updateExistingRawMaster(existingCjid, request, testTime)
                : upsertRawMaster(request, testTime);

        Map<String, Integer> sourceKeyOccurrences = new HashMap<>();
        int sourceOrder = 0;
        for (CollectorResultItem item : results) {
            ChannelDefinition channel = resolveChannel(channelMap, item);
            Integer xmid = channel == null ? null : channel.xmid;
            if (channel != null) matchedCount++;
            else unmatchedChannels.add(firstText(item.getChannelCode(), item.getChannelName()));

            sourceOrder++;
            String sourceKey = buildRawSourceKey(item, sourceOrder, sourceKeyOccurrences);
            long detailId = upsertRawDetail(cjid, xmid, item, sourceOrder, sourceKey);
            if (brxxId != null && channel != null) {
                if (businessResultsLocked) {
                    lockedCount++;
                } else {
                    upsertBusinessResult(brxxId, channel, item, testTime, detailId);
                }
            }
        }
        if (brxxId != null) {
            jdbcTemplate.update(
                    "UPDATE bgxt_brxx SET jyrq = ?, sb_djid = COALESCE(sb_djid, ?), " +
                            "ybzt = CASE WHEN ybzt IS NULL OR ybzt < 4 THEN 4 ELSE ybzt END " +
                            "WHERE brxx_id = ?",
                    Timestamp.valueOf(testTime),
                    request.getSbDjid(),
                    brxxId
            );
        }
        int imagesStored = storeImages(request, eventId, cjid, brxxId);

        String message;
        boolean sampleMatched = brxxId != null;
        if (!sampleMatched) {
            message = StringUtils.hasText(request.getSampleNo())
                    ? "raw data saved, but sample not found: " + request.getSampleNo()
                    : "raw data saved, but sample is unbound";
        } else if (matchedCount == 0 && !results.isEmpty()) {
            message = "sample matched, but no channel was recognized";
        } else if (lockedCount > 0) {
            message = "raw data saved, but " + lockedCount
                    + " reviewed result(s) were not overwritten";
        } else if (!unmatchedChannels.isEmpty()) {
            message = "saved with unmatched channels: " + String.join(", ", unmatchedChannels);
        } else {
            message = "saved";
        }

        if (duplicate) {
            jdbcTemplate.update(
                    "UPDATE sys_cj_event SET sb_djid = ?, sample_no = ?, brxx_id = ?, cjid = ?, " +
                            "status = ?, message = ?, test_time = ? WHERE event_id = ?",
                    request.getSbDjid(),
                    request.getSampleNo(),
                    brxxId,
                    cjid,
                    sampleMatched ? "SUCCESS" : "PARTIAL",
                    message,
                    Timestamp.valueOf(testTime),
                    eventId
            );
        } else {
            jdbcTemplate.update(
                    "INSERT INTO sys_cj_event (event_id, sb_djid, sample_no, brxx_id, cjid, status, message, test_time) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                    eventId,
                    request.getSbDjid(),
                    request.getSampleNo(),
                    brxxId,
                    cjid,
                    sampleMatched ? "SUCCESS" : "PARTIAL",
                    message,
                    Timestamp.valueOf(testTime)
            );
        }

        response.put("success", true);
        response.put("duplicate", duplicate);
        response.put("eventId", eventId);
        response.put("sbDjid", resolvedInstrumentId);
        response.put("instrumentMatchCode", request.getInstrumentMatchCode());
        response.put("sampleMatched", sampleMatched);
        response.put("brxxId", brxxId);
        response.put("rawCjid", cjid);
        response.put("matchedCount", matchedCount);
        response.put("lockedCount", lockedCount);
        response.put("totalCount", results.size());
        response.put("unmatchedChannels", unmatchedChannels);
        response.put("imagesStored", imagesStored);
        response.put("message", message);
        return response;
    }

    private Integer resolveInstrumentId(CollectorResultRequest request) {
        if (StringUtils.hasText(request.getInstrumentMatchCode())) {
            List<Integer> ids = jdbcTemplate.queryForList(
                    "SELECT sb_djid FROM sys_sbdjb WHERE yqdzbm = ? AND (tybz = 0 OR tybz IS NULL) LIMIT 1",
                    Integer.class,
                    request.getInstrumentMatchCode().trim()
            );
            return ids.isEmpty() ? null : ids.get(0);
        }
        return request.getSbDjid();
    }

    public List<Map<String, Object>> listImages(String eventId) {
        if (!StringUtils.hasText(eventId)) {
            return Collections.emptyList();
        }
        return jdbcTemplate.queryForList(
                "SELECT id, event_id AS eventId, cjid, brxx_id AS brxxId, sb_djid AS sbDjid, " +
                        "sample_no AS sampleNo, channel_code AS channelCode, channel_name AS channelName, " +
                        "image_type AS imageType, format, content_type AS contentType, image_size AS imageSize, " +
                        "created_at AS createdAt FROM sys_cj_image WHERE event_id = ? ORDER BY id",
                eventId.trim()
        );
    }

    public List<Map<String, Object>> listSampleImages(Integer brxxId) {
        if (brxxId == null) {
            return Collections.emptyList();
        }
        List<String> eventIds = jdbcTemplate.queryForList(
                "SELECT e.event_id FROM sys_cj_event e " +
                        "WHERE e.brxx_id = ? " +
                        "AND EXISTS (SELECT 1 FROM sys_cj_image i WHERE i.event_id = e.event_id) " +
                        "ORDER BY COALESCE(e.test_time, e.created_at) DESC, e.updated_at DESC LIMIT 1",
                String.class,
                brxxId
        );
        return eventIds.isEmpty() ? Collections.emptyList() : listImages(eventIds.get(0));
    }

    public List<Map<String, Object>> listUnbound(Integer sbDjid, String date) {
        String sql = "SELECT z.cjid, COALESCE(NULLIF(z.sample_no, ''), " +
                "(SELECT NULLIF(e.sample_no, '') FROM sys_cj_event e " +
                " WHERE e.cjid = z.cjid AND e.brxx_id IS NULL ORDER BY e.id DESC LIMIT 1)) AS sampleNo, " +
                "z.brxm AS patientName, " +
                "z.cjrq AS collectTime, z.sb_djid AS sbDjid, s.sbmc AS instrumentName, " +
                "s.yqdzbm AS instrumentMatchCode, " +
                "(SELECT COUNT(*) FROM sys_cjysz_mx m WHERE m.cjid = z.cjid) AS itemCount, " +
                "(SELECT COUNT(*) FROM sys_cj_image i WHERE i.cjid = z.cjid) AS imageCount, " +
                "(SELECT MAX(e.event_id) FROM sys_cj_event e WHERE e.cjid = z.cjid AND e.brxx_id IS NULL) AS eventId " +
                "FROM sys_cjysz_zb z " +
                "LEFT JOIN sys_sbdjb s ON s.sb_djid = z.sb_djid " +
                "WHERE EXISTS (SELECT 1 FROM sys_cj_event e WHERE e.cjid = z.cjid AND e.brxx_id IS NULL) ";
        List<Object> params = new ArrayList<>();
        if (sbDjid != null) {
            sql += "AND z.sb_djid = ? ";
            params.add(sbDjid);
        }
        if (StringUtils.hasText(date)) {
            sql += "AND DATE(z.cjrq) = DATE(?) ";
            params.add(date.trim());
        }
        sql += "ORDER BY z.cjrq DESC, z.cjid DESC";
        return jdbcTemplate.queryForList(sql, params.toArray());
    }

    public Map<String, Object> getUnboundDetail(Long cjid) {
        Map<String, Object> response = new LinkedHashMap<>();
        if (cjid == null) {
            response.put("success", false);
            response.put("message", "未绑定样本编号不能为空");
            return response;
        }

        List<Map<String, Object>> masters = jdbcTemplate.queryForList(
                "SELECT z.cjid, COALESCE(NULLIF(z.sample_no, ''), " +
                        "(SELECT NULLIF(e.sample_no, '') FROM sys_cj_event e " +
                        " WHERE e.cjid = z.cjid AND e.brxx_id IS NULL ORDER BY e.id DESC LIMIT 1)) AS sampleNo, " +
                        "z.brxm AS patientName, z.cjrq AS collectTime, " +
                        "z.sb_djid AS sbDjid, s.sbmc AS instrumentName, s.yqdzbm AS instrumentMatchCode " +
                        "FROM sys_cjysz_zb z LEFT JOIN sys_sbdjb s ON s.sb_djid = z.sb_djid " +
                        "WHERE z.cjid = ? LIMIT 1",
                cjid
        );
        if (masters.isEmpty()) {
            response.put("success", false);
            response.put("message", "未找到对应的仪器数据");
            return response;
        }

        Integer sbDjid = masters.get(0).get("sb_djid") instanceof Number
                ? ((Number) masters.get(0).get("sb_djid")).intValue()
                : null;
        List<Map<String, Object>> results = jdbcTemplate.queryForList(
                "SELECT m.id AS detailId, m.xmid, " +
                        "COALESCE(NULLIF(jf.xmdm, ''), CAST(m.xmid AS CHAR)) AS channelCode, " +
                        "COALESCE(jf.xmzwmc, '') AS channelName, COALESCE(m.jyjg, '') AS resultValue, " +
                        "COALESCE(jf.xmdw, '') AS unit, COALESCE(m.mgd, '') AS mgd, " +
                        "COALESCE(m.od, '') AS od, COALESCE(m.cut_off, '') AS cutOff, " +
                        "(SELECT ckz FROM sys_xmckz WHERE xmid = m.xmid " +
                        "ORDER BY CASE WHEN sb_djid = ? THEN 0 ELSE 1 END LIMIT 1) AS referenceRange " +
                        "FROM sys_cjysz_mx m LEFT JOIN sys_jyxm_full jf ON jf.xmid = m.xmid " +
                        "WHERE m.cjid = ? ORDER BY m.id",
                sbDjid,
                cjid
        );
        List<Map<String, Object>> images = jdbcTemplate.queryForList(
                "SELECT i.id, i.channel_code AS channelCode, " +
                        "CASE i.channel_code " +
                        "WHEN '12003' THEN '白细胞直方图' " +
                        "WHEN '12053' THEN '红细胞直方图' " +
                        "WHEN '12103' THEN '血小板直方图' " +
                        "ELSE i.channel_name END AS channelName, " +
                        "i.image_type AS imageType, i.format, i.content_type AS contentType, i.image_size AS imageSize " +
                        "FROM sys_cj_image i " +
                        "JOIN (SELECT channel_code, MAX(id) AS max_id FROM sys_cj_image " +
                        "WHERE cjid = ? GROUP BY channel_code) latest ON latest.max_id = i.id " +
                        "ORDER BY i.id",
                cjid
        );

        response.put("success", true);
        response.put("master", masters.get(0));
        response.put("results", results);
        response.put("images", images);
        return response;
    }

    @Transactional
    public Map<String, Object> bindUnbound(Long cjid, String barcode, String operatorName) {
        Map<String, Object> response = new LinkedHashMap<>();
        if (cjid == null || !StringUtils.hasText(barcode)) {
            response.put("success", false);
            response.put("message", "未绑定样本和条码号不能为空");
            return response;
        }

        String code = barcode.trim();
        List<Map<String, Object>> rawRows = jdbcTemplate.queryForList(
                "SELECT cjid, sb_djid, cjrq FROM sys_cjysz_zb WHERE cjid = ? LIMIT 1",
                cjid
        );
        if (rawRows.isEmpty()) {
            response.put("success", false);
            response.put("message", "未找到对应的仪器原始数据");
            return response;
        }
        Map<String, Object> raw = rawRows.get(0);
        Integer sbDjid = ((Number) raw.get("sb_djid")).intValue();
        Object rawTime = raw.get("cjrq");
        LocalDateTime testTime = rawTime instanceof Timestamp
                ? ((Timestamp) rawTime).toLocalDateTime()
                : LocalDateTime.now();

        List<Map<String, Object>> samples = jdbcTemplate.queryForList(
                "SELECT brxx_id, brxx_tmh, syh, brxm FROM bgxt_brxx " +
                        "WHERE brxx_tmh = ? OR syh = ? " +
                        "ORDER BY CASE WHEN brxx_tmh = ? THEN 0 ELSE 1 END, brxx_id DESC LIMIT 1",
                code,
                code,
                code
        );
        if (samples.isEmpty()) {
            response.put("success", false);
            response.put("message", "条码号未匹配到样本: " + code);
            return response;
        }
        Map<String, Object> sample = samples.get(0);
        int brxxId = ((Number) sample.get("brxx_id")).intValue();
        String patientName = text(sample.get("brxm"));

        ChannelMap channelMap = loadChannelMap(sbDjid);
        List<Map<String, Object>> details = jdbcTemplate.queryForList(
                "SELECT m.id AS detailId, m.xmid, m.jyjg, m.mgd, m.od, m.cut_off, " +
                        "jf.xmdm, jf.xmzwmc, jf.xmdw " +
                        "FROM sys_cjysz_mx m " +
                        "LEFT JOIN sys_jyxm_full jf ON jf.xmid = m.xmid " +
                        "WHERE m.cjid = ? ORDER BY m.id",
                cjid
        );

        int boundCount = 0;
        LinkedHashSet<Integer> boundXmids = new LinkedHashSet<>();
        for (Map<String, Object> detail : details) {
            CollectorResultItem item = new CollectorResultItem();
            item.setChannelCode(text(detail.get("xmdm")));
            item.setChannelName(text(detail.get("xmzwmc")));
            item.setValue(text(detail.get("jyjg")));
            item.setUnit(text(detail.get("xmdw")));
            item.setMgd(text(detail.get("mgd")));
            item.setOd(text(detail.get("od")));
            item.setCutOff(text(detail.get("cut_off")));

            ChannelDefinition channel;
            Object xmidValue = detail.get("xmid");
            if (xmidValue instanceof Number) {
                channel = new ChannelDefinition();
                channel.xmid = ((Number) xmidValue).intValue();
                channel.sbDjid = sbDjid;
                channel.itemCode = item.getChannelCode();
                channel.itemName = item.getChannelName();
                channel.unit = item.getUnit();
            } else {
                channel = resolveChannel(channelMap, item);
            }
            if (channel == null) {
                continue;
            }
            long detailId = ((Number) detail.get("detailId")).longValue();
            upsertBusinessResult(brxxId, channel, item, testTime, detailId);
            boundXmids.add(channel.xmid);
            boundCount++;
        }

        if (!boundXmids.isEmpty()) {
            String placeholders = boundXmids.stream().map(ignored -> "?").collect(java.util.stream.Collectors.joining(","));
            List<Object> cleanupArgs = new ArrayList<>();
            cleanupArgs.add(brxxId);
            cleanupArgs.addAll(boundXmids);
            jdbcTemplate.update(
                    "DELETE FROM bgxt_jyjg WHERE brxx_id = ? AND cjmxid IS NULL " +
                            "AND (jyjg IS NULL OR TRIM(jyjg) = '') AND xmdm NOT IN (" + placeholders + ")",
                    cleanupArgs.toArray()
            );
        }

        jdbcTemplate.update(
                "UPDATE sys_cjysz_zb SET sample_no = ?, brxm = ? WHERE cjid = ?",
                code,
                patientName,
                cjid
        );
        jdbcTemplate.update(
                "UPDATE bgxt_brxx SET jyrq = ?, sb_djid = COALESCE(sb_djid, ?), " +
                        "ybzt = CASE WHEN ybzt IS NULL OR ybzt < 4 THEN 4 ELSE ybzt END " +
                        "WHERE brxx_id = ?",
                Timestamp.valueOf(testTime),
                sbDjid,
                brxxId
        );
        jdbcTemplate.update(
                "UPDATE sys_cj_event SET sample_no = ?, brxx_id = ?, status = 'SUCCESS', " +
                        "message = CONCAT('bound by barcode: ', ?) WHERE cjid = ?",
                code,
                brxxId,
                StringUtils.hasText(operatorName) ? operatorName.trim() : "collector",
                cjid
        );
        jdbcTemplate.update(
                "UPDATE sys_cj_image SET brxx_id = ?, sample_no = ? WHERE cjid = ?",
                brxxId,
                code,
                cjid
        );

        response.put("success", true);
        response.put("message", "绑定成功");
        response.put("cjid", cjid);
        response.put("brxxId", brxxId);
        response.put("barcode", code);
        response.put("patientName", patientName);
        response.put("boundItems", boundCount);
        response.put("totalItems", details.size());
        return response;
    }

    @Transactional
    public Map<String, Object> unbindSample(Integer brxxId, String operatorName) {
        Map<String, Object> response = new LinkedHashMap<>();
        if (brxxId == null) {
            response.put("success", false);
            response.put("message", "样本ID不能为空");
            return response;
        }

        List<Long> cjids = jdbcTemplate.queryForList(
                "SELECT DISTINCT e.cjid FROM sys_cj_event e " +
                        "WHERE e.brxx_id = ? AND e.cjid IS NOT NULL " +
                        "AND NOT EXISTS (SELECT 1 FROM sys_cj_image i WHERE i.cjid = e.cjid) " +
                        "ORDER BY e.cjid DESC",
                Long.class,
                brxxId
        );
        if (cjids.isEmpty()) {
            cjids = jdbcTemplate.queryForList(
                    "SELECT DISTINCT cjid FROM sys_cj_event WHERE brxx_id = ? AND cjid IS NOT NULL " +
                            "ORDER BY cjid DESC LIMIT 1",
                    Long.class,
                    brxxId
            );
        }

        if (cjids.isEmpty()) {
            int updated = countRows("SELECT COUNT(*) FROM bgxt_brxx WHERE brxx_id = ?", brxxId);
            if (updated == 0) {
                response.put("success", false);
                response.put("message", "样本不存在");
                return response;
            }
            int deletedResults = clearUnloadedState(brxxId);
            response.put("success", true);
            response.put("message", "已恢复为未上机样本");
            response.put("brxxId", brxxId);
            response.put("unboundEvents", 0);
            response.put("deletedResults", deletedResults);
            return response;
        }

        int deletedResults = 0;
        String operator = StringUtils.hasText(operatorName) ? operatorName.trim() : "collector";
        for (Long cjid : cjids) {
            List<Integer> instrumentIds = jdbcTemplate.queryForList(
                    "SELECT DISTINCT sb_djid FROM sys_cj_event WHERE cjid = ? AND sb_djid IS NOT NULL",
                    Integer.class,
                    cjid
            );
            deletedResults += jdbcTemplate.update(
                    "DELETE jg FROM bgxt_jyjg jg " +
                            "JOIN sys_cjysz_mx m ON m.id = jg.cjmxid " +
                            "WHERE m.cjid = ?",
                    cjid
            );
            jdbcTemplate.update(
                    "UPDATE sys_cj_image SET brxx_id = NULL WHERE cjid = ?",
                    cjid
            );
            jdbcTemplate.update(
                    "UPDATE sys_cjysz_zb SET sample_no = NULL, brxm = NULL WHERE cjid = ?",
                    cjid
            );
            jdbcTemplate.update(
                    "UPDATE sys_cj_event SET brxx_id = NULL, status = 'UNBOUND', " +
                            "message = CONCAT('unbound by: ', ?), updated_at = NOW() WHERE cjid = ?",
                    operator,
                    cjid
            );
            for (Integer instrumentId : instrumentIds) {
                jdbcTemplate.update(
                        "DELETE FROM bgxt_sample_instrument_route WHERE brxx_id = ? AND sb_djid = ?",
                        brxxId,
                        instrumentId
                );
            }
        }

        Integer remaining = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_cj_event WHERE brxx_id = ? AND status = 'SUCCESS'",
                Integer.class,
                brxxId
        );
        if (remaining == null || remaining == 0) {
            deletedResults = clearUnloadedState(brxxId);
        }

        response.put("success", true);
        response.put("message", remaining == null || remaining == 0
                ? "已解绑并恢复为未上机样本"
                : "已解绑未带图片的采集批次");
        response.put("brxxId", brxxId);
        response.put("unboundEvents", cjids.size());
        response.put("deletedResults", deletedResults);
        response.put("remainingBoundEvents", remaining == null ? 0 : remaining);
        return response;
    }

    private int clearUnloadedState(Integer brxxId) {
        int deletedResults = jdbcTemplate.update("DELETE FROM bgxt_jyjg WHERE brxx_id = ?", brxxId);
        jdbcTemplate.update("DELETE FROM bgxt_sample_instrument_route WHERE brxx_id = ?", brxxId);
        jdbcTemplate.update(
                "DELETE FROM bgxt_sample_process WHERE brxx_id = ? AND process_code >= 4",
                brxxId
        );
        jdbcTemplate.update(
                "UPDATE bgxt_brxx SET sb_djid = NULL, ybzt = 0, jyys = NULL, shys = NULL, " +
                        "shrq = NULL, bgrq = NULL WHERE brxx_id = ?",
                brxxId
        );
        return deletedResults;
    }

    @Transactional
    public Map<String, Object> deleteUnbound(Long cjid) {
        Map<String, Object> response = new LinkedHashMap<>();
        if (cjid == null) {
            response.put("success", false);
            response.put("message", "采集数据ID不能为空");
            return response;
        }
        List<Map<String, Object>> events = jdbcTemplate.queryForList(
                "SELECT cjid, brxx_id FROM sys_cj_event WHERE cjid = ? ORDER BY id DESC LIMIT 1",
                cjid
        );
        Object brxxIdValue = events.isEmpty() ? null : events.get(0).get("brxx_id");
        Integer brxxId = brxxIdValue instanceof Number ? ((Number) brxxIdValue).intValue() : null;
        if (brxxId != null) {
            response.put("success", false);
            response.put("message", "该采集数据已绑定样本，不能删除");
            return response;
        }
        if (events.isEmpty() && countRows("SELECT COUNT(*) FROM sys_cjysz_zb WHERE cjid = ?", cjid) == 0) {
            response.put("success", false);
            response.put("message", "未找到对应的未绑定采集数据");
            return response;
        }

        jdbcTemplate.update("DELETE FROM sys_cj_image WHERE cjid = ?", cjid);
        jdbcTemplate.update("DELETE FROM sys_cjysz_mx WHERE cjid = ?", cjid);
        jdbcTemplate.update("DELETE FROM sys_cj_event WHERE cjid = ?", cjid);
        int deleted = jdbcTemplate.update("DELETE FROM sys_cjysz_zb WHERE cjid = ?", cjid);

        response.put("success", deleted > 0);
        response.put("message", deleted > 0 ? "未绑定采集数据已删除" : "删除失败");
        response.put("cjid", cjid);
        return response;
    }

    private int countRows(String sql, Object... args) {
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, args);
        return count == null ? 0 : count;
    }

    public StoredImage loadImage(Long imageId) {
        if (imageId == null) {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT content_type, image_data FROM sys_cj_image WHERE id = ? LIMIT 1",
                imageId
        );
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        String content = text(row.get("content_type"));
        String base64 = text(row.get("image_data"));
        if (!StringUtils.hasText(base64)) {
            return null;
        }
        try {
            return new StoredImage(
                    StringUtils.hasText(content) ? content : "application/octet-stream",
                    Base64.getDecoder().decode(base64)
            );
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private int countImages(String eventId) {
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys_cj_image WHERE event_id = ?",
                Long.class,
                eventId
        );
        return count == null ? 0 : count.intValue();
    }

    private int storeImages(CollectorResultRequest request, String eventId, long cjid, Integer brxxId) {
        if (request.getImages() == null || request.getImages().isEmpty()) {
            return 0;
        }

        int stored = 0;
        for (CollectorImageItem image : request.getImages()) {
            if (image == null || !StringUtils.hasText(image.getBase64Data())) {
                continue;
            }
            byte[] bytes;
            try {
                bytes = Base64.getDecoder().decode(image.getBase64Data().trim());
            } catch (IllegalArgumentException ex) {
                continue;
            }

            String contentType = StringUtils.hasText(image.getContentType())
                    ? image.getContentType().trim()
                    : resolveContentType(image.getFormat());
            List<Long> existing = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_cj_image WHERE event_id = ? AND channel_code = ? LIMIT 1",
                    Long.class,
                    eventId,
                    text(image.getChannelCode())
            );
            if (existing.isEmpty()) {
                jdbcTemplate.update(
                        "INSERT INTO sys_cj_image (event_id, cjid, brxx_id, sb_djid, sample_no, channel_code, " +
                                "channel_name, image_type, format, content_type, image_size, image_data) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                        eventId,
                        cjid,
                        brxxId,
                        request.getSbDjid(),
                        request.getSampleNo(),
                        text(image.getChannelCode()),
                        normalizeImageName(image.getChannelCode(), image.getChannelName()),
                        text(image.getImageType()),
                        text(image.getFormat()),
                        contentType,
                        bytes.length,
                        image.getBase64Data().trim()
                );
            } else {
                jdbcTemplate.update(
                        "UPDATE sys_cj_image SET cjid = ?, brxx_id = ?, sb_djid = ?, sample_no = ?, " +
                                "channel_name = ?, image_type = ?, format = ?, content_type = ?, image_size = ?, " +
                                "image_data = ? WHERE id = ?",
                        cjid,
                        brxxId,
                        request.getSbDjid(),
                        request.getSampleNo(),
                        normalizeImageName(image.getChannelCode(), image.getChannelName()),
                        text(image.getImageType()),
                        text(image.getFormat()),
                        contentType,
                        bytes.length,
                        image.getBase64Data().trim(),
                        existing.get(0)
                );
            }
            stored++;
        }
        return stored;
    }

    private String normalizeImageName(String channelCode, String channelName) {
        String code = text(channelCode);
        return switch (code) {
            case "12003" -> "白细胞直方图";
            case "12053" -> "红细胞直方图";
            case "12103" -> "血小板直方图";
            default -> text(channelName);
        };
    }

    private String resolveContentType(String format) {
        if (!StringUtils.hasText(format)) return "application/octet-stream";
        return switch (format.trim().toUpperCase(Locale.ROOT)) {
            case "PNG" -> "image/png";
            case "JPG", "JPEG" -> "image/jpeg";
            case "BMP" -> "image/bmp";
            default -> "application/octet-stream";
        };
    }

    private Integer resolveSample(CollectorResultRequest request, LocalDateTime testTime) {
        if (!StringUtils.hasText(request.getSampleNo())) {
            return null;
        }
        String sampleNo = request.getSampleNo().trim();
        Integer routedId = findSampleIdByInstrumentRoute(sampleNo, request.getSbDjid(), testTime);
        if (routedId != null) {
            return routedId;
        }
        Integer directId = findSampleIdByNumber(sampleNo, request.getSbDjid(), true, testTime);
        if (directId != null) {
            return directId;
        }

        List<String> mappedSampleNos = jdbcTemplate.queryForList(
                "SELECT sample_no FROM sys_cjysz_zb " +
                        "WHERE (hb_sb_djid = ? OR sb_djid = ?) " +
                        "AND sample_no IS NOT NULL AND sample_no <> '' " +
                        "AND (CAST(syh AS CHAR) = ? OR sample_no = ?) " +
                        "ORDER BY cjid DESC LIMIT 5",
                String.class,
                request.getSbDjid(),
                request.getSbDjid(),
                sampleNo,
                sampleNo
        );
        Set<String> checkedSampleNos = new LinkedHashSet<>();
        for (String mappedSampleNo : mappedSampleNos) {
            if (!StringUtils.hasText(mappedSampleNo) || !checkedSampleNos.add(mappedSampleNo)) {
                continue;
            }
            Integer mappedId = findSampleIdByNumber(mappedSampleNo, request.getSbDjid(), true, testTime);
            if (mappedId != null) {
                return mappedId;
            }
        }

        // Never fall back to a sample already bound to another instrument.
        // If this instrument's route/sample number does not match, create an
        // unbound pending sample for this instrument and let the operator bind it.
        if (request.getSbDjid() == null) {
            return findSampleIdByNumber(sampleNo, null, false, testTime);
        }
        return null;
    }

    private Integer findSampleIdByInstrumentRoute(String sampleNo, Integer sbDjid, LocalDateTime testTime) {
        if (!StringUtils.hasText(sampleNo) || sbDjid == null) {
            return null;
        }
        List<Integer> ids = jdbcTemplate.queryForList(
                "SELECT DISTINCT r.brxx_id " +
                        "FROM bgxt_sample_instrument_route r " +
                        "JOIN bgxt_brxx b ON b.brxx_id = r.brxx_id " +
                        "WHERE r.sb_djid = ? AND r.route_status = 'LOADED' " +
                        "AND DATE(COALESCE(b.jyrq, b.czrq, b.bgrq)) = DATE(?) " +
                        "AND (r.instrument_sample_no = ? OR b.syh = ? OR b.brxx_tmh = ?) " +
                        "ORDER BY r.brxx_id DESC LIMIT 2",
                Integer.class,
                sbDjid,
                Timestamp.valueOf(testTime),
                sampleNo,
                sampleNo,
                sampleNo
        );
        return ids.size() == 1 ? ids.get(0) : null;
    }

    private Integer findSampleIdByNumber(String sampleNo, Integer sbDjid, boolean scopedToInstrument,
                                         LocalDateTime testTime) {
        if (!StringUtils.hasText(sampleNo)) {
            return null;
        }
        if (scopedToInstrument) {
            List<Integer> ids = jdbcTemplate.queryForList(
                    "SELECT brxx_id FROM bgxt_brxx " +
                            "WHERE (syh = ? OR brxx_tmh = ?) AND sb_djid = ? " +
                            "AND DATE(COALESCE(jyrq, czrq, bgrq)) = DATE(?) " +
                        "ORDER BY brxx_id DESC LIMIT 2",
                    Integer.class,
                    sampleNo,
                    sampleNo,
                    sbDjid,
                    Timestamp.valueOf(testTime)
            );
            return ids.size() == 1 ? ids.get(0) : null;
        }

        List<Integer> ids = jdbcTemplate.queryForList(
                "SELECT brxx_id FROM bgxt_brxx " +
                        "WHERE (syh = ? OR brxx_tmh = ?) " +
                        "AND DATE(COALESCE(jyrq, czrq, bgrq)) = DATE(?) " +
                        "ORDER BY CASE WHEN sb_djid = ? THEN 0 ELSE 1 END, brxx_id DESC LIMIT 2",
                Integer.class,
                sampleNo,
                sampleNo,
                Timestamp.valueOf(testTime),
                sbDjid
        );
        return ids.size() == 1 ? ids.get(0) : null;
    }

    private Integer ensurePendingSample(CollectorResultRequest request, LocalDateTime testTime) {
        String sampleNo = request.getSampleNo() == null ? "" : request.getSampleNo().trim();
        if (!StringUtils.hasText(sampleNo) || request.getSbDjid() == null) {
            return null;
        }
        List<Integer> existing = jdbcTemplate.queryForList(
                "SELECT brxx_id FROM bgxt_brxx " +
                        "WHERE sb_djid = ? AND syh = ? " +
                        "AND DATE(COALESCE(jyrq, czrq, bgrq)) = DATE(?) " +
                        "AND (brxm IS NULL OR TRIM(brxm) = '') " +
                        "AND ybzt IN (0, 1, 4) ORDER BY brxx_id DESC LIMIT 1",
                Integer.class,
                request.getSbDjid(),
                sampleNo,
                Timestamp.valueOf(testTime)
        );
        if (!existing.isEmpty()) {
            return existing.get(0);
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO bgxt_brxx (brxm, brlb, syqk, ksdm, syh, bbzl, ybzt, jyrq, srrq, czy, czrq, sb_djid) " +
                            "VALUES ('', 0, 0, '', ?, 1, 4, ?, ?, 'COLLECTOR', NOW(), ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, sampleNo);
            ps.setTimestamp(2, Timestamp.valueOf(testTime));
            ps.setTimestamp(3, Timestamp.valueOf(testTime));
            ps.setInt(4, request.getSbDjid());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? null : key.intValue();
    }

    private boolean isBusinessResultLocked(Integer brxxId, Integer sbDjid) {
        List<Map<String, Object>> routeRows = jdbcTemplate.queryForList(
                "SELECT COUNT(*) AS route_count, COALESCE(MAX(review_status), 0) AS review_status " +
                        "FROM bgxt_sample_instrument_route " +
                        "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED'",
                brxxId,
                sbDjid
        );
        int status;
        if (!routeRows.isEmpty() && ((Number) routeRows.get(0).get("route_count")).intValue() > 0) {
            status = ((Number) routeRows.get(0).get("review_status")).intValue();
        } else {
            List<Integer> overall = jdbcTemplate.queryForList(
                    "SELECT ybzt FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
                    Integer.class,
                    brxxId
            );
            status = overall.isEmpty() || overall.get(0) == null ? 0 : overall.get(0);
        }
        return status == 2 || status == 3 || status == 5 || status == 6;
    }

    private long updateExistingRawMaster(long cjid, CollectorResultRequest request, LocalDateTime testTime) {
        String sampleNo = StringUtils.hasText(request.getSampleNo())
                ? request.getSampleNo().trim()
                : "";
        int syh = parseIntOrZero(sampleNo);
        RawMasterState state = loadRawMasterState(cjid);
        int storedSyh = syh > 0 ? syh : state.syh;
        String storedSampleNo = sampleNo;
        if (!StringUtils.hasText(storedSampleNo) && StringUtils.hasText(state.sampleNo)) {
            storedSampleNo = state.sampleNo;
        } else if (StringUtils.hasText(state.sampleNo) && isInstrumentSequence(sampleNo, syh)) {
            storedSampleNo = state.sampleNo;
        }
        jdbcTemplate.update(
                "UPDATE sys_cjysz_zb SET sb_djid = ?, syh = ?, sample_no = ?, brxm = ?, cjrq = ?, zkbz = 0 " +
                        "WHERE cjid = ?",
                request.getSbDjid(),
                storedSyh,
                StringUtils.hasText(storedSampleNo) ? storedSampleNo : null,
                request.getPatientName(),
                Timestamp.valueOf(testTime),
                cjid
        );
        return cjid;
    }

    private long upsertRawMaster(CollectorResultRequest request, LocalDateTime testTime) {
        String sampleNo = StringUtils.hasText(request.getSampleNo())
                ? request.getSampleNo().trim()
                : "";
        int syh = parseIntOrZero(sampleNo);
        List<Long> ids = sampleNo.isEmpty()
                ? Collections.emptyList()
                : jdbcTemplate.queryForList(
                        "SELECT cjid FROM sys_cjysz_zb " +
                                "WHERE (hb_sb_djid = ? OR sb_djid = ?) AND sample_no = ? " +
                                "AND DATE(cjrq) = DATE(?) ORDER BY cjid DESC LIMIT 1",
                        Long.class,
                        request.getSbDjid(),
                        request.getSbDjid(),
                        sampleNo,
                        Timestamp.valueOf(testTime)
                );
        if (ids.isEmpty() && syh > 0) {
            ids = jdbcTemplate.queryForList(
                    "SELECT cjid FROM sys_cjysz_zb " +
                            "WHERE (hb_sb_djid = ? OR sb_djid = ?) AND syh = ? " +
                            "AND DATE(cjrq) = DATE(?) ORDER BY cjid DESC LIMIT 1",
                    Long.class,
                    request.getSbDjid(),
                    request.getSbDjid(),
                    syh,
                    Timestamp.valueOf(testTime)
            );
        }
        if (!ids.isEmpty()) {
            long cjid = ids.get(0);
            RawMasterState state = loadRawMasterState(cjid);
            int storedSyh = syh > 0 ? syh : state.syh;
            String storedSampleNo = sampleNo;
            if (!StringUtils.hasText(storedSampleNo) && StringUtils.hasText(state.sampleNo)) {
                storedSampleNo = state.sampleNo;
            } else if (StringUtils.hasText(state.sampleNo) && isInstrumentSequence(sampleNo, syh)) {
                storedSampleNo = state.sampleNo;
            }
            jdbcTemplate.update(
                    "UPDATE sys_cjysz_zb SET sb_djid = ?, syh = ?, sample_no = ?, brxm = ?, cjrq = ?, zkbz = 0 WHERE cjid = ?",
                    request.getSbDjid(),
                    storedSyh,
                    storedSampleNo,
                    request.getPatientName(),
                    Timestamp.valueOf(testTime),
                    cjid
            );
            return cjid;
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO sys_cjysz_zb (hb_sb_djid, sb_djid, syh, sample_no, brxm, cjrq, zkbz) VALUES (?, ?, ?, ?, ?, ?, 0)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setInt(1, request.getSbDjid());
            ps.setInt(2, request.getSbDjid());
            ps.setInt(3, syh);
            ps.setString(4, sampleNo);
            ps.setString(5, request.getPatientName());
            ps.setTimestamp(6, Timestamp.valueOf(testTime));
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? 0L : key.longValue();
    }

    private RawMasterState loadRawMasterState(long cjid) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT syh, sample_no FROM sys_cjysz_zb WHERE cjid = ? LIMIT 1",
                cjid
        );
        if (rows.isEmpty()) {
            return new RawMasterState();
        }
        Map<String, Object> row = rows.get(0);
        RawMasterState state = new RawMasterState();
        state.syh = row.get("syh") instanceof Number
                ? ((Number) row.get("syh")).intValue()
                : parseIntOrZero(text(row.get("syh")));
        state.sampleNo = text(row.get("sample_no"));
        return state;
    }

    private boolean isInstrumentSequence(String sampleNo, int syh) {
        if (syh <= 0 || !StringUtils.hasText(sampleNo) || !sampleNo.matches("\\d{1,6}")) {
            return false;
        }
        try {
            return Integer.parseInt(sampleNo) == syh;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private long upsertRawDetail(long cjid, Integer xmid, CollectorResultItem item,
                                 int sourceOrder, String sourceKey) {
        Long detailId = null;
        if (xmid != null) {
            List<Long> ids = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_cjysz_mx WHERE cjid = ? AND xmid = ? ORDER BY id DESC LIMIT 1",
                    Long.class,
                    cjid,
                    xmid
            );
            if (!ids.isEmpty()) {
                detailId = ids.get(0);
            }
        }
        if (detailId == null && StringUtils.hasText(sourceKey)) {
            List<Long> ids = jdbcTemplate.queryForList(
                    "SELECT id FROM sys_cjysz_mx WHERE cjid = ? AND dedupe_key = ? ORDER BY id DESC LIMIT 1",
                    Long.class,
                    cjid,
                    sourceKey
            );
            if (!ids.isEmpty()) {
                detailId = ids.get(0);
            }
        }
        if (detailId != null) {
            jdbcTemplate.update(
                    "UPDATE sys_cjysz_mx SET xmid = ?, raw_channel_code = ?, raw_channel_name = ?, " +
                            "source_order = ?, dedupe_key = COALESCE(dedupe_key, ?), " +
                            "jyjg = ?, mgd = ?, od = ?, cut_off = ? WHERE id = ?",
                    xmid,
                    item.getChannelCode(),
                    item.getChannelName(),
                    sourceOrder,
                    sourceKey,
                    item.getValue(),
                    item.getMgd(),
                    item.getOd(),
                    item.getCutOff(),
                    detailId
            );
            return detailId;
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO sys_cjysz_mx (cjid, xmid, raw_channel_code, raw_channel_name, source_order, " +
                            "dedupe_key, jyjg, mgd, od, cut_off) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, cjid);
            if (xmid == null) ps.setNull(2, java.sql.Types.INTEGER);
            else ps.setInt(2, xmid);
            ps.setString(3, item.getChannelCode());
            ps.setString(4, item.getChannelName());
            ps.setInt(5, sourceOrder);
            ps.setString(6, sourceKey);
            ps.setString(7, item.getValue());
            ps.setString(8, item.getMgd());
            ps.setString(9, item.getOd());
            ps.setString(10, item.getCutOff());
            return ps;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key == null ? 0L : key.longValue();
    }

    private String buildRawSourceKey(CollectorResultItem item, int sourceOrder,
                                     Map<String, Integer> occurrences) {
        String channelCode = text(item.getChannelCode());
        String channelName = text(item.getChannelName());
        String baseKey;
        if (StringUtils.hasText(channelCode)) {
            baseKey = "CODE:" + channelCode.toUpperCase(Locale.ROOT);
        } else if (StringUtils.hasText(channelName)) {
            baseKey = "NAME:" + channelName.toUpperCase(Locale.ROOT);
        } else {
            baseKey = "ORDER:" + sourceOrder;
        }
        if (baseKey.length() > 230) {
            baseKey = baseKey.substring(0, 230);
        }
        int occurrence = occurrences.merge(baseKey, 1, Integer::sum);
        return occurrence == 1 ? baseKey : baseKey + "#" + occurrence;
    }

    private void upsertBusinessResult(Integer brxxId, ChannelDefinition channel, CollectorResultItem item,
                                      LocalDateTime testTime, long detailId) {
        Map<String, Object> range = referenceRangeService.resolve(brxxId, channel.xmid, channel.sbDjid);
        String flag = referenceRangeService.computeHighLowFlag(item.getValue(), range);
        String refRange = range == null ? "" : text(range.get("ckz"));
        Object refHigh = range == null ? null : range.get("ckzgx");
        Object refLow = range == null ? null : range.get("ckzdx");
        Object criticalHigh = range == null ? null : range.get("bjzgx");
        Object criticalLow = range == null ? null : range.get("bjzdx");

        List<Integer> ids = jdbcTemplate.queryForList(
                "SELECT id FROM bgxt_jyjg WHERE brxx_id = ? AND xmdm = ? ORDER BY id DESC LIMIT 1",
                Integer.class,
                brxxId,
                channel.itemCode
        );
        if (ids.isEmpty()) {
            jdbcTemplate.update(
                    "INSERT INTO bgxt_jyjg (brxx_id, xmdm, xmzwmc, jyjg, jldw, ckz, ckzgx, ckzdx, bjzgx, bjzdx, gdbj, cjmxid, jyri, czy, czri, zfbz) " +
                            "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)",
                    brxxId,
                    channel.itemCode,
                    channel.itemName,
                    item.getValue(),
                    firstText(item.getUnit(), channel.unit),
                    refRange,
                    refHigh,
                    refLow,
                    criticalHigh,
                    criticalLow,
                    flag,
                    detailId,
                    java.sql.Date.valueOf(testTime.toLocalDate()),
                    "COLLECTOR",
                    Timestamp.valueOf(LocalDateTime.now())
            );
        } else {
            jdbcTemplate.update(
                    "UPDATE bgxt_jyjg SET xmzwmc = ?, jyjg = ?, jldw = ?, ckz = ?, ckzgx = ?, ckzdx = ?, bjzgx = ?, bjzdx = ?, gdbj = ?, cjmxid = ?, jyri = ?, czy = ?, czri = ?, zfbz = 0 WHERE id = ?",
                    channel.itemName,
                    item.getValue(),
                    firstText(item.getUnit(), channel.unit),
                    refRange,
                    refHigh,
                    refLow,
                    criticalHigh,
                    criticalLow,
                    flag,
                    detailId,
                    java.sql.Date.valueOf(testTime.toLocalDate()),
                    "COLLECTOR",
                    Timestamp.valueOf(LocalDateTime.now()),
                    ids.get(0)
            );
        }
    }

    private ChannelMap loadChannelMap(Integer sbDjid) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT d.xmid, d.sb_djid, " +
                        "COALESCE(NULLIF(d.jstdz, ''), d.xmdm, jf.xmdm) AS jstdz, " +
                        "COALESCE(NULLIF(d.xdtd, ''), d.xmdm, jf.xmdm) AS xdtd, " +
                        "COALESCE(jf.xmdm, d.xmdm) AS item_code, " +
                        "COALESCE(jf.xmzwmc, d.xmjc, '') AS item_name, " +
                        "COALESCE(NULLIF(d.yqxmdw, ''), jf.xmdw, '') AS unit " +
                        "FROM sys_cjdzb d LEFT JOIN sys_jyxm_full jf ON jf.xmid = d.xmid WHERE d.sb_djid = ?",
                sbDjid
        );
        ChannelMap map = new ChannelMap();
        for (Map<String, Object> row : rows) {
            ChannelDefinition channel = new ChannelDefinition();
            channel.xmid = ((Number) row.get("xmid")).intValue();
            channel.sbDjid = ((Number) row.get("sb_djid")).intValue();
            channel.parseCode = text(row.get("jstdz"));
            channel.orderCode = text(row.get("xdtd"));
            channel.itemCode = text(row.get("item_code"));
            channel.itemName = text(row.get("item_name"));
            channel.unit = text(row.get("unit"));
            map.put(channel.parseCode, channel);
            map.put(channel.orderCode, channel);
            map.put(channel.itemCode, channel);
            map.put(channel.itemName, channel);
        }
        return map;
    }

    private ChannelDefinition resolveChannel(ChannelMap map, CollectorResultItem item) {
        ChannelDefinition channel = map.get(item.getChannelCode());
        if (channel != null) return channel;
        return map.get(item.getChannelName());
    }

    private String firstText(String first, String second) {
        return StringUtils.hasText(first) ? first : (second == null ? "" : second);
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private int parseIntOrZero(String value) {
        try {
            return Integer.parseInt(value == null ? "0" : value.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    private static class ChannelMap {
        private final Map<String, ChannelDefinition> values = new HashMap<>();

        void put(String key, ChannelDefinition value) {
            if (!StringUtils.hasText(key)) return;
            values.putIfAbsent(key.trim().toUpperCase(Locale.ROOT), value);
        }

        ChannelDefinition get(String key) {
            if (!StringUtils.hasText(key)) return null;
            return values.get(key.trim().toUpperCase(Locale.ROOT));
        }
    }

    private static class ChannelDefinition {
        private int xmid;
        private int sbDjid;
        private String parseCode;
        private String orderCode;
        private String itemCode;
        private String itemName;
        private String unit;
    }

    private static class RawMasterState {
        private int syh;
        private String sampleNo = "";
    }

    public static class StoredImage {
        public final String contentType;
        public final byte[] data;

        public StoredImage(String contentType, byte[] data) {
            this.contentType = contentType;
            this.data = data;
        }
    }
}
