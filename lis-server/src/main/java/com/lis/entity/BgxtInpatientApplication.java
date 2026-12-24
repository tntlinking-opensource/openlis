package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("bgxt_inpatient_application")
public class BgxtInpatientApplication {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String applicationNo;

    private String barcodeNo;

    private Integer sampleId;

    private String patientId;

    private String visitNo;

    private String patientName;

    private String bedNo;

    private String gender;

    private String age;

    private String ageUnit;

    private String specimenTypeCode;

    private String specimenType;

    private String containerType;

    private String testItems;

    private String specialDisease;

    private String idCard;

    private String deptCode;

    private String deptName;

    private String doctorCode;

    private String doctorName;

    private LocalDateTime applicationTime;

    private Integer urgency;

    private Integer externalFlag;

    private Integer invalidFlag;

    private Integer sampleStatus;

    private String samplerCode;

    private String samplerName;

    private LocalDateTime samplingTime;

    private LocalDateTime hisSyncedAt;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
