package com.tile.downloader.service;

/**
 * 存储器服务
 * 
 * @author huchao
 */
public interface IStoreService {
    /**
     * 存储
     */
    void store(String root, int x, int y, int z, byte[] content) throws Exception;

}
