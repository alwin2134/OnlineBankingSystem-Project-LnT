package dao;

import model.Account;
import model.CurrentAccount;
import model.SavingsAccount;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Data Access Object for bank accounts using PreparedStatement and try-with-resources.
 */
public class AccountDAO {

    public Account createAccount(Account account) throws SQLException {
        String sql = "INSERT INTO accounts (account_number, user_id, account_type, balance, status) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, account.getAccountNumber());
            ps.setInt(2, account.getUserId());
            ps.setString(3, account.getAccountType());
            ps.setDouble(4, account.getBalance());
            ps.setString(5, account.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    account.setAccountId(keys.getInt(1));
                }
            }
            return account;
        }
    }

    public Account findByAccountNumber(String accountNumber) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            return findByAccountNumber(conn, accountNumber);
        }
    }

    public Account findByAccountNumber(Connection conn, String accountNumber) throws SQLException {
        String sql = "SELECT account_id, account_number, user_id, account_type, balance, status FROM accounts WHERE account_number = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<Account> findByUserId(int userId) throws SQLException {
        String sql = "SELECT account_id, account_number, user_id, account_type, balance, status FROM accounts WHERE user_id = ? ORDER BY account_id";
        List<Account> accounts = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    accounts.add(mapRow(rs));
                }
            }
        }
        return accounts;
    }

    public Map<String, Account> findAllAsMap() throws SQLException {
        String sql = "SELECT account_id, account_number, user_id, account_type, balance, status FROM accounts ORDER BY account_id";
        Map<String, Account> map = new LinkedHashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Account acc = mapRow(rs);
                map.put(acc.getAccountNumber(), acc);
            }
        }
        return map;
    }

    public boolean updateBalance(Connection conn, int accountId, double newBalance) throws SQLException {
        String sql = "UPDATE accounts SET balance = ? WHERE account_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, newBalance);
            ps.setInt(2, accountId);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(int accountId, String status) throws SQLException {
        String sql = "UPDATE accounts SET status = ? WHERE account_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, accountId);
            return ps.executeUpdate() > 0;
        }
    }

    private Account mapRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("account_id");
        String num = rs.getString("account_number");
        int userId = rs.getInt("user_id");
        String type = rs.getString("account_type");
        double balance = rs.getDouble("balance");
        String status = rs.getString("status");
        if ("CURRENT".equalsIgnoreCase(type)) {
            return new CurrentAccount(id, num, userId, balance, status, 10000.0);
        }
        return new SavingsAccount(id, num, userId, balance, status, 500.0);
    }
}
