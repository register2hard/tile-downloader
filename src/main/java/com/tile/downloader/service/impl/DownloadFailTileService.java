package com.tile.downloader.service.impl;

import com.tile.downloader.entity.DownloadFailTile;
import com.tile.downloader.repository.DownloadFailTileRepository;
import com.tile.downloader.service.IDownloadFailTileService;
import jakarta.persistence.criteria.Predicate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class DownloadFailTileService extends BaseJpaService<DownloadFailTileRepository, DownloadFailTile, Long> implements IDownloadFailTileService {

    @Override
    public List<DownloadFailTile> getTopByTaskId(long taskId, Long offset, int limit) {
        Pageable pageable = PageRequest.of(0, limit, Sort.by("id").ascending());
        Specification<DownloadFailTile> specification = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("taskId"), taskId));
            if (offset != null) {
                predicates.add(criteriaBuilder.gt(root.get("id"), offset));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        return this.findAll(specification, pageable).getContent();
    }
}
