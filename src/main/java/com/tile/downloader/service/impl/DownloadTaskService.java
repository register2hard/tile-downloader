package com.tile.downloader.service.impl;

import com.tile.downloader.entity.DownloadProcess;
import com.tile.downloader.entity.DownloadTask;
import com.tile.downloader.entity.TileRange;
import com.tile.downloader.enums.TaskState;
import com.tile.downloader.repository.DownloadTaskRepository;
import com.tile.downloader.service.IDownloadProcessService;
import com.tile.downloader.service.IDownloadTaskService;
import com.tile.downloader.service.ITileRangeService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Service
public class DownloadTaskService extends BaseJpaService<DownloadTaskRepository, DownloadTask, Long> implements IDownloadTaskService {

    @Resource
    private ITileRangeService tileRangeService;
    @Resource
    private IDownloadProcessService downloadProcessService;
    @Autowired
    private DownloadFailTileService downloadFailTileService;

    @Override
    public DownloadTask getTaskById(Long id) {
        Optional<DownloadTask> taskOptional = this.findById(id);
        DownloadTask task = null;
        if (taskOptional.isPresent()) {
            task = taskOptional.get();
            fillTask(task);
        }
        return task;
    }

    @Override
    public List<DownloadTask> getAllTask() {
        List<DownloadTask> taskList = this.findAll();
        if (taskList != null && !taskList.isEmpty()) {
            for (DownloadTask task : taskList) {
                fillTask(task);
            }
        }
        return taskList;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTaskById(Long id) {
        tileRangeService.delete((root, query, criteriaBuilder) -> criteriaBuilder.and(criteriaBuilder.equal(root.get("taskId"), id)));
        downloadProcessService.delete((root, query, criteriaBuilder) -> criteriaBuilder.and(criteriaBuilder.equal(root.get("taskId"), id)));
        downloadFailTileService.delete((root, query, criteriaBuilder) -> criteriaBuilder.and(criteriaBuilder.equal(root.get("taskId"), id)));
        this.deleteById(id);
    }

    private void fillTask(DownloadTask task) {
        // 加载任务瓦片
        List<TileRange> taskRanges = tileRangeService.findTaskRanges(task.getId());
        task.setRanges(tileRangeService.listToMap(taskRanges));

        // 加载任务进度
        List<DownloadProcess> processes = downloadProcessService.findByTaskId(task.getId());
        task.setProcessList(processes);

        // 获取错误数
        long fail = downloadFailTileService.count((root, query, criteriaBuilder) -> criteriaBuilder.and(criteriaBuilder.equal(root.get("taskId"), task.getId())));

        // 加载各进度瓦片
        long current = 0L;
        Map<Long, DownloadProcess> processMap = new HashMap<>();
        for (DownloadProcess process : processes) {
            processMap.put(process.getId(), process);
            current += process.getSuccess() + process.getFail();
        }
        List<TileRange> processRanges = tileRangeService.findProcessRanges(task.getId());
        processRanges.forEach(processRange -> processMap.get(processRange.getBelongId()).addRange(processRange));

        task.setFailCounter(new AtomicLong(fail));
        task.setCurrentCounter(new AtomicLong(current));
        task.setRunThreadCounter(new AtomicInteger(0));

        task.setState((current == task.getTotal() && fail == 0) ? TaskState.COMPLETE.getState() : TaskState.PAUSE.getState());
    }
}
