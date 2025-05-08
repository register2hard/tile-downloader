package com.tile.downloader.config;

import com.tile.downloader.exception.BusinessException;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 地图瓦片配置
 *
 * @author huchao
 */
@Getter
@Setter
@Component
public class MapTileConfig {

    @Value("${custom.amap.tileUrl}")
    private String amapTileUrl;

    @Value("${custom.bmap.tileUrl}")
    private String bmapTileUrl;

    @Value("${custom.gmap.tileUrl}")
    private String gmapTileUrl;

    /**
     * 获取瓦片地址
     *
     * @param mapType 地图类型,参见MapType
     * @param x 瓦片索引x
     * @param y 瓦片索引y
     * @param zoom 瓦片索引z
     * @return 瓦片地址
     */
    public String getTileUrlByMapType(String mapType, int x, int y, int zoom) {
        String tileUrl = null;
        if ("amap".equals(mapType)) {
            tileUrl = amapTileUrl;
        } else if ("bmap".equals(mapType)) {
            tileUrl = bmapTileUrl;
        } else if ("gmap".equals(mapType)) {
            tileUrl = gmapTileUrl;
        }

        if (tileUrl == null) {
            throw new BusinessException("下载地图类别" + mapType + "不支持");
        }

        return String.format(tileUrl, x, y, zoom);
    }
}
