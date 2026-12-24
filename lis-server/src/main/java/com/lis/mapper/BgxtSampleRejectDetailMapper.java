package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.BgxtSampleRejectDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface BgxtSampleRejectDetailMapper extends BaseMapper<BgxtSampleRejectDetail> {

    List<Map<String, Object>> selectRejectList(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("keyword") String keyword
    );

    Map<String, Object> selectRejectRecord(@Param("rejectId") Integer rejectId);

    Map<String, Object> selectLatestRejectBySampleId(@Param("sampleId") Integer sampleId);

    int upsertRejectDetail(BgxtSampleRejectDetail detail);

    List<Map<String, Object>> selectGroups();
}
