package com.tile.downloader.service.impl;

import com.tile.downloader.service.IStoreService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;

/**
 * 下载保存到本地
 * 
 * @author huchao
 */
@Service("fileStoreService")
@ConditionalOnProperty(value = "custom.downloader.storeType", havingValue = "FILE")
public class FileStoreService implements IStoreService {

    @Override
    public void store(String root, int x, int y, int z, byte[] content) throws Exception {
        StringBuilder pathBuilder = new StringBuilder(root);
        pathBuilder.append(File.separator).append(z).append(File.separator).append(x);
        File folder = new File(pathBuilder.toString());
        if (!folder.exists()) {
            folder.mkdirs();
        }
        String savePath = pathBuilder.append(File.separator).append(y).append(".png").toString();
        try (BufferedOutputStream out = new BufferedOutputStream(new FileOutputStream(savePath))) {
            out.write(content);
        }
    }
}
