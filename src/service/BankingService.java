package service;

import dao.*;
import exception.InsufficientFundsException;
import exception.InvalidAccountException;
import model.*;
import util.DBConnection;
import util.PasswordUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Core business logic for authentication, accounts, atomic transactions, and banking services.
 * Supports live MySQL via JDBC DAOs with automatic in-memory fallback when MySQL is offline.
 */
public class BankingService {
    private final UserDAO userDAO = new UserDAO();
    private final AccountDAO accountDAO = new AccountDAO();
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final ServiceDAO serviceDAO = new ServiceDAO();
    private final SettingsDAO settingsDAO = new SettingsDAO();

    private final boolean liveDatabase;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    // Thread-safe in-memory store used when MySQL is not running
    private final Map<Integer, User> memUsers = new ConcurrentHashMap<>();
    private final Map<String, Account> memAccounts = new ConcurrentHashMap<>();
    private final List<Transaction> memTransactions = Collections.synchronizedList(new ArrayList<>());
    private final List<ServiceRequest> memServices = Collections.synchronizedList(new ArrayList<>());
    private final Map<String, SystemSetting> memSettings = new ConcurrentHashMap<>();

    private final AtomicInteger userSeq = new AtomicInteger(10);
    private final AtomicInteger accountSeq = new AtomicInteger(100);
    private final AtomicInteger txnSeq = new AtomicInteger(1000);
    private final AtomicInteger serviceSeq = new AtomicInteger(500);

    public BankingService() {
        this(DBConnection.isDatabaseAvailable());
    }

    public BankingService(boolean useLiveDatabase) {
        this.liveDatabase = useLiveDatabase;
        if (!this.liveDatabase) {
            seedDemoData();
        }
    }

    public boolean isLiveDatabase() {
        return liveDatabase;
    }

    private void seedDemoData() {
        memUsers.put(1, new Admin(1, "System Administrator", "admin@obsbank.com", "admin", PasswordUtil.hash("admin123")));
        memUsers.put(2, new Customer(2, "Yash Singh", "yash@obsbank.com", "yash", PasswordUtil.hash("cust123")));
        memUsers.put(3, new Customer(3, "Ishita Rao", "ishita@obsbank.com", "ishita", PasswordUtil.hash("cust123")));

        Account a1 = new SavingsAccount(1, "OBS1001", 2, 25000.00, "ACTIVE", 500.0);
        Account a2 = new CurrentAccount(2, "OBS1002", 2, 12000.00, "ACTIVE", 10000.0);
        Account a3 = new SavingsAccount(3, "OBS1003", 3, 18500.00, "ACTIVE", 500.0);
        memAccounts.put(a1.getAccountNumber(), a1);
        memAccounts.put(a2.getAccountNumber(), a2);
        memAccounts.put(a3.getAccountNumber(), a3);

        long now = System.currentTimeMillis();
        memTransactions.add(new Transaction(1, 1, "DEPOSIT", 25000.0, 25000.0, "Initial Opening Deposit", new Timestamp(now - 86400000L * 3)));
        memTransactions.add(new Transaction(2, 2, "DEPOSIT", 15000.0, 15000.0, "Business Float", new Timestamp(now - 86400000L * 2)));
        memTransactions.add(new Transaction(3, 2, "WITHDRAW", 3000.0, 12000.0, "Vendor Payment", new Timestamp(now - 86400000L)));
        memTransactions.add(new Transaction(4, 3, "DEPOSIT", 18500.0, 18500.0, "Salary Credit", new Timestamp(now - 3600000L * 5)));

        memServices.add(new ServiceRequest(1, 2, "LOAN", 50000.0, "APPROVED", new Timestamp(now - 86400000L * 2)));
        memServices.add(new ServiceRequest(2, 3, "INVESTMENT", 15000.0, "PENDING", new Timestamp(now - 3600000L * 4)));

        memSettings.put("min_savings_balance", new SystemSetting("min_savings_balance", "500.00"));
        memSettings.put("max_transfer_limit", new SystemSetting("max_transfer_limit", "50000.00"));
        memSettings.put("current_overdraft_limit", new SystemSetting("current_overdraft_limit", "10000.00"));
    }

