package servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.User;
import service.AdminService;
import service.BankingService;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Handles administrative operations: user management, operational metrics, and system settings.
 */
@WebServlet("/admin")
public class AdminServlet extends HttpServlet {
    private transient AdminService adminService;

    @Override
    public void init() throws ServletException {
        this.adminService = new AdminService(new BankingService());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        if (!isAdmin(req, resp)) return;

        try (PrintWriter out = resp.getWriter()) {
            List<User> users = adminService.getAllUsers();
            Map<String, Double> metrics = adminService.getVolumeByTransactionType();
            out.printf("{\"totalUsers\":%d,\"totalTransactions\":%d,\"depositVolume\":%.2f,\"withdrawVolume\":%.2f}",
                users.size(),
                adminService.getAllTransactions().size(),
                metrics.getOrDefault("DEPOSIT", 0.0),
                metrics.getOrDefault("WITHDRAW", 0.0));
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().printf("{\"error\":\"%s\"}", e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        if (!isAdmin(req, resp)) return;

        String action = req.getParameter("action");
        try (PrintWriter out = resp.getWriter()) {
            if ("updateSetting".equalsIgnoreCase(action)) {
                adminService.updateSetting(req.getParameter("key"), req.getParameter("value"));
                out.print("{\"status\":\"ok\",\"message\":\"Setting updated\"}");
            } else if ("deleteUser".equalsIgnoreCase(action)) {
                int userId = Integer.parseInt(req.getParameter("userId"));
                boolean deleted = adminService.deleteUser(userId);
                out.printf("{\"status\":\"%s\"}", deleted ? "deleted" : "not_found");
            } else {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.print("{\"status\":\"error\",\"message\":\"Unknown admin action\"}");
            }
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().printf("{\"status\":\"error\",\"message\":\"%s\"}", e.getMessage());
        }
    }

    private boolean isAdmin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !(session.getAttribute("user") instanceof User user) || !"ADMIN".equalsIgnoreCase(user.getRole())) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            resp.getWriter().print("{\"status\":\"error\",\"message\":\"Admin privileges required\"}");
            return false;
        }
        return true;
    }
}
