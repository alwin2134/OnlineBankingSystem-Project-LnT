package servlet;

import exception.InsufficientFundsException;
import exception.InvalidAccountException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.Account;
import model.Transaction;
import model.User;
import service.BankingService;

import java.io.IOException;
import java.io.PrintWriter;
import java.sql.SQLException;
import java.util.List;

/**
 * Handles customer account queries and atomic deposit, withdrawal, and transfer requests.
 */
@WebServlet("/transactions")
public class TransactionServlet extends HttpServlet {
    private transient BankingService bankingService;

    @Override
    public void init() throws ServletException {
        this.bankingService = new BankingService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        User user = getAuthenticatedUser(req, resp);
        if (user == null) return;

        try (PrintWriter out = resp.getWriter()) {
            List<Account> accounts = bankingService.getAccountsForUser(user.getUserId());
            StringBuilder json = new StringBuilder("{\"accounts\":[");
            for (int i = 0; i < accounts.size(); i++) {
                Account a = accounts.get(i);
                if (i > 0) json.append(',');
                json.append(String.format("{\"accountNumber\":\"%s\",\"type\":\"%s\",\"balance\":%.2f,\"status\":\"%s\"}",
                    a.getAccountNumber(), a.getAccountType(), a.getBalance(), a.getStatus()));
            }
            json.append("],\"transactions\":[");
            if (!accounts.isEmpty()) {
                List<Transaction> txns = bankingService.getTransactionsForAccount(accounts.get(0).getAccountId());
                for (int i = 0; i < txns.size(); i++) {
                    Transaction t = txns.get(i);
                    if (i > 0) json.append(',');
                    json.append(String.format("{\"txnId\":%d,\"type\":\"%s\",\"amount\":%.2f,\"balanceAfter\":%.2f}",
                        t.getTxnId(), t.getTxnType(), t.getAmount(), t.getBalanceAfter()));
                }
            }
            json.append("]}");
            out.print(json);
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().printf("{\"error\":\"%s\"}", e.getMessage());
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setContentType("application/json;charset=UTF-8");
        User user = getAuthenticatedUser(req, resp);
        if (user == null) return;

        String type = req.getParameter("type");
        String accountNumber = req.getParameter("accountNumber");
        String targetAccount = req.getParameter("targetAccount");
        String note = req.getParameter("note");

        try (PrintWriter out = resp.getWriter()) {
            double amount = Double.parseDouble(req.getParameter("amount"));
            if ("DEPOSIT".equalsIgnoreCase(type)) {
                bankingService.deposit(accountNumber, amount, note);
            } else if ("WITHDRAW".equalsIgnoreCase(type)) {
                bankingService.withdraw(accountNumber, amount, note);
            } else if ("TRANSFER".equalsIgnoreCase(type)) {
                bankingService.transfer(accountNumber, targetAccount, amount, note);
            } else {
                resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                out.print("{\"status\":\"error\",\"message\":\"Unsupported transaction type\"}");
                return;
            }
            Account updated = bankingService.getAccountByNumber(accountNumber);
            out.printf("{\"status\":\"ok\",\"accountNumber\":\"%s\",\"newBalance\":%.2f}",
                accountNumber, updated != null ? updated.getBalance() : 0.0);
        } catch (InsufficientFundsException | InvalidAccountException | IllegalArgumentException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().printf("{\"status\":\"error\",\"message\":\"%s\"}", e.getMessage());
        } catch (SQLException e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().printf("{\"status\":\"error\",\"message\":\"Database error: %s\"}", e.getMessage());
        }
    }

    private User getAuthenticatedUser(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !(session.getAttribute("user") instanceof User user)) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.getWriter().print("{\"status\":\"error\",\"message\":\"Authentication required\"}");
            return null;
        }
        return user;
    }
}
