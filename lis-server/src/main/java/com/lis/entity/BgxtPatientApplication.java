package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("bgxt_patient_application")
public class BgxtPatientApplication {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String applicationNo;

    private String visitType;

    private String idType;

    private String idNumber;

    private String patientName;

    private String gender;

    private String age;

    private String ethnicity;

    private LocalDate birthDate;

    private BigDecimal height;

    private BigDecimal weight;

    private String phone;

    private String aboBlood;

    private String rhBlood;

    private String primaryDiagnosis;

    private String attention;

    private String patientId;

    private String visitNo;

    private String outpatientNo;

    private String inpatientNo;

    private LocalDateTime applicationTime;

    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
