package io.github.lizavetta.repository;

import io.github.lizavetta.model.Transaction;
import io.github.lizavetta.model.TransactionType;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcTransactionRepository implements TransactionRepository {
    private final String url;

    public JdbcTransactionRepository(String url) {
        this.url = url;
        createTableIfNotExists();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void createTableIfNotExists() {
        String sql = """
                CREATE TABLE IF NOT EXISTS transactions (
                    id          INTEGER PRIMARY KEY AUTOINCREMENT,
                    amount      TEXT    NOT NULL,
                    date        TEXT    NOT NULL,
                    category    TEXT    NOT NULL,
                    type        TEXT    NOT NULL,
                    description TEXT    NOT NULL
                )
                """;
        try (Connection connection = connect();
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create table", e);
        }
    }

    @Override
    public Transaction save(Transaction transaction) {
        return transaction.getId() == null ? insert(transaction) : update(transaction);
    }

    private Transaction insert(Transaction transaction) {
        String sql = "INSERT INTO transactions (amount, date, category, type, description) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = connect();
             PreparedStatement statement =
                     connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, transaction.getAmount().toPlainString());
            statement.setString(2, transaction.getDate().toString());
            statement.setString(3, transaction.getCategory());
            statement.setString(4, transaction.getType().name());
            statement.setString(5, transaction.getDescription());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    transaction.setId(keys.getLong(1));
                }
            }
            return transaction;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to save transaction", e);
        }
    }

    private Transaction update(Transaction transaction) {
        String sql = "UPDATE transactions SET amount = ?, date = ?, category = ?, type = ?, "
                + "description = ? WHERE id = ?";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, transaction.getAmount().toPlainString());
            statement.setString(2, transaction.getDate().toString());
            statement.setString(3, transaction.getCategory());
            statement.setString(4, transaction.getType().name());
            statement.setString(5, transaction.getDescription());
            statement.setLong(6, transaction.getId());
            statement.executeUpdate();
            return transaction;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update transaction #" + transaction.getId(), e);
        }
    }

    @Override
    public List<Transaction> findAll() {
        String sql = "SELECT * FROM transactions ORDER BY id";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Transaction> result = new ArrayList<>();
            while (rs.next()) {
                result.add(mapRow(rs));
            }
            return result;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load transactions", e);
        }
    }

    @Override
    public Optional<Transaction> findById(long id) {
        String sql = "SELECT * FROM transactions WHERE id = ?";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find transaction #" + id, e);
        }
    }

    @Override
    public boolean deleteById(long id) {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete transaction #" + id, e);
        }
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        Transaction transaction = new Transaction(
                new BigDecimal(rs.getString("amount")),
                LocalDate.parse(rs.getString("date")),
                rs.getString("category"),
                TransactionType.valueOf(rs.getString("type")),
                rs.getString("description"));
        transaction.setId(rs.getLong("id"));
        return transaction;
    }
}
