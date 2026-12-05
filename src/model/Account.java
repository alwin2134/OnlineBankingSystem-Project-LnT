package model;

import exception.InsufficientFundsException;
import exception.InvalidAccountException;

/**
 * Abstract base class for bank accounts implementing Transactable.
 * Subclasses enforce account-specific withdrawal rules via polymorphism.
 */
public abstract class Account implements Transactable {
    private int accountId;
    private String accountNumber;
    private int userId;
    private String accountType;
    protected double balance;
    private String status;

    public Account() {}

    public Account(int accountId, String accountNumber, int userId, String accountType, double balance, String status) {
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.userId = userId;
        this.accountType = accountType;
        this.balance = balance;
        this.status = status;
    }

    protected void validateActive() throws InvalidAccountException {
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            throw new InvalidAccountException("Account " + accountNumber + " is not active (status: " + status + ").");
        }
    }

    @Override
    public synchronized void deposit(double amount) throws InvalidAccountException {
        validateActive();
        if (amount <= 0) {
            throw new IllegalArgumentException("Deposit amount must be positive.");
        }
        this.balance += amount;
    }

    @Override
    public abstract void withdraw(double amount) throws InsufficientFundsException, InvalidAccountException;

    @Override
    public synchronized void transfer(Account target, double amount)
            throws InsufficientFundsException, InvalidAccountException {
        if (target == null) {
            throw new InvalidAccountException("Target account cannot be null.");
        }
        if (this.accountNumber.equals(target.getAccountNumber())) {
            throw new InvalidAccountException("Cannot transfer to the same account.");
        }
        target.validateActive();
        this.withdraw(amount);
        target.deposit(amount);
    }

    public int getAccountId() { return accountId; }
    public void setAccountId(int accountId) { this.accountId = accountId; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }

    public synchronized double getBalance() { return balance; }
    public synchronized void setBalance(double balance) { this.balance = balance; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
