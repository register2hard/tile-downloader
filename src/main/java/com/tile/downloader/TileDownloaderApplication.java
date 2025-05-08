package com.tile.downloader;

import com.tile.downloader.config.DownloaderConfig;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@EnableConfigurationProperties({ DownloaderConfig.class })
@EntityScan(basePackages = "com.tile.downloader.entity")
@EnableJpaRepositories(basePackages = "com.tile.downloader.repository")
public class TileDownloaderApplication {

    public static void main(String[] args) {
        SpringApplication.run(TileDownloaderApplication.class, args);
    }

}
