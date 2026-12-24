package com.lis.service;

import com.lis.enums.SampleProcessStatus;
import com.lis.mapper.BgxtSampleProcessMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class SampleProcessService {

    @Autowired
    private BgxtSampleProcessMapper sampleProcessMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public void mark(Integer brxxId, SampleProcessStatus status, String operatorCode,
                     String operatorName, LocalDateTime operateTime, String remark) {
        if (brxxId == null || status == null) {
            return;
        }
        try {
            String code = blankToNull(operatorCode);
            String name = blankToNull(operatorName);
            if (name == null) {
                name = resolveOperatorName(code);
            }
            sampleProcessMapper.upsertProcess(
                brxxId,
                status.getCode(),
                status.getDesc(),
                code,
                name,
                operateTime == null ? LocalDateTime.now() : operateTime,
                remark
            );
        } catch (Exception e) {
            log.warn("Failed to record sample process: brxxId={}, code={}, error={}",
                brxxId, status.getCode(), e.getMessage());
        }
    }

    public void markIfAbsent(Integer brxxId, SampleProcessStatus status, String operatorCode,
                             String operatorName, LocalDateTime operateTime, String remark) {
        if (brxxId == null || status == null) {
            return;
        }
        try {
            if (sampleProcessMapper.countByCode(brxxId, status.getCode()) > 0) {
                return;
            }
            String code = blankToNull(operatorCode);
            String name = blankToNull(operatorName);
            if (name == null) {
                name = resolveOperatorName(code);
            }
            sampleProcessMapper.insertProcessIfAbsent(
                brxxId,
                status.getCode(),
                status.getDesc(),
                code,
                name,
                operateTime == null ? LocalDateTime.now() : operateTime,
                remark
            );
        } catch (Exception e) {
            log.warn("Failed to record sample process: brxxId={}, code={}, error={}",
                brxxId, status.getCode(), e.getMessage());
        }
    }

    public List<Map<String, Object>> list(Integer brxxId) {
        return sampleProcessMapper.selectProcesses(brxxId);
    }

    public boolean hasProcess(Integer brxxId, SampleProcessStatus status) {
        if (brxxId == null || status == null) {
            return false;
        }
        return sampleProcessMapper.countByCode(brxxId, status.getCode()) > 0;
    }

    private String resolveOperatorName(String operatorCode) {
        if (operatorCode == null) {
            return null;
        }
        List<String> names = jdbcTemplate.queryForList(
            "SELECT czyxm FROM sys_czydm WHERE czydm = ? LIMIT 1",
            String.class,
            operatorCode
        );
        return names.isEmpty() ? operatorCode : names.get(0);
    }

    private String blankToNull(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
