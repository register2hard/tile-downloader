package com.tile.downloader.service;

import com.tile.downloader.entity.TileRange;

import java.util.LinkedHashMap;
import java.util.List;

public interface ITileRangeService extends IBaseJpaService<TileRange, Long> {
    List<TileRange> findTaskRanges(long taskId);

    List<TileRange> findProcessRanges(long taskId);

    LinkedHashMap<Integer, TileRange> listToMap(List<TileRange> rangeList);
}
