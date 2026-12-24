package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 质控瓶信息。 */
@Data
@TableName("qc_bottle")
public class QcBottle {

    @TableId(type = IdType.AUTO)
    private Integer bottleId;

    private Integer zkpid;
    private Integer sbDjid;
    private String qcBatch;
    private String qcLevel;
    private String bottleNo;
    private LocalDate openDate;
    private LocalDate expiryDate;
    private Integer reagentId;
    private String reagentBatch;
    private String status;
    private LocalDateTime activateTime;
    private LocalDateTime stopTime;
    private String operatorId;
    private String operatorName;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
