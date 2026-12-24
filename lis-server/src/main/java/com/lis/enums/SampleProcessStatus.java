package com.lis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SampleProcessStatus {
    BARCODE_PRINTED(0, "已打条码"),
    COLLECTED(1, "已采集"),
    SENT_OUT(2, "已送出"),
    RECEIVED(3, "已核收"),
    TESTING(4, "检验中"),
    FIRST_REVIEWED(5, "已初审"),
    FINAL_REVIEWED(6, "已复审"),
    REPORT_PRINTED(7, "已打印报告"),
    AUDIT_CANCELLED(8, "取消审核"),
    REJECTED(9, "已拒收");

    private final int code;
    private final String desc;

    public static SampleProcessStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (SampleProcessStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }

    public static String getDesc(Integer code) {
        SampleProcessStatus status = fromCode(code);
        return status == null ? "未知" : status.desc;
    }
}
