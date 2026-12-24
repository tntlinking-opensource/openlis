package com.lis.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface CollectDataMapper {

    List<Map<String, Object>> selectGroups();

    List<Map<String, Object>> selectInstruments();

    List<Map<String, Object>> selectCollectDataList(@Param("instrumentId") Integer instrumentId,
                                                    @Param("groupId") String groupId,
                                                    @Param("collectDate") String collectDate,
                                                    @Param("sampleNo") String sampleNo,
                                                    @Param("channelValue") String channelValue,
                                                    @Param("offset") int offset,
                                                    @Param("pageSize") int pageSize);

    Integer countCollectData(@Param("instrumentId") Integer instrumentId,
                             @Param("groupId") String groupId,
                             @Param("collectDate") String collectDate,
                             @Param("sampleNo") String sampleNo,
                             @Param("channelValue") String channelValue);

    Map<String, Object> selectCollectDataDetail(@Param("detailId") Integer detailId);

    List<Map<String, Object>> selectChannelsByCjid(@Param("cjid") Integer cjid);

    List<Map<String, Object>> selectImagesByCjid(@Param("cjid") Integer cjid);
}
