package exception;

/**
 * Thrown when a withdrawal or transfer violates account balance or overdraft rules.
 */
public class InsufficientFundsException extends Exception {
    public InsufficientFundsException(String message) {
        super(message);
    }
}
