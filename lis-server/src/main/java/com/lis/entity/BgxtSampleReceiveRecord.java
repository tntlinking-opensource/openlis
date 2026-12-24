package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("bgxt_sample_receive_record")
public class BgxtSampleReceiveRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer brxxId;
    private String barcode;
    private String patientId;
    private String patientName;
    private String sex;
    private String age;
    private String patientType;
    private String projectName;
    private String sampleNo;
    private Integer instrumentId;
    private String instrumentName;
    private BigDecimal price;
    private String sampleType;
    private String idNumber;
    private String phone;
    private String department;
    private String bedNumber;
    private Integer urgency;
    private Integer externalFlag;
    private LocalDateTime receiveTime;
    private String receiverCode;
    private String receiverName;
    private Integer canceled;
    private LocalDateTime cancelTime;
    private String cancelReason;
    private LocalDateTime createdAt;
}
