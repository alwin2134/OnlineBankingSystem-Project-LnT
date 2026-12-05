package util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Utility class managing JDBC connections to the MySQL database.
 */
public class DBConnection {
    private static final String URL = System.getenv().getOrDefault(
        "OBS_DB_URL", "jdbc:mysql://localhost:3306/bankdb?useSSL=false&serverTimezone=UTC");
    private static final String USER = System.getenv().getOrDefault("OBS_DB_USER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("OBS_DB_PASSWORD", "");

    private DBConnection() {}

    /**
     * Opens and returns a new JDBC Connection to bankdb.
     *
     * @return active SQL Connection
     * @throws SQLException if connection fails or driver is missing
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /**
     * Checks whether a live MySQL connection can be established.
     *
     * @return true if MySQL is reachable and credentials are valid
     */
    public static boolean isDatabaseAvailable() {
        try (Connection conn = getConnection()) {
            return conn != null && !conn.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }
}
