package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.QcBottle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface QcBottleMapper extends BaseMapper<QcBottle> {

    List<Map<String, Object>> selectBottles(@Param("zkpid") Integer zkpid,
                                            @Param("status") String status);

    Map<String, Object> selectBottleDetail(@Param("bottleId") Integer bottleId);

    int markExpiredBottles();

    int closeExpiredBottleVersions();
}
