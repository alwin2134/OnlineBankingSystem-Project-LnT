package model;

/**
 * Customer user who owns bank accounts, performs transactions, and requests banking services.
 */
public class Customer extends User {
    public Customer() {
        setRole("CUSTOMER");
    }

    public Customer(int userId, String fullName, String email, String username, String passwordHash) {
        super(userId, fullName, email, username, passwordHash, "CUSTOMER");
    }

    @Override
    public String getDashboardTitle() {
        return "Customer Banking Portal";
    }

    public String viewAccounts() {
        return "Viewing accounts for " + getFullName();
    }
}
