package com.tile.downloader.utils;

import com.tile.downloader.entity.TileRange;
import lombok.extern.slf4j.Slf4j;

/**
 * 地图瓦片工具
 * 
 * @author huchao
 */
@Slf4j
public class MapTileUtil {
    private MapTileUtil() {
    }

    /**
     * 获取该区间剩余瓦片数
     */
    public static long calTileCount(TileRange taskRange, int fromX, int fromY) {
        if (fromX == taskRange.getStartX() && fromY == taskRange.getStartY()) {
            return taskRange.getTotal();
        } else {
            return (taskRange.getEndY() - fromY + 1) + (long) (taskRange.getEndX() - fromX) * (taskRange.getEndY() - taskRange.getStartY() + 1);
        }
    }

    /**
     * 获取该区间剩余瓦片数
     */
    public static long calTileCount(TileRange taskRange, int fromX, int fromY, int toX, int toY) {
        if (toX == fromX) {
            return toY - fromY + 1;
        } else {
            return (taskRange.getEndY() - fromY + 1) +
                    ((long) (toX - fromX - 1) * (taskRange.getEndY() - taskRange.getStartY() + 1)) +
                    (toY - taskRange.getStartY() + 1);
        }
    }

    /**
     * 计算偏移区间
     *
     * @param taskRange  当前缩放级别区间（task）
     * @param fromX  起点x
     * @param fromY  起点y
     * @param offset 偏移量
     * @return 偏移后区间
     */
    public static TileRange offsetRange(TileRange taskRange, int fromX, int fromY, long offset) {
        TileRange cRange = new TileRange();
        cRange.setStartX(fromX);
        cRange.setStartY(fromY);
        if (fromY + offset <= taskRange.getEndY() + 1) {
            cRange.setEndX(fromX);
            cRange.setEndY(fromY + (int) offset - 1);
        } else {
            int xCount = (int) ((offset - (taskRange.getEndY() - fromY + 1)) / (taskRange.getEndY() - taskRange.getStartY() + 1));
            int remain = (int) (offset  - (taskRange.getEndY() - fromY + 1) - xCount * (taskRange.getEndY() - taskRange.getStartY() + 1));
            int endX = fromX + xCount;
            int endY;
            if (remain == 0) {
                endY = taskRange.getEndY();
            } else {
                endX++;
                endY = taskRange.getStartY() + remain - 1;
            }
            cRange.setEndX(endX);
            cRange.setEndY(endY);
        }
        cRange.setZoom(taskRange.getZoom());
        return cRange;
    }
}
