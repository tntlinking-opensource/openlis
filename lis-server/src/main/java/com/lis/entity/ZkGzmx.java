package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 质控规则明细
 */
@Data
@TableName("zk_gzmx")
public class ZkGzmx {

    @TableId(type = IdType.AUTO)
    private Integer gzid;

    /** 规则套ID */
    private Integer gztid;

    /** 规则代码 */
    private String gzdm;

    /** 规则名称 */
    private String gzmc;

    /** 规则描述 */
    private String gzms;

    /** 排序号 */
    private Integer xh;

    /** 使用标志: 1=启用, 0=停用 */
    private Integer sybz;
}
