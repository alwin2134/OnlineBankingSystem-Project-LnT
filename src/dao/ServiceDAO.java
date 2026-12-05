package dao;

import model.ServiceRequest;
import util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for customer loan and investment service applications.
 */
public class ServiceDAO {

    public ServiceRequest createRequest(ServiceRequest req) throws SQLException {
        String sql = "INSERT INTO services (user_id, service_type, amount, status) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, req.getUserId());
            ps.setString(2, req.getServiceType());
            ps.setDouble(3, req.getAmount());
            ps.setString(4, req.getStatus());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    req.setServiceId(keys.getInt(1));
                }
            }
            return req;
        }
    }

    public List<ServiceRequest> findByUserId(int userId) throws SQLException {
        String sql = "SELECT service_id, user_id, service_type, amount, status, created_at FROM services WHERE user_id = ? ORDER BY created_at DESC";
        List<ServiceRequest> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<ServiceRequest> findAll() throws SQLException {
        String sql = "SELECT service_id, user_id, service_type, amount, status, created_at FROM services ORDER BY created_at DESC";
        List<ServiceRequest> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public boolean updateStatus(int serviceId, String status) throws SQLException {
        String sql = "UPDATE services SET status = ? WHERE service_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, serviceId);
            return ps.executeUpdate() > 0;
        }
    }

    private ServiceRequest mapRow(ResultSet rs) throws SQLException {
        return new ServiceRequest(
            rs.getInt("service_id"),
            rs.getInt("user_id"),
            rs.getString("service_type"),
            rs.getDouble("amount"),
            rs.getString("status"),
            rs.getTimestamp("created_at")
        );
    }
}
