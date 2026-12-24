package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_xmckz")
public class SysXmckz {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer xmid;
    private String xmdm;

    // Keep legacy UI fields for compatibility when older pages submit them.
    @TableField(exist = false)
    private Boolean bbsgbz;
    @TableField(exist = false)
    private Integer bbzl;
    @TableField(exist = false)
    private Boolean xbsgbz;
    private Integer brxb;
    private Boolean nlsgbz;
    private String nllx;
    private java.math.BigDecimal nlsx;
    private java.math.BigDecimal nlxx;
    private String ckz;
    private java.math.BigDecimal ckzgx;
    private java.math.BigDecimal ckzdx;
    private java.math.BigDecimal bjzgx;
    private java.math.BigDecimal bjzdx;
    @TableField(exist = false)
    private java.math.BigDecimal jszgx;
    @TableField(exist = false)
    private java.math.BigDecimal jszdx;
    @TableField(exist = false)
    private java.math.BigDecimal fczgx;
    @TableField(exist = false)
    private java.math.BigDecimal fczdx;
    @TableField(exist = false)
    private Boolean zdshbz;
    @TableField(exist = false)
    private java.math.BigDecimal zdshgx;
    @TableField(exist = false)
    private java.math.BigDecimal zdshdx;
    @TableField(exist = false)
    private Integer zdshcyqj;
    @TableField(exist = false)
    private Boolean jgfctsbz;
    @TableField("sb_djid")
    private Integer sbDjid;
}
