package com.tile.downloader.enums;

import lombok.Getter;

/**
 * 瓦片区段所属类型
 *
 * @author huchao
 */
@Getter
public enum TileRangeBelongType {
    TASK(0),
    PROCESS(1);

    private final int type;

    TileRangeBelongType(int type) {
        this.type = type;
    }
}
