package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.QcLotChangeItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface QcLotChangeItemMapper extends BaseMapper<QcLotChangeItem> {

    List<Map<String, Object>> selectChangeItems(@Param("changeId") Integer changeId);

    int deleteByChangeId(@Param("changeId") Integer changeId);
}