    public User login(String username, String password) throws SQLException {
        if (username == null || password == null || username.trim().isEmpty()) {
            return null;
        }
        String cleanUser = username.trim();
        if (liveDatabase) {
            User user = userDAO.findByUsername(cleanUser);
            if (user != null && PasswordUtil.verify(password, user.getPasswordHash())) {
                return user;
            }
            return null;
        }
        for (User u : memUsers.values()) {
            if (u.getUsername().equalsIgnoreCase(cleanUser) && PasswordUtil.verify(password, u.getPasswordHash())) {
                return u;
            }
        }
        return null;
    }

    public User registerCustomer(String fullName, String email, String username, String password) throws SQLException {
        if (fullName == null || fullName.trim().isEmpty() || username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name and username are required.");
        }
        String hash = PasswordUtil.hash(password);
        Customer customer = new Customer(0, fullName.trim(), email.trim(), username.trim(), hash);

        if (liveDatabase) {
            if (userDAO.findByUsername(customer.getUsername()) != null) {
                throw new IllegalArgumentException("Username already exists.");
            }
            User created = userDAO.createUser(customer);
            String accNum = "OBS" + (1000 + created.getUserId());
            accountDAO.createAccount(new SavingsAccount(0, accNum, created.getUserId(), 1000.00, "ACTIVE", 500.0));
            return created;
        }

        for (User u : memUsers.values()) {
            if (u.getUsername().equalsIgnoreCase(customer.getUsername())) {
                throw new IllegalArgumentException("Username already exists.");
            }
        }
        int id = userSeq.incrementAndGet();
        customer.setUserId(id);
        memUsers.put(id, customer);

        int accId = accountSeq.incrementAndGet();
        String accNum = "OBS" + (1000 + id);
        memAccounts.put(accNum, new SavingsAccount(accId, accNum, id, 1000.00, "ACTIVE", 500.0));
        return customer;
    }

    public List<Account> getAccountsForUser(int userId) throws SQLException {
        if (liveDatabase) {
            return accountDAO.findByUserId(userId);
        }
        List<Account> result = new ArrayList<>();
        for (Account acc : memAccounts.values()) {
            if (acc.getUserId() == userId) {
                result.add(acc);
            }
        }
        result.sort(Comparator.comparingInt(Account::getAccountId));
        return result;
    }

    public Account getAccountByNumber(String accountNumber) throws SQLException {
        if (liveDatabase) {
            return accountDAO.findByAccountNumber(accountNumber);
        }
        return memAccounts.get(accountNumber);
    }

