package lv.v3nom.infrastructure.repository.DB.impl;

import lv.v3nom.domain.exception.CustomerNotFoundException;
import lv.v3nom.domain.model.Customer;
import lv.v3nom.domain.security.PasswordHasher;
import lv.v3nom.domain.value.*;
import lv.v3nom.infrastructure.db.DatabaseConnection;
import lv.v3nom.infrastructure.repository.DB.CustomerRepository;

import javax.sql.DataSource;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class CustomerRepositoryImpl implements CustomerRepository {
    private final DataSource dataSource;
    private final PasswordHasher hasher;

    public CustomerRepositoryImpl(PasswordHasher hasher) {
        this.dataSource = DatabaseConnection.getDataSource();
        this.hasher = hasher;
    }

    @Override
    public void save(Customer customer) {
        String sql = "INSERT INTO customers (id, role, status, name, email, phone, pwd_hash, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (id) DO UPDATE SET " +
                "  name = EXCLUDED.name, " +
                "  email = EXCLUDED.email, " +
                "  phone = EXCLUDED.phone, " +
                "  pwd_hash = EXCLUDED.pwd_hash, " +
                "  status = EXCLUDED.status, " +
                "  updated_at = EXCLUDED.updated_at";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customer.getId().getValue());
            ps.setString(2, customer.getRole().toString());
            ps.setString(3, customer.getCustomerStatus().getValue());
            ps.setString(4, customer.getName().toString());
            ps.setString(5, customer.getEmail().getValue());
            ps.setString(6, customer.getPhoneNumber().getValue());
            ps.setString(7, customer.getPassword().getValue());
            ps.setTimestamp(8, Timestamp.valueOf(customer.getCreatedAt()));
            ps.setTimestamp(9, customer.getUpdatedAt() != null ? Timestamp.valueOf(customer.getUpdatedAt()) : null);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to save customer", e);
        }
    }
    @Override
    public Customer findById(CustomerId customerId) {
        String sql = "SELECT * FROM customers WHERE id = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customerId.getValue());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRowToCustomer(rs);
            }
            throw new CustomerNotFoundException(customerId);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find customer", e);
        }
    }
    @Override
    public Customer findByEmail(EmailAddress emailAddress) {
        String sql = "SELECT * FROM customers WHERE email = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailAddress.getValue());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return mapRowToCustomer(rs);
            }
            throw new CustomerNotFoundException(emailAddress);
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find customer", e);
        }
    }
    @Override
    public boolean existsByEmail(EmailAddress emailAddress) {
        String sql = "SELECT 1 FROM customers WHERE email = ?";

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, emailAddress.getValue());
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return true;
            }
            return false;
        } catch (SQLException e) {
            throw new RuntimeException("Email fetch on customer failed", e);
        }
    }
    @Override
    public List<Customer> findAll() {
        String sql = "SELECT * FROM customers";
        List<Customer> result = new ArrayList<>();

        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                result.add(mapRowToCustomer(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Failed to find all customers", e);
        }
        return result;
    }
    private Customer mapRowToCustomer(ResultSet rs) throws SQLException {
        CustomerId id = CustomerId.of(rs.getString("id"));
        Role role = Role.valueOf(rs.getString("role"));
        CustomerStatus customerStatus = CustomerStatus.of(rs.getString("status"));
        String name = rs.getString("name");
        EmailAddress email = EmailAddress.of(rs.getString("email"));
        PhoneNumber phoneNumber = PhoneNumber.of(rs.getString("phone"));
        Password password = Password.of(rs.getString("pwd_hash"));
        LocalDateTime createdAt = rs.getTimestamp("created_at").toLocalDateTime();
        LocalDateTime updatedAt = rs.getTimestamp("updated_at") != null ? rs.getTimestamp("updated_at").toLocalDateTime() : null;

        return Customer.reconstitute(id, role, customerStatus, name, email, phoneNumber, password, hasher, createdAt, updatedAt);
    }
}
