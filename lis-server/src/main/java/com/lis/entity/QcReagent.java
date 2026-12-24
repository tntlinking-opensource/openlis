package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;

/** 质控试剂信息。 */
@Data
@TableName("qc_reagent")
public class QcReagent {

    @TableId(type = IdType.AUTO)
    private Integer sjid;

    private String sjmc;

    private String ph;

    private LocalDate qyrq;

    private LocalDate sxrq;

    private String sccj;

    private String bz;

    private Integer sybz;
}
