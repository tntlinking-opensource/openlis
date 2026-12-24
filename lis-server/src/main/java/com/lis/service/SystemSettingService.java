package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.entity.BgxtKgkz;
import com.lis.entity.BgxtTsbbsz;
import com.lis.entity.BgxtXmzhMx;
import com.lis.mapper.BgxtKgkzMapper;
import com.lis.mapper.BgxtTsbbszMapper;
import com.lis.mapper.BgxtXmzhMxMapper;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class SystemSettingService {

    @Autowired
    private BgxtKgkzMapper bgxtKgkzMapper;

    @Autowired
    private BgxtTsbbszMapper bgxtTsbbszMapper;

    @Autowired
    private BgxtXmzhMxMapper bgxtXmzhMxMapper;

    public Map<String, Object> getSpecialReportModuleList() {
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("data", new Object[]{
            module(0, "精液分析报告"),
            module(1, "亚健康报告")
        });
        return res;
    }

    private Map<String, Object> module(int mkid, String mksm) {
        Map<String, Object> m = new HashMap<>();
        m.put("mkid", mkid);
        m.put("mksm", mksm);
        return m;
    }

    public Map<String, Object> getSpecialReportLinkedList(Integer mkid) {
        Map<String, Object> res = new HashMap<>();
        try {
            List<BgxtTsbbsz> list = bgxtTsbbszMapper.selectByMkid(mkid);
            List<Map<String, Object>> rows = new ArrayList<>();
            for (BgxtTsbbsz t : list) {
                Map<String, Object> row = new HashMap<>();
                row.put("mkid", t.getMkid());
                row.put("xmid", t.getXmid());
                row.put("mksm", t.getMksm());
                BgxtXmzhMx mx = bgxtXmzhMxMapper.selectById(t.getXmid());
                if (mx != null) {
                    row.put("xmzwmc", mx.getXmzwmc());
                    row.put("xmywmc", mx.getXmdm());
                }
                rows.add(row);
            }
            res.put("success", true);
            res.put("data", rows);
            return res;
        } catch (Exception e) {
            res.put("success", true);
            res.put("data", new ArrayList<>());
            return res;
        }
    }

    public Map<String, Object> searchSpecialReportItem(String mc) {
        Map<String, Object> res = new HashMap<>();
        try {
            QueryWrapper<BgxtXmzhMx> wrapper = new QueryWrapper<>();
            if (mc != null && !mc.trim().isEmpty()) {
                wrapper.and(w -> w.like("xmzwmc", mc.trim()).or().like("xmdm", mc.trim()));
            }
            wrapper.last("LIMIT 50");
            List<BgxtXmzhMx> list = bgxtXmzhMxMapper.selectList(wrapper);
            List<Map<String, Object>> rows = new ArrayList<>();
            for (BgxtXmzhMx mx : list) {
                Map<String, Object> row = new HashMap<>();
                row.put("xmid", mx.getId());
                row.put("xmzwmc", mx.getXmzwmc());
                row.put("xmdw", mx.getXmdw());
                row.put("qtdm", mx.getXmdm());
                rows.add(row);
            }
            res.put("success", true);
            res.put("data", rows);
            return res;
        } catch (Exception e) {
            res.put("success", true);
            res.put("data", new ArrayList<>());
            return res;
        }
    }

    @Transactional
    public Map<String, Object> linkSpecialReport(Map<String, Object> req) {
        Map<String, Object> res = new HashMap<>();
        Integer mkid = req.get("mkid") != null ? Integer.parseInt(String.valueOf(req.get("mkid"))) : null;
        Integer xmid = req.get("xmid") != null ? Integer.parseInt(String.valueOf(req.get("xmid"))) : null;
        String mksm = (String) req.get("mksm");

        if (mkid == null || xmid == null) {
            res.put("success", false);
            res.put("message", "参数不完整！");
            return res;
        }

        try {
            QueryWrapper<BgxtTsbbsz> wrapper = new QueryWrapper<>();
            wrapper.eq("mkid", mkid).eq("xmid", xmid);
            Long count = bgxtTsbbszMapper.selectCount(wrapper);

            if (count > 0) {
                res.put("success", false);
                res.put("message", "此关联已经存在，不能添加！");
                return res;
            }

            BgxtTsbbsz entity = new BgxtTsbbsz();
            entity.setMkid(mkid);
            entity.setXmid(xmid);
            entity.setMksm(mksm);
            bgxtTsbbszMapper.insert(entity);

            res.put("success", true);
            res.put("message", "添加关联成功！");
            return res;
        } catch (Exception e) {
            res.put("success", false);
            res.put("message", "添加关联失败：" + e.getMessage());
            return res;
        }
    }

    @Transactional
    public Map<String, Object> unlinkSpecialReport(Integer mkid, Integer xmid) {
        Map<String, Object> res = new HashMap<>();
        try {
            QueryWrapper<BgxtTsbbsz> wrapper = new QueryWrapper<>();
            wrapper.eq("mkid", mkid).eq("xmid", xmid);
            bgxtTsbbszMapper.delete(wrapper);
            res.put("success", true);
            res.put("message", "删除关联成功！");
            return res;
        } catch (Exception e) {
            res.put("success", false);
            res.put("message", "删除关联失败：" + e.getMessage());
            return res;
        }
    }

    public Map<String, Object> getProcessControlList() {
        List<BgxtKgkz> list = bgxtKgkzMapper.selectList(new QueryWrapper<>());
        Map<String, Object> res = new HashMap<>();
        res.put("success", true);
        res.put("data", list);
        return res;
    }

    @Transactional
    public Map<String, Object> saveProcessControl(Map<String, Object> req) {
        Map<String, Object> res = new HashMap<>();
        try {
            upsert(1, req.get("sqkg"));
            upsert(2, req.get("mzsjkg"));
            upsert(3, req.get("jmjkk"));

            res.put("success", true);
            res.put("message", "设置成功！（需重启程序后生效）");
            return res;
        } catch (Exception e) {
            res.put("success", false);
            res.put("message", "设置失败：" + e.getMessage());
            return res;
        }
    }

    private void upsert(int id, Object enabled) {
        BgxtKgkz row = bgxtKgkzMapper.selectById(id);
        int kgz = Boolean.TRUE.equals(enabled) ? 1 : 0;
        if (row == null) {
            BgxtKgkz n = new BgxtKgkz();
            n.setId(id);
            n.setKgz(kgz);
            bgxtKgkzMapper.insert(n);
        } else {
            row.setKgz(kgz);
            bgxtKgkzMapper.updateById(row);
        }
    }

    @Data
    public static class ApiResponse {
        private Boolean success;
        private String message;
        private Object data;

        public static ApiResponse success(String msg) {
            ApiResponse r = new ApiResponse();
            r.setSuccess(true);
            r.setMessage(msg);
            return r;
        }

        public static ApiResponse fail(String msg) {
            ApiResponse r = new ApiResponse();
            r.setSuccess(false);
            r.setMessage(msg);
            return r;
        }
    }
}
