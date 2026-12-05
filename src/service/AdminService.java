package service;

import dao.*;
import model.*;
import util.PasswordUtil;

import java.sql.SQLException;
import java.util.*;

/**
 * Administrative business logic for user management, transaction monitoring,
 * system settings, and operational metrics.
 */
public class AdminService {
    private final BankingService bankingService;
    private final UserDAO userDAO = new UserDAO();
    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();
    private final SettingsDAO settingsDAO = new SettingsDAO();

    public AdminService(BankingService bankingService) {
        this.bankingService = bankingService;
    }

    public List<User> getAllUsers() throws SQLException {
        if (bankingService.isLiveDatabase()) {
            return userDAO.findAll();
        }
        List<User> list = new ArrayList<>(bankingService.getMemUsers().values());
        list.sort(Comparator.comparingInt(User::getUserId));
        return list;
    }

    public User createUser(String fullName, String email, String username, String password, String role) throws SQLException {
        String hash = PasswordUtil.hash(password);
        User user = "ADMIN".equalsIgnoreCase(role)
            ? new Admin(0, fullName, email, username, hash)
            : new Customer(0, fullName, email, username, hash);

        if (bankingService.isLiveDatabase()) {
            User created = userDAO.createUser(user);
            if ("CUSTOMER".equalsIgnoreCase(role)) {
                accountDAO.createAccount(new SavingsAccount(0, "OBS" + (1000 + created.getUserId()),
                    created.getUserId(), 1000.0, "ACTIVE", 500.0));
            }
            return created;
        }

        int id = bankingService.getUserSeq().incrementAndGet();
        user.setUserId(id);
        bankingService.getMemUsers().put(id, user);
        if ("CUSTOMER".equalsIgnoreCase(role)) {
            int accId = bankingService.getAccountSeq().incrementAndGet();
            String accNum = "OBS" + (1000 + id);
            bankingService.getMemAccounts().put(accNum, new SavingsAccount(accId, accNum, id, 1000.0, "ACTIVE", 500.0));
        }
        return user;
    }

    public boolean deleteUser(int userId) throws SQLException {
        if (bankingService.isLiveDatabase()) {
            return userDAO.deleteUser(userId);
        }
        return bankingService.getMemUsers().remove(userId) != null;
    }

    public Map<String, Account> getAllAccountsMap() throws SQLException {
        if (bankingService.isLiveDatabase()) {
            return accountDAO.findAllAsMap();
        }
        return new LinkedHashMap<>(bankingService.getMemAccounts());
    }

    public List<Transaction> getAllTransactions() throws SQLException {
        if (bankingService.isLiveDatabase()) {
            return transactionDAO.findAll();
        }
        synchronized (bankingService.getMemTransactions()) {
            return new ArrayList<>(bankingService.getMemTransactions());
        }
    }

    public List<ServiceRequest> getAllServiceRequests() throws SQLException {
        if (bankingService.isLiveDatabase()) {
            return serviceDAO.findAll();
        }
        synchronized (bankingService.getMemServices()) {
            return new ArrayList<>(bankingService.getMemServices());
        }
    }

    public boolean updateServiceStatus(int serviceId, String status) throws SQLException {
        if (bankingService.isLiveDatabase()) {
            return serviceDAO.updateStatus(serviceId, status);
        }
        synchronized (bankingService.getMemServices()) {
            for (ServiceRequest req : bankingService.getMemServices()) {
                if (req.getServiceId() == serviceId) {
                    req.setStatus(status);
                    return true;
                }
            }
        }
        return false;
    }

    public Map<String, SystemSetting> getAllSettings() throws SQLException {
        if (bankingService.isLiveDatabase()) {
            return settingsDAO.findAll();
        }
        return new LinkedHashMap<>(bankingService.getMemSettings());
    }

    public void updateSetting(String key, String value) throws SQLException {
        if (bankingService.isLiveDatabase()) {
            settingsDAO.upsertSetting(key, value);
            return;
        }
        bankingService.getMemSettings().put(key, new SystemSetting(key, value));
    }

    /**
     * Computes total transaction volume grouped by transaction type for admin charts.
     */
    public Map<String, Double> getVolumeByTransactionType() throws SQLException {
        Map<String, Double> totals = new LinkedHashMap<>();
        totals.put("DEPOSIT", 0.0);
        totals.put("WITHDRAW", 0.0);
        totals.put("TRANSFER_OUT", 0.0);
        totals.put("TRANSFER_IN", 0.0);
        for (Transaction t : getAllTransactions()) {
            totals.merge(t.getTxnType(), t.getAmount(), Double::sum);
        }
        return totals;
    }
}
