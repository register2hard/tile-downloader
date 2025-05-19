package com.tile.downloader.utils;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.thread.ThreadUtil;
import com.tile.downloader.config.DownloaderConfig;
import com.tile.downloader.controller.vo.DownloadParamReqVO;
import com.tile.downloader.entity.DownloadFailTile;
import com.tile.downloader.entity.DownloadProcess;
import com.tile.downloader.entity.DownloadTask;
import com.tile.downloader.entity.TileRange;
import com.tile.downloader.enums.StoreType;
import com.tile.downloader.enums.TaskState;
import com.tile.downloader.enums.TileRangeBelongType;
import com.tile.downloader.exception.BusinessException;
import com.tile.downloader.service.*;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 下载管理器
 * 
 * @author huchao
 */
@Slf4j
@Component
public class DownloadManager implements ApplicationRunner {
    @Resource
    private DownloaderConfig downloaderConfig;
    @Resource
    private IDownloadProcessService downloadProcessService;
    @Resource
    private IDownloadFailTileService downloadFailTileService;
    @Resource
    private IDownloadTaskService downloadTaskService;
    @Resource
    private ITileRangeService tileRangeService;

    // 瓦片下载线程池
    private static ExecutorService downloadProcessPool = null;
    // 任务缓存
    private static final Map<Long, DownloadTask> TASK_HOLDER = new ConcurrentHashMap<>();
    // 分裂锁缓存
    private static final Map<Long, ReentrantLock> SPLIT_LOCK_CACHE = new HashMap<>();

    /**
     * 启动后执行初始化
     */
    @Override
    public void run(ApplicationArguments args) {
        // 初始化瓦片下载线程池
        initDownloadProcessPool();

        // 初始化加载任务
        List<DownloadTask> allTask = downloadTaskService.getAllTask();
        if (CollUtil.isNotEmpty(allTask)) {
            for (DownloadTask task : allTask) {
                TASK_HOLDER.put(task.getId(), task);
            }
        }

        // 初始化分裂锁
        initSplitLocks();
    }

    /**
     * 判断任务是否已经满了
     */
    public boolean isFull() {
        return TASK_HOLDER.size() >= downloaderConfig.getTaskLimit();
    }

    /**
     * 新增下载任务
     */
    @Transactional(rollbackFor = Exception.class)
    public synchronized DownloadTask addTask(DownloadParamReqVO downloadParam) {
        if (isFull()) {
            throw new BusinessException("下载任务已满，请等其他下载任务结束或删除其他下载任务");
        }

        // 任务切分
        List<TileRange> tileRanges = downloadParam.getRanges();
        long count = CollUtil.isEmpty(tileRanges) ? 0 : tileRanges.stream().mapToLong(TileRange::getTotal).sum();
        if (count == 0) {
            throw new BusinessException("当前任务无可下载瓦片,请重新选择");
        }
        DownloadTask task = new DownloadTask();
        task.setTotal(count);
        task.setCreateTime(LocalDateTime.now());
        task.setState(TaskState.PAUSE.getState());
        task.setType(downloadParam.getType());
        if (downloaderConfig.getStoreType() == StoreType.MONGODB) {
            task.setPath(task.getType());
        } else if (downloaderConfig.getStoreType() == StoreType.FILE) {
            task.setPath(downloadParam.getPath() + File.separator + downloadParam.getType());
        } else {
            throw new BusinessException("未知存储方式");
        }
        task.setNorthwestLat(downloadParam.getNorthwest().getLat());
        task.setNorthwestLng(downloadParam.getNorthwest().getLng());
        task.setSoutheastLat(downloadParam.getSoutheast().getLat());
        task.setSoutheastLng(downloadParam.getSoutheast().getLng());
        task.setFailCounter(new AtomicLong(0L));
        task.setCurrentCounter(new AtomicLong(0L));
        task.setRunThreadCounter(new AtomicInteger(0));
        task.setRanges(tileRangeService.listToMap(tileRanges));
        splitTask(task, downloaderConfig.getThreadPoolSize());

        // 存储任务
        downloadTaskService.save(task);
        tileRanges.forEach(r -> {
            r.setBelongType(TileRangeBelongType.TASK.getType());
            r.setBelongId(task.getId());
            r.setTaskId(task.getId());
        });
        tileRangeService.saveBatch(tileRanges);
        task.getProcessList().forEach(p -> p.setTaskId(task.getId()));
        downloadProcessService.saveBatch(task.getProcessList());
        task.getProcessList().forEach(p -> {
            p.getRanges().forEach(r -> {
                r.setBelongType(TileRangeBelongType.PROCESS.getType());
                r.setBelongId(p.getId());
                r.setTaskId(task.getId());
            });
            tileRangeService.saveBatch(p.getRanges());
        });

        // 启动任务
        start(task);

        SPLIT_LOCK_CACHE.put(task.getId(), new ReentrantLock());
        TASK_HOLDER.put(task.getId(), task);
        return task;
    }

