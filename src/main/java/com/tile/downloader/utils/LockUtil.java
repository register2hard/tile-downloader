package com.tile.downloader.utils;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * 同步锁工具类
 *
 * @author huchao
 */
public class LockUtil {
    private static final ConcurrentHashMap<String, ReentrantLock> LOCK_CACHE = new ConcurrentHashMap<>();

    /**
     * 同步锁: 锁定竞争资源 key, 只有持有key的锁线程才能执行statement
     * 例如 防止多线程同时处理同一单号
     *
     * @param key       要锁定的key
     * @param statement 要执行的逻辑
     */
    public static void exec(String key, Runnable statement) {
        ReentrantLock lock = getLock(key);
        try {
            statement.run();
        } finally {
            releaseLock(key, lock);
        }
    }

    /**
     * 同步锁: 锁定竞争资源 key, 只有持有key的锁线程才能执行statement
     * 例如 防止多线程同时处理同一单号
     *
     * @param key       要锁定的key
     * @param supplier 要执行的逻辑
     * @return 执行结果
     */
    public static <V> V exec(String key, Supplier<? extends V> supplier) {
        ReentrantLock lock = getLock(key);
        try {
            return supplier.get();
        } finally {
            releaseLock(key, lock);
        }
    }

    public static ReentrantLock getLock(String key) {
        ReentrantLock currLock = null;
        ReentrantLock lockInCache;
        do {
            if (currLock != null) {
                currLock.unlock();
            }
            currLock = LOCK_CACHE.computeIfAbsent(key, k -> new ReentrantLock());
            currLock.lock();
            lockInCache = LOCK_CACHE.get(key);
        } while (lockInCache == null || currLock != lockInCache);
        return currLock;
    }

    public static void releaseLock(String key, ReentrantLock lock) {
        if (lock.getQueueLength() == 0) {
            LOCK_CACHE.remove(key);
        }
        lock.unlock();
    }
}
