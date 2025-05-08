package com.tile.downloader.service.impl;

import com.tile.downloader.entity.TileRange;
import com.tile.downloader.enums.TileRangeBelongType;
import com.tile.downloader.repository.TileRangeRepository;
import com.tile.downloader.service.ITileRangeService;
import jakarta.persistence.criteria.Predicate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;

@Slf4j
@Service
public class TileRangeService extends BaseJpaService<TileRangeRepository, TileRange, Long> implements ITileRangeService {

    @Override
    public List<TileRange> findTaskRanges(long taskId) {
        return this.findAll(
                Example.of(TileRange.builder()
                        .belongType(TileRangeBelongType.TASK.getType())
                        .belongId(taskId).build()),
                Sort.by("zoom").ascending()
        );
    }

    @Override
    public List<TileRange> findProcessRanges(long taskId) {
        Specification<TileRange> specification = (root, query, criteriaBuilder) -> {
            Predicate belongIdIn = criteriaBuilder.equal(root.get("taskId"), taskId);
            Predicate belongTypeEq = criteriaBuilder.equal(root.get("belongType"), TileRangeBelongType.PROCESS.getType());
            return criteriaBuilder.and(belongIdIn, belongTypeEq);
        };
        return this.findAll(specification,
                Sort.by("belongId", "zoom").ascending()
        );
    }

    @Override
    public LinkedHashMap<Integer, TileRange> listToMap(List<TileRange> rangeList) {
        LinkedHashMap<Integer, TileRange> rangeMap = new LinkedHashMap<>();
        for (TileRange range : rangeList) {
            rangeMap.put(range.getZoom(), range);
        }
        return rangeMap;
    }
}
