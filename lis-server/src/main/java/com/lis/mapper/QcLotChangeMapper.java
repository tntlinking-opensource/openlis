package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.QcLotChange;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface QcLotChangeMapper extends BaseMapper<QcLotChange> {

    List<Map<String, Object>> selectChangeList(@Param("zkpid") Integer zkpid,
                                               @Param("status") String status,
                                               @Param("keyword") String keyword);

    Map<String, Object> selectChangeDetail(@Param("changeId") Integer changeId);
}
