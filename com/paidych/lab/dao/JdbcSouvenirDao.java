package com.paidych.lab.dao;

import com.paidych.lab.db.ConnectionProvider;
import com.paidych.lab.exception.DataAccessException;
import com.paidych.lab.model.Souvenir;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class JdbcSouvenirDao implements SouvenirDao {

  private static final String SELECT =
      "SELECT s.id, s.name, s.price, s.quantity, s.added_on, s.category_id FROM souvenirs s";
  private static final String SELECT_ALL = SELECT + " ORDER BY s.id";
  private static final String SELECT_BY_ID = SELECT + " WHERE s.id = ?";
  private static final String SELECT_BY_CATEGORY_ID =
      SELECT + " WHERE s.category_id = ? ORDER BY s.id";
  private static final String SELECT_BY_CATEGORY_NAME =
      SELECT + " JOIN categories c ON c.id = s.category_id WHERE c.name = ? ORDER BY s.id";
  private static final String INSERT =
      "INSERT INTO souvenirs (name, price, quantity, added_on, category_id) "
          + "VALUES (?, ?, ?, ?, ?)";
  private static final String UPDATE =
      "UPDATE souvenirs SET name = ?, price = ?, quantity = ?, added_on = ?, category_id = ? "
          + "WHERE id = ?";
  private static final String DELETE = "DELETE FROM souvenirs WHERE id = ?";

  private final ConnectionProvider connectionProvider;

  public JdbcSouvenirDao(ConnectionProvider connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  @Override
  public Souvenir insert(Souvenir souvenir) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement =
            connection.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, souvenir.name());
      statement.setBigDecimal(2, souvenir.price());
      statement.setInt(3, souvenir.quantity());
      statement.setObject(4, souvenir.addedOn());
      statement.setLong(5, souvenir.categoryId());
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        if (keys.next()) {
          return souvenir.withId(keys.getLong(1));
        }
      }
    } catch (SQLException e) {
      throw new DataAccessException("Failed to insert souvenir: " + souvenir.name(), e);
    }
    throw new DataAccessException("Database did not return id for: " + souvenir.name());
  }

  @Override
  public Optional<Souvenir> findById(long id) {
    List<Souvenir> found = select(SELECT_BY_ID, id);
    return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
  }

  @Override
  public List<Souvenir> findAll() {
    return select(SELECT_ALL);
  }

  @Override
  public List<Souvenir> findByCategoryId(long categoryId) {
    return select(SELECT_BY_CATEGORY_ID, categoryId);
  }

  @Override
  public List<Souvenir> findByCategoryName(String categoryName) {
    return select(SELECT_BY_CATEGORY_NAME, categoryName);
  }

  @Override
  public boolean update(Souvenir souvenir) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement = connection.prepareStatement(UPDATE)) {
      statement.setString(1, souvenir.name());
      statement.setBigDecimal(2, souvenir.price());
      statement.setInt(3, souvenir.quantity());
      statement.setObject(4, souvenir.addedOn());
      statement.setLong(5, souvenir.categoryId());
      statement.setLong(6, souvenir.id());
      return statement.executeUpdate() > 0;
    } catch (SQLException e) {
      throw new DataAccessException("Failed to update souvenir id=" + souvenir.id(), e);
    }
  }

  @Override
  public boolean delete(long id) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement = connection.prepareStatement(DELETE)) {
      statement.setLong(1, id);
      return statement.executeUpdate() > 0;
    } catch (SQLException e) {
      throw new DataAccessException("Failed to delete souvenir id=" + id, e);
    }
  }

  private List<Souvenir> select(String sql, Object... parameters) {
    try (Connection connection = connectionProvider.getConnection();
        PreparedStatement statement = connection.prepareStatement(sql)) {
      for (int i = 0; i < parameters.length; i++) {
        statement.setObject(i + 1, parameters[i]);
      }
      try (ResultSet resultSet = statement.executeQuery()) {
        List<Souvenir> souvenirs = new ArrayList<>();
        while (resultSet.next()) {
          souvenirs.add(mapRow(resultSet));
        }
        return souvenirs;
      }
    } catch (SQLException e) {
      throw new DataAccessException("Failed to select souvenirs", e);
    }
  }

  private static Souvenir mapRow(ResultSet resultSet) throws SQLException {
    return new Souvenir(
        resultSet.getLong("id"),
        resultSet.getString("name"),
        resultSet.getBigDecimal("price"),
        resultSet.getInt("quantity"),
        resultSet.getObject("added_on", LocalDate.class),
        resultSet.getLong("category_id"));
  }
}
