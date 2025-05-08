package com.tile.downloader.bean;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 经纬度
 * 
 * @author huchao
 *
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LngLat implements Serializable {
    @Serial
	private static final long serialVersionUID = 1L;

    private double lng;
	private double lat;
}
