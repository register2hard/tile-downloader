package com.tile.downloader.bean;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 瓦片坐标信息
 * 
 * @author huchao
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Tile implements Serializable {
    @Serial
	private static final long serialVersionUID = 1L;

    private int x;
	private int y;
	private int zoom;
}
