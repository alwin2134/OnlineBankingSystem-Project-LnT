package servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.User;
import service.BankingService;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;

/**
 * Handles user authentication (login, registration, and logout) over HTTP.
 */
@WebServlet("/auth")
public class AuthServlet extends HttpServlet {
    private transient BankingService bankingService;

    @Override
    public void init() throws ServletException {
        this.bankingService = new BankingService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        String action = req.getParameter("action");
        HttpSession session = req.getSession(false);

        try (PrintWriter out = resp.getWriter()) {
            if ("logout".equalsIgnoreCase(action)) {
                if (session != null) {
                    session.invalidate();
                }
                out.print("{\"status\":\"ok\",\"message\":\"Logged out\"}");
                return;
            }
            if (session != null && session.getAttribute("user") instanceof User user) {
                out.printf("{\"authenticated\":true,\"username\":\"%s\",\"role\":\"%s\"}",
                    user.getUsername(), user.getRole());
            } else {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                out.print("{\"authenticated\":false}");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        String action = req.getParameter("action");

        try (PrintWriter out = resp.getWriter()) {
            if ("register".equalsIgnoreCase(action)) {
                User created = bankingService.registerCustomer(
                    req.getParameter("fullName"),
                    req.getParameter("email"),
                    req.getParameter("username"),
                    req.getParameter("password")
                );
                resp.setStatus(HttpServletResponse.SC_CREATED);
                out.printf("{\"status\":\"created\",\"userId\":%d,\"username\":\"%s\"}",
                    created.getUserId(), created.getUsername());
                return;
            }

            User user = bankingService.login(req.getParameter("username"), req.getParameter("password"));
            if (user == null) {
                resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                out.print("{\"status\":\"error\",\"message\":\"Invalid username or password\"}");
                return;
            }
            HttpSession session = req.getSession(true);
            session.setAttribute("user", user);
            out.printf("{\"status\":\"ok\",\"userId\":%d,\"role\":\"%s\",\"dashboard\":\"%s\"}",
                user.getUserId(), user.getRole(), user.getDashboardTitle());
        } catch (IllegalArgumentException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().printf("{\"status\":\"error\",\"message\":\"%s\"}", e.getMessage());
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().printf("{\"status\":\"error\",\"message\":\"Database error: %s\"}", e.getMessage());
        }
    }
}
