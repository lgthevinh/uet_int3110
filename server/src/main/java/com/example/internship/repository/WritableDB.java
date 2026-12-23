package com.example.internship.repository;

import org.springframework.data.repository.NoRepositoryBean;

/// Write operations shared by the repositories that own an entity.
@NoRepositoryBean
public interface WritableDB<T, ID> extends DB<T, ID> {

    <S extends T> S save(S entity);

    void delete(T entity);
}