    public void deposit(String accountNumber, double amount, String note)
            throws SQLException, InvalidAccountException {
        if (amount <= 0) {
            throw new IllegalArgumentException("Deposit amount must be greater than zero.");
        }
        if (liveDatabase) {
            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    Account acc = accountDAO.findByAccountNumber(conn, accountNumber);
                    if (acc == null) {
                        throw new InvalidAccountException("Account not found: " + accountNumber);
                    }
                    acc.deposit(amount);
                    accountDAO.updateBalance(conn, acc.getAccountId(), acc.getBalance());
                    transactionDAO.recordTransaction(conn,
                        new Transaction(0, acc.getAccountId(), "DEPOSIT", amount, acc.getBalance(), note, null));
                    conn.commit();
                } catch (Exception ex) {
                    conn.rollback();
                    if (ex instanceof SQLException) throw (SQLException) ex;
                    if (ex instanceof InvalidAccountException) throw (InvalidAccountException) ex;
                    throw new RuntimeException(ex);
                }
            }
            return;
        }

        Account acc = memAccounts.get(accountNumber);
        if (acc == null) {
            throw new InvalidAccountException("Account not found: " + accountNumber);
        }
        synchronized (acc) {
            acc.deposit(amount);
            memTransactions.add(0, new Transaction(
                txnSeq.incrementAndGet(), acc.getAccountId(), "DEPOSIT", amount, acc.getBalance(),
                note, new Timestamp(System.currentTimeMillis())));
        }
    }

    public void withdraw(String accountNumber, double amount, String note)
            throws SQLException, InsufficientFundsException, InvalidAccountException {
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be greater than zero.");
        }
        if (liveDatabase) {
            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    Account acc = accountDAO.findByAccountNumber(conn, accountNumber);
                    if (acc == null) {
                        throw new InvalidAccountException("Account not found: " + accountNumber);
                    }
                    acc.withdraw(amount);
                    accountDAO.updateBalance(conn, acc.getAccountId(), acc.getBalance());
                    transactionDAO.recordTransaction(conn,
                        new Transaction(0, acc.getAccountId(), "WITHDRAW", amount, acc.getBalance(), note, null));
                    conn.commit();
                } catch (Exception ex) {
                    conn.rollback();
                    if (ex instanceof SQLException) throw (SQLException) ex;
                    if (ex instanceof InsufficientFundsException) throw (InsufficientFundsException) ex;
                    if (ex instanceof InvalidAccountException) throw (InvalidAccountException) ex;
                    throw new RuntimeException(ex);
                }
            }
            return;
        }

        Account acc = memAccounts.get(accountNumber);
        if (acc == null) {
            throw new InvalidAccountException("Account not found: " + accountNumber);
        }
        synchronized (acc) {
            acc.withdraw(amount);
            memTransactions.add(0, new Transaction(
                txnSeq.incrementAndGet(), acc.getAccountId(), "WITHDRAW", amount, acc.getBalance(),
                note, new Timestamp(System.currentTimeMillis())));
        }
    }

    /**
     * Performs an atomic fund transfer between two accounts using commit/rollback in JDBC
     * and ordered locking in memory to prevent deadlocks under concurrent threads.
     */
    public synchronized void transfer(String fromAccountNum, String toAccountNum, double amount, String note)
            throws SQLException, InsufficientFundsException, InvalidAccountException {
        if (amount <= 0) {
            throw new IllegalArgumentException("Transfer amount must be greater than zero.");
        }
        double maxLimit = getMaxTransferLimit();
        if (amount > maxLimit) {
            throw new InsufficientFundsException(
                String.format("Transfer amount %.2f exceeds system limit of %.2f.", amount, maxLimit));
        }

        if (liveDatabase) {
            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    Account from = accountDAO.findByAccountNumber(conn, fromAccountNum);
                    Account to = accountDAO.findByAccountNumber(conn, toAccountNum);
                    if (from == null) throw new InvalidAccountException("Source account not found: " + fromAccountNum);
                    if (to == null) throw new InvalidAccountException("Target account not found: " + toAccountNum);

                    from.transfer(to, amount);
                    accountDAO.updateBalance(conn, from.getAccountId(), from.getBalance());
                    accountDAO.updateBalance(conn, to.getAccountId(), to.getBalance());

                    transactionDAO.recordTransaction(conn,
                        new Transaction(0, from.getAccountId(), "TRANSFER_OUT", amount, from.getBalance(),
                            "To " + toAccountNum + (note != null ? " - " + note : ""), null));
                    transactionDAO.recordTransaction(conn,
                        new Transaction(0, to.getAccountId(), "TRANSFER_IN", amount, to.getBalance(),
                            "From " + fromAccountNum + (note != null ? " - " + note : ""), null));
                    conn.commit();
                } catch (Exception ex) {
                    conn.rollback();
                    if (ex instanceof SQLException) throw (SQLException) ex;
                    if (ex instanceof InsufficientFundsException) throw (InsufficientFundsException) ex;
                    if (ex instanceof InvalidAccountException) throw (InvalidAccountException) ex;
                    throw new RuntimeException(ex);
                }
            }
            return;
        }

        Account from = memAccounts.get(fromAccountNum);
        Account to = memAccounts.get(toAccountNum);
        if (from == null) throw new InvalidAccountException("Source account not found: " + fromAccountNum);
        if (to == null) throw new InvalidAccountException("Target account not found: " + toAccountNum);

        from.transfer(to, amount);
        Timestamp now = new Timestamp(System.currentTimeMillis());
        memTransactions.add(0, new Transaction(
            txnSeq.incrementAndGet(), from.getAccountId(), "TRANSFER_OUT", amount, from.getBalance(),
            "To " + toAccountNum + (note != null ? " - " + note : ""), now));
        memTransactions.add(0, new Transaction(
            txnSeq.incrementAndGet(), to.getAccountId(), "TRANSFER_IN", amount, to.getBalance(),
            "From " + fromAccountNum + (note != null ? " - " + note : ""), now));
    }

    /**
     * Submits a transfer asynchronously on the banking thread pool.
     */
    public Future<Void> transferAsync(String fromAccountNum, String toAccountNum, double amount, String note) {
        return executor.submit(() -> {
            transfer(fromAccountNum, toAccountNum, amount, note);
            return null;
        });
    }

    public List<Transaction> getTransactionsForAccount(int accountId) throws SQLException {
        if (liveDatabase) {
            return transactionDAO.findByAccountId(accountId);
        }
        List<Transaction> result = new ArrayList<>();
        synchronized (memTransactions) {
            for (Transaction t : memTransactions) {
                if (t.getAccountId() == accountId) {
                    result.add(t);
                }
            }
        }
        return result;
    }

    public ServiceRequest applyForService(int userId, String serviceType, double amount) throws SQLException {
        if (amount <= 0) throw new IllegalArgumentException("Amount must be positive.");
        ServiceRequest req = new ServiceRequest(0, userId, serviceType.toUpperCase(), amount, "PENDING",
            new Timestamp(System.currentTimeMillis()));
        if (liveDatabase) {
            return serviceDAO.createRequest(req);
        }
        req.setServiceId(serviceSeq.incrementAndGet());
        memServices.add(0, req);
        return req;
    }

    public List<ServiceRequest> getServicesForUser(int userId) throws SQLException {
        if (liveDatabase) {
            return serviceDAO.findByUserId(userId);
        }
        List<ServiceRequest> result = new ArrayList<>();
        synchronized (memServices) {
            for (ServiceRequest s : memServices) {
                if (s.getUserId() == userId) {
                    result.add(s);
                }
            }
        }
        return result;
    }

    public boolean updateProfile(User user, String fullName, String email, String newPassword) throws SQLException {
        user.setFullName(fullName.trim());
        user.setEmail(email.trim());
        if (newPassword != null && !newPassword.trim().isEmpty()) {
            user.setPasswordHash(PasswordUtil.hash(newPassword.trim()));
        }
        if (liveDatabase) {
            return userDAO.updateUser(user);
        }
        memUsers.put(user.getUserId(), user);
        return true;
    }

    private double getMaxTransferLimit() throws SQLException {
        String val = liveDatabase
            ? settingsDAO.getValue("max_transfer_limit", "50000.00")
            : memSettings.getOrDefault("max_transfer_limit", new SystemSetting("max_transfer_limit", "50000.00")).getSettingValue();
        try {
            return Double.parseDouble(val);
        } catch (NumberFormatException e) {
            return 50000.00;
        }
    }

    // Package-private accessors shared with AdminService for in-memory mode
    Map<Integer, User> getMemUsers() { return memUsers; }
    Map<String, Account> getMemAccounts() { return memAccounts; }
    List<Transaction> getMemTransactions() { return memTransactions; }
    List<ServiceRequest> getMemServices() { return memServices; }
    Map<String, SystemSetting> getMemSettings() { return memSettings; }
    AtomicInteger getUserSeq() { return userSeq; }
    AtomicInteger getAccountSeq() { return accountSeq; }

    public void shutdown() {
        executor.shutdown();
    }
}
