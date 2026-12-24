package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("bgxt_outpatient_sampling")
public class BgxtOutpatientSampling {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer sampleId;

    private String barcodeNo;

    private Integer sampleStatus;

    private String collectorCode;

    private String collectorName;

    private LocalDateTime samplingTime;

    private String sampleSite;

    private String lastAction;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
