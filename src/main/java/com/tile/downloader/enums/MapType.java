package com.tile.downloader.enums;

import lombok.Getter;

@Getter
public enum MapType {
    Gaode("amap", "高德地图"),
    Baidu("bmap", "百度地图"),
    Google("gmap", "谷歌地图");

    private final String code;
    private final String name;

    MapType(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public static MapType getByCode(String code) {
        for (MapType mapType : MapType.values()) {
            if (mapType.getCode().equals(code)) {
                return mapType;
            }
        }
        return null;
    }
}
