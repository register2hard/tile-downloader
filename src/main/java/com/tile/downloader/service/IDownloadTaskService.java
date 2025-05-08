package com.tile.downloader.service;

import com.tile.downloader.entity.DownloadTask;

import java.util.List;

public interface IDownloadTaskService extends IBaseJpaService<DownloadTask, Long> {

    DownloadTask getTaskById(Long id);

    List<DownloadTask> getAllTask();

    void deleteTaskById(Long id);
}
