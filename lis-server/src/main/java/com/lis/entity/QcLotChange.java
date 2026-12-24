package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 质控品/试剂换批单。 */
@Data
@TableName("qc_lot_change")
public class QcLotChange {

    @TableId(type = IdType.AUTO)
    private Integer changeId;

    private String changeNo;
    private String changeType;
    private Integer zkpid;
    private Integer sbDjid;
    private String oldQcBatch;
    private String newQcBatch;
    private String oldQcLevel;
    private String newQcLevel;
    private LocalDate oldQcQyrq;
    private LocalDate newQcQyrq;
    private LocalDate oldQcSxrq;
    private LocalDate newQcSxrq;
    private String oldBottleNo;
    private String newBottleNo;
    private Integer oldReagentId;
    private Integer newReagentId;
    private String oldReagentBatch;
    private String newReagentBatch;
    private String changeReason;
    private String changeReasonDesc;
    private LocalDateTime planTime;
    private LocalDateTime changeTime;
    private String operatorId;
    private String operatorName;
    private String reviewerId;
    private String reviewerName;
    private LocalDateTime reviewTime;
    private String status;
    private String conclusion;
    private String conclusionRemark;
    private String attachmentUrl;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
