package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.BgxtPatientApplication;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface BgxtPatientApplicationMapper extends BaseMapper<BgxtPatientApplication> {

    List<Map<String, Object>> selectApplicationList(
        @Param("beginDate") String beginDate,
        @Param("endDate") String endDate,
        @Param("keyword") String keyword
    );

    List<Map<String, Object>> selectApplicationItems(@Param("applicationId") Long applicationId);

    List<Map<String, Object>> selectAvailableCombos(
        @Param("category") String category,
        @Param("keyword") String keyword,
        @Param("excludedIds") List<Integer> excludedIds
    );

    List<Map<String, Object>> selectComboCategories();

    List<Map<String, Object>> selectCombosByIds(@Param("ids") List<Integer> ids);
}
