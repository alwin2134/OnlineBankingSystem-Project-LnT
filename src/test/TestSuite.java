package test;

import exception.InsufficientFundsException;
import exception.InvalidAccountException;
import model.Account;
import model.ServiceRequest;
import model.User;
import service.AdminService;
import service.BankingService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;

/**
 * Self-contained unit, integration, and concurrency test suite for OnlineBankingSystem.
 */
public class TestSuite {
    private static int passed = 0;

    private static void assertTrue(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("FAILED: " + name);
        }
        passed++;
        System.out.println("[PASS] " + name);
    }

    public static void main(String[] args) throws Exception {
        BankingService banking = new BankingService(false);
        AdminService admin = new AdminService(banking);

        // 1. Login & Role Polymorphism
        User adminUser = banking.login("admin", "admin123");
        User custUser = banking.login("yash", "cust123");
        assertTrue(adminUser != null && "ADMIN".equals(adminUser.getRole()), "Admin authentication");
        assertTrue(custUser != null && "CUSTOMER".equals(custUser.getRole()), "Customer authentication");
        assertTrue(banking.login("yash", "wrong") == null, "Invalid password rejected");

        // 2. Customer Registration creates SavingsAccount
        User newCust = banking.registerCustomer("Saumya Dixit", "saumya@obsbank.com", "saumya", "pass123");
        List<Account> newCustAccounts = banking.getAccountsForUser(newCust.getUserId());
        assertTrue(newCustAccounts.size() == 1 && newCustAccounts.get(0).getBalance() == 1000.0,
            "Registration creates default SavingsAccount with 1000.00");

        // 3. Polymorphic withdraw rules (Savings min balance 500 vs Current overdraft 10000)
        boolean savingsBlocked = false;
        try {
            banking.withdraw(newCustAccounts.get(0).getAccountNumber(), 600.0, "Should violate min balance");
        } catch (InsufficientFundsException ex) {
            savingsBlocked = true;
        }
        assertTrue(savingsBlocked, "SavingsAccount enforces 500.00 minimum balance");

        banking.withdraw("OBS1002", 15000.0, "Overdraft test");
        assertTrue(banking.getAccountByNumber("OBS1002").getBalance() == -3000.0,
            "CurrentAccount allows overdraft within 10000.00 limit");

        // 4. Atomic transfer & InvalidAccountException
        boolean invalidBlocked = false;
        try {
            banking.transfer("OBS1001", "OBS9999", 500.0, "Bad target");
        } catch (InvalidAccountException ex) {
            invalidBlocked = true;
        }
        assertTrue(invalidBlocked && banking.getAccountByNumber("OBS1001").getBalance() == 25000.0,
            "Failed transfer preserves source account balance");

        // 5. Multithreaded concurrent transfers conserve total balance
        double beforeTotal = banking.getAccountByNumber("OBS1001").getBalance()
            + banking.getAccountByNumber("OBS1003").getBalance();
        List<Future<Void>> futures = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            futures.add(banking.transferAsync("OBS1001", "OBS1003", 100.0, "Concurrent #" + i));
        }
        for (Future<Void> f : futures) {
            f.get();
        }
        double afterTotal = banking.getAccountByNumber("OBS1001").getBalance()
            + banking.getAccountByNumber("OBS1003").getBalance();
        assertTrue(Math.abs(beforeTotal - afterTotal) < 0.001
                && banking.getAccountByNumber("OBS1001").getBalance() == 24000.0,
            "10 concurrent async transfers conserve total balance without race conditions");

        // 6. Services & Admin metrics
        ServiceRequest req = banking.applyForService(custUser.getUserId(), "INVESTMENT", 12000.0);
        assertTrue(admin.updateServiceStatus(req.getServiceId(), "APPROVED"), "Admin approves service request");
        Map<String, Double> metrics = admin.getVolumeByTransactionType();
        assertTrue(metrics.get("TRANSFER_OUT") >= 1000.0, "Admin operational metrics aggregate transfer volume");

        banking.shutdown();
        System.out.println("\nALL " + passed + " TESTS PASSED.");
    }
}
