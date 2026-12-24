package com.lis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 质控规则套
 */
@Data
@TableName("zk_gzt")
public class ZkGzt {

    @TableId(type = IdType.AUTO)
    private Integer gztid;

    /** 规则套编号 */
    private String gztbh;

    /** 规则套名称 */
    private String gztmc;

    /** 规则套说明 */
    private String gzsm;

    /** 排序号 */
    private Integer xh;

    /** 使用标志: 1=启用, 0=停用 */
    private Integer sybz;

    private LocalDateTime cjsj;

    private LocalDateTime xgsj;

    /** 规则条数（非数据库字段） */
    @TableField(exist = false)
    private Integer ruleCount;
}
