package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.BgxtBrxx;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface ReportReviewMapper extends BaseMapper<BgxtBrxx> {

    List<Map<String, Object>> selectReviewSamples(@Param("q") Map<String, Object> query);

    Map<String, Object> selectReviewStatistics(@Param("q") Map<String, Object> query);

    Map<String, Object> selectReviewDetail(@Param("brxxId") Integer brxxId);

    List<String> selectChargeItems();

    List<Map<String, Object>> selectReviewResults(@Param("brxxId") Integer brxxId,
                                                  @Param("limit") int limit,
                                                  @Param("offset") int offset);

    Integer countReviewResults(@Param("brxxId") Integer brxxId);

    Integer countEmptyReviewResults(@Param("brxxId") Integer brxxId);

    List<Map<String, Object>> selectReviewProcess(@Param("brxxId") Integer brxxId);

    List<Map<String, Object>> selectReviewLogs(@Param("brxxId") Integer brxxId);

    List<Map<String, Object>> selectPatientHistoryReports(@Param("currentId") Integer currentId,
                                                          @Param("identity") String identity,
                                                          @Param("idCard") String idCard,
                                                          @Param("limit") int limit);

    List<Map<String, Object>> selectPatientHistoryResults(@Param("brxxIds") List<Integer> brxxIds);

    int insertReviewLog(@Param("brxxId") Integer brxxId,
                        @Param("stage") String stage,
                        @Param("operatorCode") String operatorCode,
                        @Param("operatorName") String operatorName,
                        @Param("oldStatus") Integer oldStatus,
                        @Param("newStatus") Integer newStatus,
                        @Param("remark") String remark);

    @Select("SELECT czyxm FROM sys_czydm WHERE czydm = #{value} OR czyxm = #{value} LIMIT 1")
    String selectOperatorName(@Param("value") String value);

    int updateFirstReview(@Param("brxxId") Integer brxxId,
                          @Param("operatorCode") String operatorCode);

    int updateFinalReview(@Param("brxxId") Integer brxxId, @Param("operatorCode") String operatorCode);
}
