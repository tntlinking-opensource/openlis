package com.lis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface DoctorReportMapper {

    List<Map<String, Object>> selectPatients(@Param("q") Map<String, Object> query);

    Integer countPatients(@Param("q") Map<String, Object> query);

    List<Map<String, Object>> selectPatientReports(@Param("q") Map<String, Object> query);

    Map<String, Object> selectHisReportByOrderItem(@Param("patientId") String patientId,
                                                   @Param("orderItemNo") String orderItemNo);

    List<Map<String, Object>> selectHisPublishedResults(@Param("patientId") String patientId,
                                                        @Param("orderItemNo") String orderItemNo,
                                                        @Param("reportId") Integer reportId,
                                                        @Param("limit") int limit,
                                                        @Param("offset") int offset);

    Integer countHisPublishedResults(@Param("patientId") String patientId,
                                     @Param("orderItemNo") String orderItemNo,
                                     @Param("reportId") Integer reportId);

    List<String> selectDepartments();
}
