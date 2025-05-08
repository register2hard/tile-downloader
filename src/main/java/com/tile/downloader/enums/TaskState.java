package com.tile.downloader.enums;

import lombok.Getter;

/**
 * 下载任务状态
 * 
 * @author huchao
 */
@Getter
public enum TaskState {
    RUN(0, "进行中"),
    PAUSE(1, "已暂停"),
    COMPLETE(2, "已完成");

    private final int state;
    private final String info;

    TaskState(int state, String info) {
        this.state = state;
        this.info = info;
    }
}
