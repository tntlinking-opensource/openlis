package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 换批项目比对明细。 */
@Data
@TableName("qc_lot_change_item")
public class QcLotChangeItem {

    @TableId(type = IdType.AUTO)
    private Integer itemId;

    private Integer changeId;
    private Integer zkxmid;
    private String qcLevel;
    private String oldTargetBz;
    private String oldTargetBzc;
    private String newTargetBz;
    private String newTargetBzc;
    private String oldZkdz;
    private String oldZkgz;
    private String newZkdz;
    private String newZkgz;
    private String oldBatchMean;
    private String oldBatchSd;
    private String newBatchMean;
    private String newBatchSd;
    private String biasValue;
    private String allowedBias;
    private Integer passFlag;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
