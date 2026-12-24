package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("bgxt_patient_application_item")
public class BgxtPatientApplicationItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long applicationId;

    private String hisOrderItemNo;

    private Integer comboId;

    private String projectName;

    private String specimenType;

    private Integer urgent;

    private String projectCode;

    private String statusCode;

    private String category;

    private BigDecimal amount;

    private Integer printBarcode;

    private LocalDateTime createdAt;
}
