package dao;

import model.Transaction;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for recording and querying account transactions.
 */
public class TransactionDAO {

    public Transaction recordTransaction(Connection conn, Transaction txn) throws SQLException {
        String sql = "INSERT INTO transactions (account_id, txn_type, amount, balance_after, reference_note) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, txn.getAccountId());
            ps.setString(2, txn.getTxnType());
            ps.setDouble(3, txn.getAmount());
            ps.setDouble(4, txn.getBalanceAfter());
            ps.setString(5, txn.getReferenceNote());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    txn.setTxnId(keys.getInt(1));
                }
            }
            return txn;
        }
    }

    public List<Transaction> findByAccountId(int accountId) throws SQLException {
        String sql = "SELECT txn_id, account_id, txn_type, amount, balance_after, reference_note, txn_date "
                   + "FROM transactions WHERE account_id = ? ORDER BY txn_date DESC, txn_id DESC";
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Transaction> findAll() throws SQLException {
        String sql = "SELECT txn_id, account_id, txn_type, amount, balance_after, reference_note, txn_date "
                   + "FROM transactions ORDER BY txn_date DESC, txn_id DESC";
        List<Transaction> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        return new Transaction(
            rs.getInt("txn_id"),
            rs.getInt("account_id"),
            rs.getString("txn_type"),
            rs.getDouble("amount"),
            rs.getDouble("balance_after"),
            rs.getString("reference_note"),
            rs.getTimestamp("txn_date")
        );
    }
}
