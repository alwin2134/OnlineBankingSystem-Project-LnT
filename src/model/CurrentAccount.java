package model;

import exception.InsufficientFundsException;
import exception.InvalidAccountException;

/**
 * Current account supporting an overdraft limit for withdrawals.
 */
public class CurrentAccount extends Account {
    private double overdraftLimit;

    public CurrentAccount() {
        setAccountType("CURRENT");
        this.overdraftLimit = 10000.0;
    }

    public CurrentAccount(int accountId, String accountNumber, int userId, double balance, String status, double overdraftLimit) {
        super(accountId, accountNumber, userId, "CURRENT", balance, status);
        this.overdraftLimit = overdraftLimit;
    }

    public double getOverdraftLimit() { return overdraftLimit; }
    public void setOverdraftLimit(double overdraftLimit) { this.overdraftLimit = overdraftLimit; }

    @Override
    public synchronized void withdraw(double amount) throws InsufficientFundsException, InvalidAccountException {
        validateActive();
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive.");
        }
        if (this.balance - amount < -overdraftLimit) {
            throw new InsufficientFundsException(
                String.format("Exceeds overdraft limit of %.2f (Max withdrawable: %.2f).",
                    overdraftLimit, this.balance + overdraftLimit));
        }
        this.balance -= amount;
    }
}
