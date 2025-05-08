package com.tile.downloader.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 下载任务
 * 
 * @author huchao
 */
@Data
@Entity
@Table(name = "download_task")
public class DownloadTask implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前任务ID
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 下载地图类型, 参见MapType
     */
    @Column(updatable = false)
    private String type;

    /**
     * 下载保存路径
     */
    @Column(updatable = false)
    private String path;

    /**
     * 东南点
     */
    @Column(updatable = false)
    private Double southeastLng;
    @Column(updatable = false)
    private Double southeastLat;

    /**
     * 西北点
     */
    @Column(updatable = false)
    private Double northwestLng;
    @Column(updatable = false)
    private Double northwestLat;

    /**
     * 任务瓦片总数
     */
    @Column(updatable = false)
    private Long total;

    /**
     * 创建时间
     */
    @Column(updatable = false)
    private LocalDateTime createTime;

    /**
     * 当前任务状态, 参加TaskState
     */
    @Transient
    private volatile int state;

    /**
     * 各个线程进度
     */
    @Transient
    private List<DownloadProcess> processList;

    /**
     * 各缩放级别瓦片范围
     */
    @Transient
    private LinkedHashMap<Integer, TileRange> ranges;

    /**
     * 失败计数器
     */
    @Transient
    private AtomicLong failCounter;

    /**
     * 进度计数器（包括成功和失败）
     */
    @Transient
    private AtomicLong currentCounter;

    /**
     * 运行中线程数计数器
     */
    @Transient
    private AtomicInteger runThreadCounter;

    @Transient
    public List<DownloadProcess> getNotFinishedProcessList() {
        List<DownloadProcess> notFinishedProcessList = new ArrayList<>();
        for (DownloadProcess process : processList) {
            if (process.getSuccess() + process.getFail() < process.getTotal()) {
                notFinishedProcessList.add(process);
            }
        }
        return notFinishedProcessList;
    }
}
