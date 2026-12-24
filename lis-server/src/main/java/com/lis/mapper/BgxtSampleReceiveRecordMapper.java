package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.BgxtSampleReceiveRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface BgxtSampleReceiveRecordMapper extends BaseMapper<BgxtSampleReceiveRecord> {

    Map<String, Object> selectSampleByBarcode(@Param("barcode") String barcode);

    Map<String, Object> selectReceiveBySampleId(@Param("sampleId") Integer sampleId);

    List<Map<String, Object>> selectReceiveList(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("groupName") String groupName,
        @Param("instrumentId") Integer instrumentId,
        @Param("keyword") String keyword,
        @Param("chargeItem") String chargeItem,
        @Param("status") String status,
        @Param("statusCodes") List<Integer> statusCodes,
        @Param("externalOnly") Boolean externalOnly,
        @Param("acceptedOnly") Boolean acceptedOnly
    );

    List<Map<String, Object>> selectSentOutList(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("deptCode") String deptCode,
        @Param("keyword") String keyword
    );

    int upsertReceive(BgxtSampleReceiveRecord record);
}
