package com.tile.downloader.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.convert.MongoConverter;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;

/**
 * mongodb配置
 */
@Configuration
@ConditionalOnProperty(value = "custom.downloader.storeType", havingValue = "MONGODB")
public class MongodbConfig {

    @Bean
    public GridFsTemplate gridFsTemplateAmap(MongoDatabaseFactory mongoDatabaseFactory, MongoConverter converter) {
        return new GridFsTemplate(mongoDatabaseFactory, converter, "amap");
    }

    @Bean
    public GridFsTemplate gridFsTemplateBmap(MongoDatabaseFactory mongoDatabaseFactory, MongoConverter converter) {
        return new GridFsTemplate(mongoDatabaseFactory, converter, "bmap");
    }

    @Bean
    public GridFsTemplate gridFsTemplateGmap(MongoDatabaseFactory mongoDatabaseFactory, MongoConverter converter) {
        return new GridFsTemplate(mongoDatabaseFactory, converter, "gmap");
    }

}
