package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 质控瓶项目靶值与在控范围。 */
@Data
@TableName("qc_bottle_item")
public class QcBottleItem {

    @TableId(type = IdType.AUTO)
    private Integer itemId;

    private Integer bottleId;
    private Integer zkxmid;
    private String targetBz;
    private String targetBzc;
    private String zkdz;
    private String zkgz;
    private String batchMean;
    private String batchSd;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
