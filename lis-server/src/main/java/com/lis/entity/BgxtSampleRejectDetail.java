package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("bgxt_sample_reject_detail")
public class BgxtSampleRejectDetail {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Integer rejectId;
    private Integer brxxId;
    private String barcode;
    private String unqualifiedCategory;
    private String unqualifiedType;
    private String specificReason;
    private String clinicalNotifier;
    private Integer labReason;
    private String groupName;
    private String collectorCode;
    private String collectorName;
    private String handlingMeasures;
    private String photoName;
    private String photoData;
    private LocalDateTime createTime;
}