    /**
     * 启动任务
     */
    @Transactional(rollbackFor = Exception.class)
    public void start(Long id) {
        DownloadTask task = TASK_HOLDER.get(id);
        if (task == null) {
            throw new BusinessException("任务已不存在");
        }

        synchronized (task) {
            if (task.getState() == TaskState.RUN.getState()) { // 已经开始, 忽略本次操作
                return;
            }
            // 缓存刷新，防止缓存与数据库不一致问题
            DownloadTask dbTask = downloadTaskService.getTaskById(id);
            if (dbTask == null) {
                TASK_HOLDER.remove(id);
                throw new BusinessException("任务已不存在");
            } else {
                BeanUtil.copyProperties(dbTask, task);
            }
            start(task);
        }
    }

    /**
     * 启动任务
     */
    @Transactional(rollbackFor = Exception.class)
    public void start(DownloadTask task) {
        synchronized (task) {
            if (task.getTotal() == task.getCurrentCounter().getAcquire()
                    && task.getFailCounter().getAcquire() == 0) {
                task.setState(TaskState.COMPLETE.getState());
                return;
            }
            if (task.getState() == TaskState.RUN.getState()) { // 已经开始, 忽略本次操作
                return;
            }

            // 执行未完成的分片下载
            List<DownloadProcess> processList = task.getNotFinishedProcessList();
            if (CollUtil.isNotEmpty(processList)) {
                for (int i = 0; i < processList.size(); i++) {
                    if (i >= downloaderConfig.getThreadPoolSize()) {
                        break;
                    }
                    DownloadProcess process = processList.get(i);
                    addProcess(task, () -> execProcess(task, process));
                }
            } else {
                // 错误重下
                List<DownloadFailTile> failTileList = downloadFailTileService.getTopByTaskId(task.getId(), null, 1000 * downloaderConfig.getThreadPoolSize());
                if (failTileList != null && !failTileList.isEmpty()) {
                    List<List<DownloadFailTile>> splitList = splitErrorReDownloadTask(failTileList, downloaderConfig.getThreadPoolSize());
                    Long offset = failTileList.getLast().getId();
                    for (List<DownloadFailTile> subFailTiles : splitList) {
                        addProcess(task, () -> execProcess(task, subFailTiles, offset));
                    }
                }
            }

            // 设置状态 进行中
            task.setState(TaskState.RUN.getState());
        }
    }

    /**
     * 暂停下载任务
     */
    public void pause(Long id) {
        DownloadTask task = TASK_HOLDER.get(id);
        if (task == null) {
            throw new BusinessException("任务已不存在");
        }
        synchronized (task) {
            if (task.getState() == TaskState.COMPLETE.getState()) {
                throw new BusinessException("任务已完成, 无法暂停");
            } else if (task.getState() == TaskState.RUN.getState()) {
                task.setState(TaskState.PAUSE.getState());
            }
        }

        // 等待线程停止
        do {
            ThreadUtil.sleep(500);
        } while (task.getRunThreadCounter().getAcquire() != 0);
    }

    /**
     * 移除下载任务
     */
    public void remove(Long id) {
        DownloadTask task = TASK_HOLDER.get(id);
        if (task == null) {
            throw new BusinessException("任务已不存在");
        }
        synchronized (task) {
            if (task.getState() == TaskState.RUN.getState()) {
                throw new BusinessException("任务运行中, 无法删除");
            }
            downloadTaskService.deleteTaskById(id);
            SPLIT_LOCK_CACHE.remove(task.getId());
            TASK_HOLDER.remove(id);
        }
    }

