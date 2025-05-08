package com.tile.downloader.service;

import com.tile.downloader.entity.DownloadFailTile;
import com.tile.downloader.entity.DownloadProcess;
import com.tile.downloader.entity.DownloadTask;

import java.util.List;

public interface IDownloadProcessService extends IBaseJpaService<DownloadProcess, Long> {
    /**
     * 执行下载瓦片
     *
     * @param task 下载任务
     * @param process 下载进度
     * @param x 当前下载瓦片的x坐标
     * @param y 当前下载瓦片的y坐标
     * @param z 当前下载瓦片的缩放级别
     */
    void downloadTile(DownloadTask task, DownloadProcess process, int x, int y, int z);

    /**
     * 错误重下
     *
     * @param task 下载任务
     * @param failTile 错误瓦片
     */
    void downloadTile(DownloadTask task, DownloadFailTile failTile);

    List<DownloadProcess> findByTaskId(long taskId);

    /**
     * 拆分任务进度
     *
     * @param task     下载任务
     * @param process  任务进度
     * @return 拆分出新的任务进度
     */
    DownloadProcess splitProcess(DownloadTask task, DownloadProcess process);
}
