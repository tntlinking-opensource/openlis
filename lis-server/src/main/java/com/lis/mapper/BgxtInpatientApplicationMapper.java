package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.BgxtInpatientApplication;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface BgxtInpatientApplicationMapper extends BaseMapper<BgxtInpatientApplication> {

    List<Map<String, Object>> selectApplicationList(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("doctorCode") String doctorCode,
        @Param("specimenTypeCode") String specimenTypeCode,
        @Param("patientKeyword") String patientKeyword,
        @Param("patientId") String patientId,
        @Param("showInvalid") Boolean showInvalid
    );

    List<Map<String, Object>> selectSamplingList(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("doctorCode") String doctorCode,
        @Param("samplerCode") String samplerCode,
        @Param("specimenTypeCode") String specimenTypeCode,
        @Param("sampleStatus") Integer sampleStatus,
        @Param("patientKeyword") String patientKeyword,
        @Param("patientId") String patientId
    );

    List<Map<String, Object>> selectSamplingItems(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("doctorCode") String doctorCode,
        @Param("specimenType") String specimenType,
        @Param("patientKeyword") String patientKeyword,
        @Param("patientId") String patientId
    );

    List<Map<String, Object>> selectInpatientSampleList(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("doctorCode") String doctorCode,
        @Param("samplerCode") String samplerCode,
        @Param("specimenType") String specimenType,
        @Param("sampleStatus") Integer sampleStatus,
        @Param("patientKeyword") String patientKeyword,
        @Param("patientId") String patientId
    );

    List<Map<String, Object>> selectStatusCounts(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("doctorCode") String doctorCode,
        @Param("samplerCode") String samplerCode,
        @Param("specimenTypeCode") String specimenTypeCode,
        @Param("patientKeyword") String patientKeyword,
        @Param("patientId") String patientId
    );

    List<Map<String, Object>> selectInpatientSampleStatusCounts(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("doctorCode") String doctorCode,
        @Param("samplerCode") String samplerCode,
        @Param("specimenType") String specimenType,
        @Param("patientKeyword") String patientKeyword,
        @Param("patientId") String patientId
    );

    List<Map<String, Object>> selectApplicationsByIds(@Param("ids") List<Long> ids);

    Map<String, Object> selectApplicationByBarcode(@Param("barcode") String barcode);

    Map<String, Object> selectInpatientSampleById(@Param("sampleId") Integer sampleId);

    Map<String, Object> selectInpatientSampleByBarcode(@Param("barcode") String barcode);

    List<Map<String, Object>> selectDepartmentOptions();

    List<Map<String, Object>> selectDoctorOptions();

    List<Map<String, Object>> selectSamplerOptions();

    List<Map<String, Object>> selectSpecimenTypeOptions();

    int upsertFromStage();

    int syncLinkedSamplesFromApplications();

    int upsertApplicationsFromInterfaceMirror();

    int insertMissingItemsFromInterfaceMirror();

    int upsertApplicationsFromInterfaceMirrorByVisitType(@Param("visitType") String visitType);

    int insertMissingItemsFromInterfaceMirrorByVisitType(@Param("visitType") String visitType);

    int updateExistingItemsFromInterfaceMirror(@Param("visitType") String visitType);

    int upsertLegacyInpatientSamples();

    int updateSampleLink(
        @Param("id") Long id,
        @Param("sampleId") Integer sampleId,
        @Param("barcodeNo") String barcodeNo
    );

    int updateRegistration(
        @Param("id") Long id,
        @Param("sampleStatus") Integer sampleStatus,
        @Param("samplerCode") String samplerCode,
        @Param("samplerName") String samplerName,
        @Param("samplingTime") Object samplingTime,
        @Param("containerType") String containerType,
        @Param("remark") String remark
    );

    int appendTestItems(@Param("id") Long id, @Param("items") String items);

    int updateSampleStatusBySampleId(
        @Param("sampleId") Integer sampleId,
        @Param("sampleStatus") Integer sampleStatus
    );

    int markInpatientSampleSampled(
        @Param("sampleId") Integer sampleId,
        @Param("collectorCode") String collectorCode
    );
}
