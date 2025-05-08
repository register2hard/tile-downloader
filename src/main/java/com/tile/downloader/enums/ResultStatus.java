package com.tile.downloader.enums;

import lombok.Getter;

/**
 * 返回结果状态
 * 
 * @author huchao
 *
 */
@Getter
public enum ResultStatus {

    SUCCESS("0", "操作成功"), ERROR("-1", "操作失败");

    private final String code;
    private final String msg;

    ResultStatus(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