    /**
     * 获取所有下载任务
     */
    public Collection<DownloadTask> getAllTask() {
        return TASK_HOLDER.values();
    }

    /**
     * 下载执行线程
     */
    private void execProcess(DownloadTask task, DownloadProcess process) {
        try {
            int firstZoom = process.getCurrentZoom();
            int firstX = process.getCurrentX();
            int firstY = process.getCurrentY();
            for (int m = 0; m < process.getRanges().size(); m++) {
                TileRange range = process.getRanges().get(m);
                Integer z = range.getZoom();
                if (z >= firstZoom) {
                    int fromX = z == firstZoom ? firstX : range.getStartX();
                    for (int x = fromX; x <= range.getEndX(); x++) {
                        int fromY;
                        if (z == firstZoom) {
                            if (x == firstX) {
                                fromY = firstY;
                            } else {
                                fromY = task.getRanges().get(z).getStartY();
                            }

                        } else {
                            fromY = task.getRanges().get(z).getStartY();
                        }
                        int toY = x < range.getEndX() ? task.getRanges().get(z).getEndY() : range.getEndY();
                        for (int y = fromY; y <= toY; y++) {
                            if (task.getState() == TaskState.PAUSE.getState()) {
                                return;
                            }
                            if (z == firstZoom && x == firstX && y == firstY) {
                                // 第一个瓦片在项目重启后，存在重复下载的情况，故可能导致重复计数，从而和总数不一致
                                // 判断第一个瓦片是否已经下载过了（无论成功或失败），如果下载过了，则跳过
                                if (process.getSuccess() + process.getFail()
                                        == MapTileUtil.calTileCount(task.getRanges().get(z), range.getStartX(), range.getStartY(), x, y)) {
                                    continue;
                                }
                            }
                            downloadProcessService.downloadTile(task, process, x, y, z);

                            long remain = process.getTotal() - process.getFail() - process.getSuccess();
                            if (remain >= 100
                                    && task.getRunThreadCounter().getAcquire() < downloaderConfig.getThreadPoolSize()) {
                                if (SPLIT_LOCK_CACHE.get(task.getId()).tryLock()) {
                                    try {
                                        if (task.getState() == TaskState.PAUSE.getState()) {
                                            return;
                                        }

                                        if (task.getRunThreadCounter().getAcquire() < downloaderConfig.getThreadPoolSize()) {
                                            DownloadProcess subProcess = downloadProcessService.splitProcess(task, process);
                                            toY = x < range.getEndX() ? task.getRanges().get(z).getEndY() : range.getEndY();
                                            addProcess(task, () -> execProcess(task, subProcess));
                                        }
                                    } catch (RejectedExecutionException e) {
                                        log.error("process任务分裂失败, 线程池已满");
                                        // 即使线程池满了，新增的process也不回滚了；
                                        // 当task process运行完毕会再次检查有没有未执行的process，并再次启动
                                    } finally {
                                        SPLIT_LOCK_CACHE.get(task.getId()).unlock();
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            int remain = task.getRunThreadCounter().getAcquire();
            if (remain == 1) { // 如果存在没有跑的process,则启动
                if (task.getState() == TaskState.RUN.getState()) {
                    List<DownloadProcess> processList = task.getNotFinishedProcessList();
                    if (CollUtil.isNotEmpty(processList)) {
                        for (DownloadProcess p : processList) {
                            if (!Objects.equals(p.getId(), process.getId())) {
                                addProcess(task, () -> execProcess(task, p));
                            }
                        }
                    } else { // process跑完，如果存在失败，则pause，否则complete
                        synchronized (task) {
                            if (task.getFailCounter().getAcquire() > 0) {
                                task.setState(TaskState.PAUSE.getState());
                            } else {
                                task.setState(TaskState.COMPLETE.getState());
                            }
                        }
                    }
                }
            }
            task.getRunThreadCounter().decrementAndGet();
        }
    }

    /**
     * 错误重下执行线程
     */
    private void execProcess(DownloadTask task, List<DownloadFailTile> failTileList, Long offset) {
        try {
            execSubProcess(task, failTileList, offset);
        } finally {
            int remain = task.getRunThreadCounter().getAcquire();
            if (remain == 1) { // 如果有下一批，则继续
                if (task.getState() == TaskState.RUN.getState()) {
                    failTileList = downloadFailTileService.getTopByTaskId(task.getId(), offset, 1000 * downloaderConfig.getThreadPoolSize());
                    if (failTileList != null && !failTileList.isEmpty()) {
                        List<List<DownloadFailTile>> splitList = splitErrorReDownloadTask(failTileList, downloaderConfig.getThreadPoolSize() - 1);
                        Long nextOffset = failTileList.getLast().getId();
                        for (List<DownloadFailTile> subFailTiles : splitList) {
                            addProcess(task, () -> execProcess(task, subFailTiles, nextOffset));
                        }
                    } else { // process跑完，如果存在失败，则pause，否则complete
                        synchronized (task) {
                            if (task.getFailCounter().getAcquire() > 0) {
                                task.setState(TaskState.PAUSE.getState());
                            } else {
                                task.setState(TaskState.COMPLETE.getState());
                            }
                        }
                    }
                }
            }
            task.getRunThreadCounter().decrementAndGet();
        }
    }

    /**
     * 错误重下执行线程-内部执行逻辑
     */
    private void execSubProcess(DownloadTask task, List<DownloadFailTile> failTileList, Long offset) {
        for (int i = 0; i < failTileList.size(); i++) {
            if (task.getState() ==TaskState.PAUSE.getState()) {
                return;
            }

            DownloadFailTile failTile = failTileList.get(i);
            downloadProcessService.downloadTile(task, failTile);

            if ((failTileList.size() - i - 1) >= 100 && task.getRunThreadCounter().getAcquire() < downloaderConfig.getThreadPoolSize()) {
                List<List<DownloadFailTile>> subList;
                if (SPLIT_LOCK_CACHE.get(task.getId()).tryLock()) {
                    try {
                        if (task.getState() == TaskState.PAUSE.getState()) {
                            return;
                        }
                        if (task.getRunThreadCounter().getAcquire() < downloaderConfig.getThreadPoolSize()) {
                            List<DownloadFailTile> remainList = failTileList.subList(i + 1, failTileList.size());
                            subList = splitErrorReDownloadTask(remainList, 2);
                            List<DownloadFailTile> lastList = subList.getLast();
                            addProcess(task, () -> execProcess(task, lastList, offset));
                        } else {
                            subList = null;
                        }
                    } catch (RejectedExecutionException e) {
                        log.error("redo任务分裂失败, 线程池已满");
                        subList = null;
                    } finally {
                        SPLIT_LOCK_CACHE.get(task.getId()).unlock();
                    }
                    if (subList != null) {
                        execSubProcess(task, subList.getFirst(), offset);
                        return;
                    }
                }
            }
        }
    }

    /**
     * 将下载线程加入线程池执行
     */
    private void addProcess(DownloadTask task, Runnable runnable) {
        task.getRunThreadCounter().incrementAndGet();
        downloadProcessPool.execute(runnable);
    }

    /**
     * 将任务进行拆分，用于分配给多线程执行
     */
    private void splitTask(DownloadTask task, int threadNum) {
        Long total = task.getTotal();
        List<TileRange> taskRanges = new ArrayList<>(task.getRanges().values());
        long avg;
        int actualThreadNum;
        if (total < threadNum) {
            actualThreadNum = total.intValue();
            avg = 1;
        } else {
            avg = total / threadNum;
            actualThreadNum = threadNum;
        }
        int currentZoom = taskRanges.getFirst().getZoom();
        int currentX = taskRanges.getFirst().getStartX();
        int currentY = taskRanges.getFirst().getStartY();
        int currentIdx = 0;
        List<DownloadProcess> processList = new ArrayList<>();
        for (int i = 0; i < actualThreadNum; i++) {
            DownloadProcess process = new DownloadProcess();
            process.setSuccess(0L);
            process.setFail(0L);
            process.setCurrentX(currentX);
            process.setCurrentY(currentY);
            process.setCurrentZoom(currentZoom);
            if (i == actualThreadNum - 1) {
                process.setTotal(total - avg * i);
            } else {
                process.setTotal(avg);
            }
            List<TileRange> processRanges = new ArrayList<>();
            long sum = 0;
            for (int k = currentIdx; k < taskRanges.size(); k++) {
                currentIdx = k;
                long count = MapTileUtil.calTileCount(taskRanges.get(k), currentX, currentY);
                TileRange nextRange = null;
                TileRange cRange;
                if (sum + count >= process.getTotal()) {
                    cRange = MapTileUtil.offsetRange(taskRanges.get(k), currentX, currentY, process.getTotal() - sum);

                    sum = process.getTotal();
                    if (Objects.equals(cRange.getEndX(), taskRanges.get(k).getEndX())
                            && Objects.equals(cRange.getEndY(), taskRanges.get(k).getEndY())) {
                        if (k < taskRanges.size() - 1) {
                            currentIdx++;
                            nextRange = taskRanges.get(k + 1);
                        }
                    } else {
                        nextRange = new TileRange();
                        nextRange.setZoom(cRange.getZoom());
                        if (cRange.getEndY() < taskRanges.get(k).getEndY()) {
                            nextRange.setStartX(cRange.getEndX());
                            nextRange.setStartY(cRange.getEndY() + 1);
                        } else {
                            nextRange.setStartX(cRange.getStartX() + 1);
                            nextRange.setStartY(taskRanges.get(k).getStartY());
                        }
                    }
                } else {
                    cRange = new TileRange();
                    cRange.setZoom(taskRanges.get(k).getZoom());
                    cRange.setStartX(currentX);
                    cRange.setStartY(currentY);
                    cRange.setEndX(taskRanges.get(k).getEndX());
                    cRange.setEndY(taskRanges.get(k).getEndY());

                    sum += count;
                    nextRange = taskRanges.get(k + 1);
                    currentIdx++;
                }
                cRange.setTotal(MapTileUtil.calTileCount(taskRanges.get(k), cRange.getStartX(), cRange.getStartY(), cRange.getEndX(), cRange.getEndY()));
                processRanges.add(cRange);
                if (nextRange != null) {
                    currentZoom = nextRange.getZoom();
                    currentX = nextRange.getStartX();
                    currentY = nextRange.getStartY();
                }
                if (sum == process.getTotal()) {
                    process.setRanges(processRanges);
                    break;
                }
            }
            processList.add(process);
        }
        task.setProcessList(processList);
    }

    /**
     * 错误重下任务拆分，跟正常任务不同点：tile并不一定连续
     */
    private List<List<DownloadFailTile>> splitErrorReDownloadTask(List<DownloadFailTile> failTileList, int threadNum) {
        int total = failTileList.size();
        int avg;
        int actualThreadNum;
        if (total < threadNum) {
            actualThreadNum = total;
            avg = 1;
        } else {
            avg = total / threadNum;
            actualThreadNum = threadNum;
        }

        List<List<DownloadFailTile>> splitList = new ArrayList<>();
        int from = 0;
        int to = from + avg;
        for (int i = 0; i < actualThreadNum; i++) {
            splitList.add(failTileList.subList(from, to));
            if (i < actualThreadNum - 1) {
                from = to;
                to = from + avg;
            }
        }
        return splitList;
    }

    /**
     * 初始化线程池
     */
    private synchronized void initDownloadProcessPool() {
        if (downloadProcessPool == null) {
            downloadProcessPool = new ThreadPoolExecutor(
                    Runtime.getRuntime().availableProcessors() / 2,
                    downloaderConfig.getThreadPoolSize() * downloaderConfig.getTaskLimit(),
                    60,
                    TimeUnit.SECONDS,
                    new LinkedBlockingQueue<>(downloaderConfig.getThreadPoolSize()));
        }
    }

    /**
     * 初始化分裂锁
     */
    private synchronized void initSplitLocks() {
        for (Long id : TASK_HOLDER.keySet()) {
            SPLIT_LOCK_CACHE.put(id, new ReentrantLock());
        }
    }
}
