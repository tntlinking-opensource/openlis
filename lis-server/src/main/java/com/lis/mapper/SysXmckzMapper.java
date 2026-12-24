package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.SysXmckz;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysXmckzMapper extends BaseMapper<SysXmckz> {

    @Select("SELECT id, xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid, " +
        "COALESCE(brxb, 0) AS brxb, COALESCE(nlsgbz, 0) AS nlsgbz, nllx, nlsx, nlxx " +
        "FROM sys_xmckz WHERE xmid = #{xmid} AND (sb_djid IS NULL OR sb_djid = 0 OR sb_djid = #{instId}) " +
        "ORDER BY CASE WHEN sb_djid = #{instId} THEN 0 ELSE 1 END, id")
    List<Map<String, Object>> getRefRanges(@Param("xmid") Integer xmid, @Param("instId") Integer instId);

    @Insert("INSERT INTO sys_xmckz (xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid, " +
        "brxb, nlsgbz, nllx, nlsx, nlxx) VALUES (#{xmid}, #{xmdm}, #{ckz}, #{ckzgx}, #{ckzdx}, " +
        "#{bjzgx}, #{bjzdx}, #{sbDjid}, COALESCE(#{brxb}, 0), COALESCE(#{nlsgbz}, 0), " +
        "#{nllx}, #{nlsx}, #{nlxx})")
    void insertRefRange(Map<String, Object> data);

    @Update("UPDATE sys_xmckz SET xmid=#{xmid},xmdm=#{xmdm},ckz=#{ckz},ckzgx=#{ckzgx}," +
        "ckzdx=#{ckzdx},bjzgx=#{bjzgx},bjzdx=#{bjzdx},sb_djid=#{sbDjid}," +
        "brxb=COALESCE(#{brxb},0),nlsgbz=COALESCE(#{nlsgbz},0),nllx=#{nllx}," +
        "nlsx=#{nlsx},nlxx=#{nlxx} WHERE id=#{id}")
    void updateRefRange(Map<String, Object> data);

    @Delete("DELETE FROM sys_xmckz WHERE id = #{id}")
    void deleteRefRange(@Param("id") Integer id);
}
