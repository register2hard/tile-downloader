package com.tile.downloader.repository;

import com.tile.downloader.entity.DownloadTask;
import org.springframework.stereotype.Repository;

@Repository
public interface DownloadTaskRepository extends BaseRepository<DownloadTask, Long> {

}
