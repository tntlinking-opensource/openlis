package com.lis.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface BgxtSampleProcessMapper {

    @Insert("INSERT INTO bgxt_sample_process " +
        "(brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark, created_at, updated_at) " +
        "VALUES (#{brxxId}, #{processCode}, #{processName}, #{operatorCode}, #{operatorName}, " +
        "COALESCE(#{operateTime}, NOW()), #{remark}, NOW(), NOW()) " +
        "ON DUPLICATE KEY UPDATE process_name=VALUES(process_name), operator_code=VALUES(operator_code), " +
        "operator_name=VALUES(operator_name), operate_time=VALUES(operate_time), remark=VALUES(remark), updated_at=NOW()")
    int upsertProcess(
        @Param("brxxId") Integer brxxId,
        @Param("processCode") Integer processCode,
        @Param("processName") String processName,
        @Param("operatorCode") String operatorCode,
        @Param("operatorName") String operatorName,
        @Param("operateTime") LocalDateTime operateTime,
        @Param("remark") String remark
    );

    @Insert("INSERT IGNORE INTO bgxt_sample_process " +
        "(brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark, created_at, updated_at) " +
        "VALUES (#{brxxId}, #{processCode}, #{processName}, #{operatorCode}, #{operatorName}, " +
        "COALESCE(#{operateTime}, NOW()), #{remark}, NOW(), NOW())")
    int insertProcessIfAbsent(
        @Param("brxxId") Integer brxxId,
        @Param("processCode") Integer processCode,
        @Param("processName") String processName,
        @Param("operatorCode") String operatorCode,
        @Param("operatorName") String operatorName,
        @Param("operateTime") LocalDateTime operateTime,
        @Param("remark") String remark
    );

    @Select("SELECT COUNT(*) FROM bgxt_sample_process WHERE brxx_id = #{brxxId} AND process_code = #{processCode}")
    int countByCode(@Param("brxxId") Integer brxxId, @Param("processCode") Integer processCode);

    @Select("SELECT p.process_code AS processCode, p.process_name AS processName, " +
        "p.operator_code AS operatorCode, COALESCE(NULLIF(p.operator_name, ''), c.czyxm, p.operator_code) AS operatorName, " +
        "DATE_FORMAT(p.operate_time, '%Y-%m-%d %H:%i:%s') AS operateTime, COALESCE(p.remark, '') AS remark " +
        "FROM bgxt_sample_process p " +
        "LEFT JOIN sys_czydm c ON CONVERT(p.operator_code USING utf8mb4) COLLATE utf8mb4_unicode_ci " +
        "= CONVERT(c.czydm USING utf8mb4) COLLATE utf8mb4_unicode_ci " +
        "WHERE p.brxx_id = #{brxxId} ORDER BY p.operate_time, p.process_code")
    List<Map<String, Object>> selectProcesses(@Param("brxxId") Integer brxxId);
}
