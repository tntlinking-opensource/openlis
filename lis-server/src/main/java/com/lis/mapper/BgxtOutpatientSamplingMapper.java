package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.BgxtOutpatientSampling;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface BgxtOutpatientSamplingMapper extends BaseMapper<BgxtOutpatientSampling> {

    List<Map<String, Object>> selectSamplingList(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("doctorCode") String doctorCode,
        @Param("collectorCode") String collectorCode,
        @Param("specimenType") String specimenType,
        @Param("sampleStatus") Integer sampleStatus,
        @Param("patientKeyword") String patientKeyword,
        @Param("patientId") String patientId,
        @Param("barcode") String barcode,
        @Param("includeInvalid") Boolean includeInvalid
    );

    List<Map<String, Object>> selectSamplingItems(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("keyword") String keyword,
        @Param("patientId") String patientId,
        @Param("specimenType") String specimenType
    );

    List<Map<String, Object>> selectStatusCounts(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("doctorCode") String doctorCode,
        @Param("collectorCode") String collectorCode,
        @Param("specimenType") String specimenType,
        @Param("patientKeyword") String patientKeyword,
        @Param("patientId") String patientId,
        @Param("barcode") String barcode,
        @Param("includeInvalid") Boolean includeInvalid
    );

    Map<String, Object> selectByBarcode(@Param("barcode") String barcode);

    Map<String, Object> selectByKeyword(@Param("keyword") String keyword);

    Map<String, Object> selectBySampleId(@Param("sampleId") Integer sampleId);

    List<Map<String, Object>> selectOrderDetails(@Param("sampleId") Integer sampleId);

    List<Map<String, Object>> selectProcess(@Param("sampleId") Integer sampleId);

    List<Map<String, Object>> selectCollectionStandards(@Param("sampleId") Integer sampleId);

    List<Map<String, Object>> selectDepartmentOptions();

    List<Map<String, Object>> selectDoctorOptions();

    List<Map<String, Object>> selectCollectorOptions();

    List<Map<String, Object>> selectSpecimenTypeOptions();

    int markSampleSampled(
        @Param("sampleId") Integer sampleId,
        @Param("collectorCode") String collectorCode
    );

    int upsertSamplingRecord(
        @Param("sampleId") Integer sampleId,
        @Param("barcodeNo") String barcodeNo,
        @Param("sampleStatus") Integer sampleStatus,
        @Param("collectorCode") String collectorCode,
        @Param("collectorName") String collectorName,
        @Param("samplingTime") Object samplingTime,
        @Param("sampleSite") String sampleSite,
        @Param("lastAction") String lastAction,
        @Param("remark") String remark
    );
}
