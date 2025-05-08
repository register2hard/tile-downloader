package com.tile.downloader.service;

import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

public interface IBaseJpaService<T, ID> {
    void save(T t);

    void saveBatch(Iterable<T> ts);

    Optional<T> findById(ID id);

    List<T> findAll();

    List<T> findAll(Sort sort);

    Page<T> findAll(Pageable pageable);

    List<T> findAll(Example<T> example);

    List<T> findAll(Example<T> example, Sort sort);

    Page<T> findAll(Example<T> example, Pageable pageable);

    List<T> findAll(Specification<T> spec);

    List<T> findAll(Specification<T> spec, Sort sort);

    Page<T> findAll(Specification<T> spec, Pageable pageable);

    long count();

    long count(Example<T> example);

    long count(Specification<T> spec);

    Optional<T> findOne(Specification<T> spec);

    Optional<T> findOne(Example<T> example);

    long delete(Specification<T> spec);

    void deleteById(ID id);

    void deleteByIds(Iterable<ID> ids);

    void deleteAll();
}
