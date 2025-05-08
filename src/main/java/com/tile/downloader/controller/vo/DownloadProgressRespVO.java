package com.tile.downloader.controller.vo;

import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 下载瓦片进度的响应
 *
 * @author huchao
 *
 */
@Getter
@Setter
public class DownloadProgressRespVO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务ID
     */
    private Long taskId;

    /**
     * 状态，参加TaskState
     */
    private int state;

    /**
     * 总数
     */
    private long total;

    /**
     * 当前正在下载
     */
    private long current;

    /**
     * 错误数
     */
    private long fail;

    /**
     * 成功数
     */
    private long success;
}
