package exception;

/**
 * Thrown when an account is not found, inactive, or invalid for the requested operation.
 */
public class InvalidAccountException extends Exception {
    public InvalidAccountException(String message) {
        super(message);
    }
}
