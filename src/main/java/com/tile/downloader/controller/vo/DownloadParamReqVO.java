package com.tile.downloader.controller.vo;

import com.tile.downloader.bean.LngLat;
import com.tile.downloader.entity.TileRange;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 下载瓦片的请求参数
 * 
 * @author huchao
 *
 */
@Getter
@Setter
public class DownloadParamReqVO implements Serializable {
    @Serial
	private static final long serialVersionUID = 1L;

	/**
	 * 参见MapType
	 */
	private String type;

	/**
	 * 瓦片保存路径
	 */
	private String path;

	/**
	 * 下载级别
	 */
    private Integer[] zooms;

	/**
	 * 西北角坐标
	 */
	private LngLat northwest;

	/**
	 * 东南角坐标
	 */
	private LngLat southeast;

	/**
	 * 各缩放级别瓦片索引区间
	 */
	private List<TileRange> ranges;
}
