package com.tile.downloader.service.impl;

import com.tile.downloader.enums.MapType;
import com.tile.downloader.exception.BusinessException;
import com.tile.downloader.service.IStoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsCriteria;
import org.springframework.data.mongodb.gridfs.GridFsOperations;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;

/**
 * 下载保存到mongodb中
 * 
 * @author huchao
 */
@Service("mongodbStoreService")
@ConditionalOnProperty(value = "custom.downloader.storeType", havingValue = "MONGODB")
public class MongodbStoreService implements IStoreService {
    @Autowired(required = false)
    @Qualifier("gridFsTemplateAmap")
    private GridFsOperations gridFsTemplateAmap;
    @Autowired(required = false)
    @Qualifier("gridFsTemplateBmap")
    private GridFsOperations gridFsTemplateBmap;
    @Autowired(required = false)
    @Qualifier("gridFsTemplateGmap")
    private GridFsOperations gridFsTemplateGmap;

    @Override
    public void store(String root, int x, int y, int z, byte[] content) throws Exception {
        GridFsOperations gridFsTemplate = getGridFsOperations(root);
        String fileName = z + "_" + x + "_" + y + ".png";
        Query query = new Query();
        query.addCriteria(GridFsCriteria.whereFilename().is(fileName));
        gridFsTemplate.delete(query);
        gridFsTemplate.store(new ByteArrayInputStream(content), fileName);
    }

    public GridFsOperations getGridFsOperations(String type) {
        if ("amap".equals(type)) {
            return gridFsTemplateAmap;
        } else if ("bmap".equals(type)) {
            return gridFsTemplateBmap;
        } else if ("gmap".equals(type)) {
            return gridFsTemplateGmap;
        }
        throw new BusinessException("下载地图类别" + type + "不支持");
    }

    public GridFsOperations getGridFsOperations(MapType mapType) {
        if (MapType.Gaode.equals(mapType)) {
            return gridFsTemplateAmap;
        } else if (MapType.Baidu.equals(mapType)) {
            return gridFsTemplateBmap;
        } else if (MapType.Google.equals(mapType)) {
            return gridFsTemplateGmap;
        }
        throw new BusinessException("下载地图类别" + mapType.getCode() + "不支持");
    }
}
