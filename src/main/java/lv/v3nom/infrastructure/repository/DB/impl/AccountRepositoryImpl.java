package lv.v3nom.infrastructure.repository.DB.impl;

import lv.v3nom.domain.exception.AccountNotFoundException;
import lv.v3nom.domain.model.Account;
import lv.v3nom.domain.value.*;
import lv.v3nom.infrastructure.db.DatabaseConnection;
import lv.v3nom.infrastructure.repository.DB.AccountRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AccountRepositoryImpl implements AccountRepository {
    private final DataSource dataSource;

    public AccountRepositoryImpl() {
        this.dataSource = DatabaseConnection.getDataSource();
    }

    public void save(Account account) {
        String sql = "INSERT INTO accounts (id, owner_id, currency, balance, status, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (id) DO UPDATE SET balance = ?, status = ?, updated_at = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, account.getAccountId().getValue());
            ps.setString(2, account.getOwnerId().getValue());
            ps.setString(3, account.getCurrency().value());
            ps.setBigDecimal(4, account.getBalance().getValue());
            ps.setString(5, account.getAccountStatus().getValue());
            ps.setTimestamp(6, Timestamp.valueOf(account.getCreatedAt()));
            ps.setTimestamp(7, account.getUpdatedAt() != null ? Timestamp.valueOf(account.getUpdatedAt()) : null);

            // on conflict:
            ps.setBigDecimal(8, account.getBalance().getValue());
            ps.setString(9, account.getAccountStatus().getValue());
            ps.setTimestamp(10, account.getUpdatedAt() != null ? Timestamp.valueOf(account.getUpdatedAt()) : null);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save account", e);
        }
    }
    public Account findById(AccountId accountId) {
        String sql = "SELECT * FROM accounts WHERE id = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accountId.getValue());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRowToAccount(rs);
            }
            throw new AccountNotFoundException(accountId);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find account by id", e);
        }
    }
    public List<Account> findByCustomerId(CustomerId customerId) {
        String sql = "SELECT * FROM accounts WHERE owner_id = ?";
        List<Account> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customerId.getValue());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRowToAccount(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find accounts by customer id", e);
        }
        return result;
    }
    public List<Account> findAll() {
        String sql = "SELECT * FROM accounts";
        List<Account> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRowToAccount(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch all accounts", e);
        }
        return result;
    }
    private Account mapRowToAccount(ResultSet rs) throws SQLException {
        AccountId id = AccountId.of(rs.getString("id"));
        CustomerId owner = CustomerId.of(rs.getString("owner_id"));
        Currency currency = Currency.of(rs.getString("currency"));
        Money balance = Money.of(rs.getBigDecimal("balance"), currency);
        AccountStatus status = AccountStatus.of(rs.getString("status"));
        LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();
        LocalDateTime updatedAt = rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null;

        return Account.reconstitute(id, owner, currency, balance, status, createdAt, updatedAt);
    }

}
