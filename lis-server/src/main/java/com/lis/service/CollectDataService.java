package com.lis.service;

import com.lis.mapper.CollectDataMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CollectDataService {

    @Autowired
    private CollectDataMapper collectDataMapper;

    public Map<String, Object> options() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("groups", safeList(collectDataMapper.selectGroups()));
        result.put("instruments", safeList(collectDataMapper.selectInstruments()));
        return result;
    }

    public Map<String, Object> list(Integer instrumentId, String groupId, String collectDate,
                                    String sampleNo, String channelValue, Integer page, Integer pageSize) {
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 500);
        int offset = (currentPage - 1) * size;

        List<Map<String, Object>> records = collectDataMapper.selectCollectDataList(
                instrumentId, trim(groupId), trim(collectDate), trim(sampleNo), trim(channelValue), offset, size);
        Integer total = collectDataMapper.countCollectData(
                instrumentId, trim(groupId), trim(collectDate), trim(sampleNo), trim(channelValue));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", safeList(records));
        result.put("total", total == null ? 0 : total);
        result.put("page", currentPage);
        result.put("pageSize", size);
        return result;
    }

    public Map<String, Object> detail(Integer detailId) {
        Map<String, Object> detail = collectDataMapper.selectCollectDataDetail(detailId);
        if (detail == null) {
            return Collections.emptyMap();
        }
        Object cjid = detail.get("cjid");
        detail.put("channels", cjid == null
                ? Collections.emptyList()
                : safeList(collectDataMapper.selectChannelsByCjid(((Number) cjid).intValue())));
        detail.put("images", cjid == null
                ? Collections.emptyList()
                : safeList(collectDataMapper.selectImagesByCjid(((Number) cjid).intValue())));
        return detail;
    }

    private List<Map<String, Object>> safeList(List<Map<String, Object>> list) {
        return list == null ? Collections.emptyList() : list;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
