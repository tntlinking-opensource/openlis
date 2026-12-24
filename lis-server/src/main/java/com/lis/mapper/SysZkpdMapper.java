package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.SysZkpd;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysZkpdMapper extends BaseMapper<SysZkpd> {
    List<Map<String, Object>> searchProducts(@Param("sbDjid") Integer sbDjid, @Param("keyword") String keyword);
    Map<String, Object> findProductById(@Param("zkpid") Integer zkpid);
    int insertProduct(SysZkpd product);
    int updateProduct(SysZkpd product);
    int deleteProduct(@Param("zkpid") Integer zkpid);
}
