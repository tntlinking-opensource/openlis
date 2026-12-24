package com.lis.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_cjdzb")
public class SysCjdzb {
    private Integer sbDjid;
    private Integer xmid;
    private String xmdm;
    private String jstdz;
    private String xdtd;
    private java.math.BigDecimal xs;
    private Integer dyxh;
    private String yqxmdw;
    private String xmjc;
    private Integer zybz;
}
