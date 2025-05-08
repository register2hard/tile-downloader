package com.tile.downloader.controller;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.mongodb.client.gridfs.GridFSBuckets;
import com.mongodb.client.gridfs.model.GridFSFile;
import com.tile.downloader.enums.TaskState;
import com.tile.downloader.service.impl.MongodbStoreService;
import com.tile.downloader.utils.DownloadManager;
import com.tile.downloader.bean.ResultData;
import com.tile.downloader.entity.DownloadTask;
import com.tile.downloader.bean.Tile;
import com.tile.downloader.config.DownloaderConfig;
import com.tile.downloader.controller.vo.DownloadParamReqVO;
import com.tile.downloader.controller.vo.DownloadProgressRespVO;
import com.tile.downloader.enums.StoreType;
import com.tile.downloader.exception.BusinessException;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsCriteria;
import org.springframework.data.mongodb.gridfs.GridFsOperations;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.io.IOException;
import java.util.*;

@Slf4j
@RestController
@RequestMapping("/map")
public class MapController {
    @Resource
    private DownloaderConfig downloaderConfig;
    @Resource
    private DownloadManager downloadManager;
    @Autowired(required = false)
    private MongoDatabaseFactory mongoDatabaseFactory;
    @Autowired(required = false)
    @Qualifier("mongodbStoreService")
    private MongodbStoreService mongodbStoreService;


    /**
     * 当使用mongo存储瓦片时，查看瓦片
     */
    @GetMapping("/viewTile/{type}")
    public void viewTile(Tile tile, @PathVariable String type, HttpServletResponse response) throws IOException {
        if (downloaderConfig.getStoreType() != StoreType.MONGODB) {
            throw new BusinessException("使用mongodb存储时才需要使用该方式查看瓦片，请切换至使用文件存储中的瓦片");
        }

        GridFsOperations gridFsTemplate = mongodbStoreService.getGridFsOperations(type);
        if (gridFsTemplate == null) {
            throw new BusinessException("mongodb配置异常");
        }
        Query query = new Query();
        query.addCriteria(GridFsCriteria.whereFilename().is(tile.getZoom() + "_" + tile.getX() + "_" + tile.getY() + ".png"));
        GridFSFile gridFSFile = gridFsTemplate.findOne(query);
        if (gridFSFile != null) {
            GridFSBuckets.create(mongoDatabaseFactory.getMongoDatabase(), type).downloadToStream(gridFSFile.getId(), response.getOutputStream());
        }
    }

    /**
     * 下载瓦片
     */
    @PostMapping("/startDownload")
    public ResultData<DownloadProgressRespVO> startDownload(@RequestBody DownloadParamReqVO downloadParam) {
        DownloadTask task = downloadManager.addTask(downloadParam);
        DownloadProgressRespVO progress = new DownloadProgressRespVO();
        progress.setTaskId(task.getId());
        progress.setState(0);
        progress.setTotal(task.getTotal());
        progress.setCurrent(0);
        progress.setFail(0);
        progress.setSuccess(0);
        return ResultData.success(progress);
    }

    /**
     * 开始任务
     */
    @PutMapping("/start/{id}")
    public ResultData<Void> startTask(@PathVariable Long id) {
        downloadManager.start(id);
        return ResultData.success();
    }

    /**
     * 暂停任务
     */
    @PutMapping("/pause/{id}")
    public ResultData<Void> pauseTask(@PathVariable Long id) {
        downloadManager.pause(id);
        return ResultData.success();
    }

    /**
     * 删除任务
     */
    @DeleteMapping("/remove/{id}")
    public ResultData<Void> removeTask(@PathVariable Long id) {
        downloadManager.remove(id);
        return ResultData.success();
    }

    /**
     * 获取指定目录的下一级目录结构
     * 
     * @param currentPath 当前路径
     * @return 下级路径
     */
    @GetMapping("/listFolder")
    public ResultData<List<String>> listFolder(String currentPath) {
        List<String> list = new ArrayList<>();
        File[] files;
        if (StrUtil.isBlank(currentPath)) {
            // 获取盘符
            files = File.listRoots();
            for (File file : files) {
                list.add(file.toString().replace(File.separator, ""));
            }
        } else {
            // 获取文件夹
            files = new File(currentPath, File.separator).listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory() && !file.isHidden()) {
                        list.add(file.getName());
                    }
                }
            }
        }
        return ResultData.success(list);
    }

    /**
     * 查看所有任务下载进度
     */
    @GetMapping("/getProgress")
    public ResultData<Map<Long, DownloadProgressRespVO>> getProgress() {
        Map<Long, DownloadProgressRespVO> result = new HashMap<>();
        Collection<DownloadTask> allTask = downloadManager.getAllTask();
        if (CollUtil.isNotEmpty(allTask)) {
            for (DownloadTask task : allTask) {
                DownloadProgressRespVO progress = new DownloadProgressRespVO();
                progress.setTaskId(task.getId());
                int state = task.getState();
                if (state == TaskState.PAUSE.getState()) { // 如果task已经设置了暂停态，但线程未完全结束，则返回前端状态仍然为run
                    int runThreadCount = task.getRunThreadCounter().getAcquire();
                    log.info("task:{}处于暂停态，当前运行中的线程数:{}", task.getId(), runThreadCount);
                    if (runThreadCount > 0) {
                        state = TaskState.RUN.getState();
                    }
                }
                progress.setState(state);
                progress.setTotal(task.getTotal());
                progress.setCurrent(task.getCurrentCounter().getAcquire());
                progress.setFail(task.getFailCounter().getAcquire());
                progress.setSuccess(progress.getCurrent() - progress.getFail());
                result.put(task.getId(), progress);
            }
        }
        return ResultData.success(result);
    }

    /**
     * 获取存储服务是否是mongodb
     */
    @GetMapping("/useMongodbStore")
    public ResultData<Boolean> useMongodbStore() {
        return ResultData.success(StoreType.MONGODB.equals(downloaderConfig.getStoreType()));
    }
}
