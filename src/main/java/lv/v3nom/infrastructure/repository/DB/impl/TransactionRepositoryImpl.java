package lv.v3nom.infrastructure.repository.DB.impl;

import lv.v3nom.domain.exception.TransactionNotFoundException;
import lv.v3nom.domain.model.Transaction;
import lv.v3nom.domain.value.*;
import lv.v3nom.infrastructure.db.DatabaseConnection;
import lv.v3nom.infrastructure.repository.DB.TransactionRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TransactionRepositoryImpl implements TransactionRepository {
    private final DataSource dataSource;

    public TransactionRepositoryImpl() {
        this.dataSource = DatabaseConnection.getDataSource();
    }

    public void save(Transaction transaction) {
        String sql = "INSERT INTO transactions (id, currency, amount, source_account, target_account, type, status, created_at, completed_at, return_reason, reject_reason) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (id) DO UPDATE SET status = EXCLUDED.status, " +
                "completed_at = EXCLUDED.completed_at, " +
                "return_reason = EXCLUDED.return_reason, " +
                "reject_reason = EXCLUDED.reject_reason";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, transaction.getTransactionId().getValue());
            ps.setString(2, transaction.getCurrency().value());
            ps.setBigDecimal(3, transaction.getAmount().getValue());
            ps.setString(4, transaction.getSourceAccount().getValue());
            ps.setString(5, transaction.getTargetAccount().getValue());
            ps.setString(6, transaction.getTransactionType().getTransactionName());
            ps.setString(7, transaction.getTransactionStatus().getValue());
            ps.setTimestamp(8, Timestamp.valueOf(transaction.getCreatedAt()));
            ps.setTimestamp(9, transaction.getCompletedAt() != null
                    ? Timestamp.valueOf(transaction.getCompletedAt()) : null);
            ps.setString(10, transaction.getReturnReason());
            ps.setString(11, transaction.getRejectReason());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save transaction", e);
        }
    }
    public Transaction findById(TransactionId transactionId) {
        String sql = "SELECT * FROM transactions WHERE id = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, transactionId.getValue());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRowToTransaction(rs);
            }
            throw new TransactionNotFoundException(transactionId);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find transaction by transaction_id", e);
        }
    }
    public List<Transaction> findByAccountId(AccountId accountId) {
        String sql = "SELECT * FROM transactions WHERE source_account = ? OR target_account = ?";
        List<Transaction> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accountId.getValue());
            ps.setString(2, accountId.getValue());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRowToTransaction(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find transaction by account_id", e);
        }
        return result;
    }
    public List<Transaction> findByStatus(TransactionStatus transactionStatus) {
        String sql = "SELECT * FROM transactions WHERE status = ?";
        List<Transaction> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, transactionStatus.getValue());
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRowToTransaction(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find transaction by status", e);
        }
        return result;
    }
    public List<Transaction> findByDateRange(LocalDateTime from, LocalDateTime to) {
        String sql = "SELECT * FROM transactions WHERE created_at >= ? AND created_at <= ?";
        List<Transaction> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(from));
            ps.setTimestamp(2, Timestamp.valueOf(to));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRowToTransaction(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find transaction for given time period", e);
        }
        return result;
    }
    public List<Transaction> findByDateRangeForAccountId(AccountId accountId,
                                                         LocalDateTime from,
                                                         LocalDateTime to) {

        String sql = "SELECT * FROM transactions WHERE (source_account = ? OR target_account = ?) AND created_at >= ? AND created_at <= ?";
        List<Transaction> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accountId.getValue());
            ps.setString(2, accountId.getValue());
            ps.setTimestamp(3, Timestamp.valueOf(from));
            ps.setTimestamp(4, Timestamp.valueOf(to));
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRowToTransaction(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find transaction for account_id for given time period", e);
        }
        return result;

    }
    public List<Transaction> findAll() {
        String sql = "SELECT * FROM transactions";
        List<Transaction> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRowToTransaction(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to fetch all transactions", e);
        }
        return result;
    }
    private Transaction mapRowToTransaction(ResultSet rs) throws SQLException {
        TransactionId id = TransactionId.of(rs.getString("id"));
        Currency currency = Currency.of(rs.getString("currency"));
        Money amount = Money.of(rs.getBigDecimal("amount"), currency);
        AccountId sourceAccount = AccountId.of(rs.getString("source_account"));
        AccountId targetAccount = AccountId.of(rs.getString("target_account"));
        TransactionType type = TransactionType.of(rs.getString("type"));
        TransactionStatus status = TransactionStatus.of(rs.getString("status"));
        LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();
        LocalDateTime completedAt = rs.getTimestamp("completed_at") != null
                ? rs.getTimestamp("completed_at").toLocalDateTime() : null;
        String returnReason = rs.getString("return_reason");
        String rejectReason = rs.getString("reject_reason");

        return Transaction.reconstitute(id, currency, amount, sourceAccount, targetAccount,
                type, status, createdAt, completedAt, returnReason, rejectReason);
    }
}
