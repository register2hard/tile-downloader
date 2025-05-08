package com.tile.downloader.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 瓦片区段
 *
 * @author huchao
 */
@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "tile_range")
public class TileRange implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long taskId;

    /**
     * 所属ID
     */
    @Column(updatable = false)
    private Long belongId;

    /**
     * 所属类型, 参加TileRangeBelongType
     */
    @Column(updatable = false)
    private Integer belongType;

    /**
     * 缩放级别
     */
    @Column(updatable = false)
    private Integer zoom;

    /**
     * 起点 x、y (包含)
     */
    @Column(updatable = false)
    private Integer startX;

    @Column(updatable = false)
    private Integer startY;

    /**
     * 终点 x、y (包含)
     */
    @Column
    private Integer endX;

    @Column
    private Integer endY;

    @Column
    private Long total;
}
