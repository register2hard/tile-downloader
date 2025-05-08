package com.tile.downloader.service;

import com.tile.downloader.entity.DownloadFailTile;

import java.util.List;

public interface IDownloadFailTileService extends IBaseJpaService<DownloadFailTile, Long> {
    List<DownloadFailTile> getTopByTaskId(long taskId, Long offset, int limit);
}
