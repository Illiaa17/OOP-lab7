package com.paidych.lab.dao;

import java.util.List;
import java.util.Optional;

public interface CrudDao<T> {

  T insert(T entity);

  Optional<T> findById(long id);

  List<T> findAll();

  boolean update(T entity);

  boolean delete(long id);
}
