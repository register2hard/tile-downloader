package com.tile.downloader.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "download_process")
public class DownloadProcess implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long taskId;

    /**
     * 当前 缩放级别、x、y
     */
    @Column
    private Integer currentZoom;

    @Column
    private Integer currentX;

    @Column
    private Integer currentY;

    @Column
    private Long total;

    @Column
    private Long success;

    @Column
    private Long fail;

    /**
     * 各缩放级别的任务起止点
     */
    @Transient
    private List<TileRange> ranges;

    @Transient
    public void addRange(TileRange range) {
        if (ranges == null) {
            ranges = new ArrayList<>();
        }
        ranges.add(range);
    }
}
