package com.tile.downloader.service.impl;

import cn.hutool.http.HttpUtil;
import com.tile.downloader.config.MapTileConfig;
import com.tile.downloader.entity.DownloadFailTile;
import com.tile.downloader.entity.DownloadProcess;
import com.tile.downloader.entity.DownloadTask;
import com.tile.downloader.entity.TileRange;
import com.tile.downloader.enums.TileRangeBelongType;
import com.tile.downloader.exception.BusinessException;
import com.tile.downloader.repository.DownloadProcessRepository;
import com.tile.downloader.service.IDownloadFailTileService;
import com.tile.downloader.service.IDownloadProcessService;
import com.tile.downloader.service.IStoreService;
import com.tile.downloader.service.ITileRangeService;
import com.tile.downloader.utils.MapTileUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class DownloadProcessService extends BaseJpaService<DownloadProcessRepository, DownloadProcess, Long> implements IDownloadProcessService {
    @Resource
    private MapTileConfig mapTileConfig;
    @Resource
    private IStoreService storeService;
    @Resource
    private IDownloadFailTileService downloadFailTileService;
    @Resource
    private ITileRangeService tileRangeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void downloadTile(DownloadTask task, DownloadProcess process, int x, int y, int z) {
        String url = mapTileConfig.getTileUrlByMapType(task.getType(), x, y, z);
        try {
            byte[] content = HttpUtil.downloadBytes(url);
            if (content != null && content.length > 0) {
                storeService.store(task.getPath(), x, y, z, content);
            } else {
                throw new BusinessException("download error");
            }
            // 下载成功
            process.setSuccess(process.getSuccess() + 1);
        } catch (Exception e) {
            log.info("下载失败:{}", url);
            log.error(e.getMessage(), e);

            // 下载失败
            process.setFail(process.getFail() + 1);
            task.getFailCounter().incrementAndGet();
            DownloadFailTile failTile = new DownloadFailTile();
            failTile.setX(x);
            failTile.setY(y);
            failTile.setZoom(z);
            failTile.setTaskId(task.getId());
            downloadFailTileService.save(failTile);
        }
        process.setCurrentX(x);
        process.setCurrentY(y);
        process.setCurrentZoom(z);
        task.getCurrentCounter().incrementAndGet();
        repository.save(process);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void downloadTile(DownloadTask task, DownloadFailTile failTile) {
        String url = mapTileConfig.getTileUrlByMapType(task.getType(), failTile.getX(), failTile.getY(), failTile.getZoom());
        try {
            byte[] content = HttpUtil.downloadBytes(url);
            if (content != null && content.length > 0) {
                storeService.store(task.getPath(), failTile.getX(), failTile.getY(), failTile.getZoom(), content);
            } else {
                throw new BusinessException("download error");
            }
            // 下载成功
            downloadFailTileService.deleteById(failTile.getId());
            task.getFailCounter().decrementAndGet();
        } catch (Exception e) {
            log.info("再次下载失败:{}", url);
            log.error(e.getMessage(), e);
        }
    }

    @Override
    public List<DownloadProcess> findByTaskId(long taskId) {
        return this.findAll(
                Example.of(DownloadProcess.builder()
                        .taskId(taskId)
                        .build()),
                Sort.by("id").ascending()
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DownloadProcess splitProcess(DownloadTask task, DownloadProcess process) {
        long remain = process.getTotal() - process.getFail() - process.getSuccess();
        DownloadProcess subProcess = new DownloadProcess();
        List<TileRange> subProcessRanges = new ArrayList<>();
        long avg = remain / 2;
        long sum = 0;
        for (int i = process.getRanges().size() - 1; i >= 0; i--) {
            TileRange cRange = process.getRanges().get(i);
            TileRange subRange;
            if (sum + cRange.getTotal() > avg) {
                long subTotal = avg - sum;
                long splitTotal = cRange.getTotal() - subTotal;
                TileRange taskRange = task.getRanges().get(cRange.getZoom());
                TileRange splitRange = MapTileUtil.offsetRange(taskRange, cRange.getStartX(), cRange.getStartY(), splitTotal);
                subRange = new TileRange();
                if (Objects.equals(splitRange.getEndY(), taskRange.getEndY())) {
                    subRange.setStartX(splitRange.getEndX() + 1);
                    subRange.setStartY(taskRange.getStartY());
                } else {
                    subRange.setStartX(splitRange.getEndX());
                    subRange.setStartY(splitRange.getEndY() + 1);
                }
                subRange.setEndX(cRange.getEndX());
                subRange.setEndY(cRange.getEndY());
                subRange.setZoom(cRange.getZoom());
                subRange.setTotal(avg - sum);

                cRange.setEndX(splitRange.getEndX());
                cRange.setEndY(splitRange.getEndY());
                cRange.setTotal(splitTotal);
                tileRangeService.save(cRange);
            } else {
                subRange = cRange;
                process.getRanges().remove(i);
            }

            subProcessRanges.add(subRange);
            sum += subRange.getTotal();
            if (sum >= avg) {
                break;
            }
        }

        subProcess.setTotal(avg);
        Collections.reverse(subProcessRanges);
        subProcess.setRanges(subProcessRanges);
        subProcess.setFail(0L);
        subProcess.setSuccess(0L);
        subProcess.setCurrentX(subProcessRanges.getFirst().getStartX());
        subProcess.setCurrentY(subProcessRanges.getFirst().getStartY());
        subProcess.setCurrentZoom(subProcessRanges.getFirst().getZoom());
        subProcess.setTaskId(task.getId());
        this.save(subProcess);
        subProcessRanges.forEach(tileRange -> {
            tileRange.setTaskId(task.getId());
            tileRange.setBelongType(TileRangeBelongType.PROCESS.getType());
            tileRange.setBelongId(subProcess.getId());
        });
        tileRangeService.saveBatch(subProcessRanges);
        task.getProcessList().add(subProcess);

        process.setTotal(process.getTotal() - subProcess.getTotal());
        this.save(process);
        return subProcess;
    }
}
