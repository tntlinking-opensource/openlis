package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.QcLotVersion;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface QcLotVersionMapper extends BaseMapper<QcLotVersion> {

    Map<String, Object> selectActiveVersion(@Param("zkxmid") Integer zkxmid);

    Map<String, Object> selectCurrentSnapshot(@Param("zkxmid") Integer zkxmid);

    List<Map<String, Object>> selectVersions(@Param("zkpid") Integer zkpid,
                                             @Param("zkxmid") Integer zkxmid,
                                             @Param("status") String status);

    int closeActiveVersion(@Param("zkxmid") Integer zkxmid,
                           @Param("changeId") Integer changeId);
}
