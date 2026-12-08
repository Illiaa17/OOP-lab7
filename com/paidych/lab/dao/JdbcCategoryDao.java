package com.paidych.lab.dao;

import com.paidych.lab.db.ConnectionProvider;
import com.paidych.lab.exception.DataAccessException;
import com.paidych.lab.model.Category;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcCategoryDao implements CategoryDao {

  private static final String SELECT = "SELECT id, name, description FROM categories";
  private static final String SELECT_ALL = SELECT + " ORDER BY id";
  private static final String SELECT_BY_ID = SELECT + " WHERE id = ?";
  private static final String SELECT_BY_NAME = SELECT + " WHERE name = ?";
  private static final String INSERT = "INSERT INTO categories (name, description) VALUES (?, ?)";
  private static final String UPDATE =
      "UPDATE categories SET name = ?, description = ? WHERE id = ?";
  private static final String DELETE = "DELETE FROM categories WHERE id = ?";

  private final ConnectionProvider connectionProvider;

  public JdbcCategoryDao(ConnectionProvider connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  @Override
  public Category insert(Category category) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, category.name());
      statement.setString(2, category.description());
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        if (keys.next()) {
          return category.withId(keys.getLong(1));
        }
      }
    } catch (SQLException e) {
      throw new DataAccessException("Failed to insert category: " + category.name(), e);
    }
    throw new DataAccessException("Database did not return id for: " + category.name());
  }

  @Override
  public Optional<Category> findById(long id) {
    List<Category> found = select(SELECT_BY_ID, id);
    return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
  }

  @Override
  public Optional<Category> findByName(String name) {
    List<Category> found = select(SELECT_BY_NAME, name);
    return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
  }

  @Override
  public List<Category> findAll() {
    return select(SELECT_ALL);
  }

  @Override
  public boolean update(Category category) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement = connection.prepareStatement(UPDATE)) {
      statement.setString(1, category.name());
      statement.setString(2, category.description());
      statement.setLong(3, category.id());
      return statement.executeUpdate() > 0;
    } catch (SQLException e) {
      throw new DataAccessException("Failed to update category id=" + category.id(), e);
    }
  }

  @Override
  public boolean delete(long id) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement = connection.prepareStatement(DELETE)) {
      statement.setLong(1, id);
      return statement.executeUpdate() > 0;
    } catch (SQLException e) {
      throw new DataAccessException("Failed to delete category id=" + id, e);
    }
  }

  private List<Category> select(String sql, Object... parameters) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      for (int i = 0; i < parameters.length; i++) {
        statement.setObject(i + 1, parameters[i]);
      }
      try (ResultSet resultSet = statement.executeQuery()) {
        List<Category> categories = new ArrayList<>();
        while (resultSet.next()) {
          categories.add(mapRow(resultSet));
        }
        return categories;
      }
    } catch (SQLException e) {
      throw new DataAccessException("Failed to select categories", e);
    }
  }

  private static Category mapRow(ResultSet resultSet) throws SQLException {
    return new Category(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getString("description"));
  }
}
