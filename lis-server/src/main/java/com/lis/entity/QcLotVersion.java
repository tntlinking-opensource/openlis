package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 质控品批号版本。 */
@Data
@TableName("qc_lot_version")
public class QcLotVersion {

    @TableId(type = IdType.AUTO)
    private Integer lotVersionId;

    private Integer zkpid;
    private Integer sbDjid;
    private Integer zkxmid;
    private String qcBatch;
    private String qcLevel;
    private Integer reagentId;
    private String reagentBatch;
    private String bottleNo;
    private String targetBz;
    private String targetBzc;
    private String zkdz;
    private String zkgz;
    private LocalDateTime effectiveFrom;
    private LocalDateTime effectiveTo;
    private String status;
    private Integer changeId;
    private Integer bottleId;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
