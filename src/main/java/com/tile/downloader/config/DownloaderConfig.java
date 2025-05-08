package com.tile.downloader.config;

import com.tile.downloader.enums.StoreType;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 系统配置信息类
 * 
 * @author huchao
 *
 */
@Getter
@Setter
@ConfigurationProperties(prefix = "custom.downloader")
public class DownloaderConfig {
    /**
     * 下载任务数量限制
     */
    private int taskLimit = 1;

    /**
     * 后台瓦片下载线程数量，这个是java线程数，现在个人电脑配置50基本没压力
     */
    private int threadPoolSize = 5;

    /**
     * 存储方式
     */
    private StoreType storeType = StoreType.FILE;
}
