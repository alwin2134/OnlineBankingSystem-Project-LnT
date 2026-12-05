package model;

import exception.InsufficientFundsException;
import exception.InvalidAccountException;

/**
 * Savings account enforcing a minimum balance requirement on withdrawals.
 */
public class SavingsAccount extends Account {
    private double minBalance;

    public SavingsAccount() {
        setAccountType("SAVINGS");
        this.minBalance = 500.0;
    }

    public SavingsAccount(int accountId, String accountNumber, int userId, double balance, String status, double minBalance) {
        super(accountId, accountNumber, userId, "SAVINGS", balance, status);
        this.minBalance = minBalance;
    }

    public double getMinBalance() { return minBalance; }
    public void setMinBalance(double minBalance) { this.minBalance = minBalance; }

    @Override
    public synchronized void withdraw(double amount) throws InsufficientFundsException, InvalidAccountException {
        validateActive();
        if (amount <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be positive.");
        }
        if (this.balance - amount < minBalance) {
            throw new InsufficientFundsException(
                String.format("Savings account must maintain minimum balance of %.2f (Available to withdraw: %.2f).",
                    minBalance, Math.max(0.0, this.balance - minBalance)));
        }
        this.balance -= amount;
    }
}
