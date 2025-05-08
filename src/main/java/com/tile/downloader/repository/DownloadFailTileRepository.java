package com.tile.downloader.repository;

import com.tile.downloader.entity.DownloadFailTile;
import org.springframework.stereotype.Repository;

@Repository
public interface DownloadFailTileRepository extends BaseRepository<DownloadFailTile, Long> {
}
