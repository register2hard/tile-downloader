package com.tile.downloader.repository;

import com.tile.downloader.entity.DownloadProcess;
import org.springframework.stereotype.Repository;

@Repository
public interface DownloadProcessRepository extends BaseRepository<DownloadProcess, Long> {
}
