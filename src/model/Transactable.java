package model;

import exception.InsufficientFundsException;
import exception.InvalidAccountException;

/**
 * Defines core financial operations supported by all bank accounts.
 */
public interface Transactable {
    void deposit(double amount) throws InvalidAccountException;
    void withdraw(double amount) throws InsufficientFundsException, InvalidAccountException;
    void transfer(Account target, double amount) throws InsufficientFundsException, InvalidAccountException;
}
