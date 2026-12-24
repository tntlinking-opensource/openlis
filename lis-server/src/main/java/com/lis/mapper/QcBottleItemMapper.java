package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.QcBottleItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface QcBottleItemMapper extends BaseMapper<QcBottleItem> {

    List<Map<String, Object>> selectBottleItems(@Param("bottleId") Integer bottleId);

    int deleteByBottleId(@Param("bottleId") Integer bottleId);
}
