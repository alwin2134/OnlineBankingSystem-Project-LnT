package model;

/**
 * Administrator user with privileges to manage users, monitor transactions, and configure settings.
 */
public class Admin extends User {
    public Admin() {
        setRole("ADMIN");
    }

    public Admin(int userId, String fullName, String email, String username, String passwordHash) {
        super(userId, fullName, email, username, passwordHash, "ADMIN");
    }

    @Override
    public String getDashboardTitle() {
        return "Admin Control Center";
    }

    public String manageUsers() {
        return "Admin " + getFullName() + " managing system users.";
    }
}
