package ui;

import model.User;
import service.BankingService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;

/**
 * Responsive Login & Customer Registration window using BorderLayout and GridBagLayout.
 */
public class LoginFrame extends JFrame {
    private final BankingService bankingService;

    public LoginFrame(BankingService bankingService) {
        this.bankingService = bankingService;
        setTitle("Online Banking System - Sign In");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(520, 480);
        setMinimumSize(new Dimension(440, 420));
        setLocationRelativeTo(null);
        initComponents();
    }

    private void initComponents() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);

        // Top header bar
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.PRIMARY);
        header.setBorder(new EmptyBorder(16, 24, 16, 24));
        JLabel title = new JLabel("Online Banking System");
        title.setForeground(Color.WHITE);
        title.setFont(Theme.TITLE_FONT);
        JLabel modeBadge = new JLabel(bankingService.isLiveDatabase() ? "MySQL Connected" : "Demo Mode (In-Memory)");
        modeBadge.setForeground(Theme.SUCCESS);
        modeBadge.setFont(Theme.BOLD_FONT);
        header.add(title, BorderLayout.WEST);
        header.add(modeBadge, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Center tabbed card
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BOLD_FONT);
        tabs.addTab("Sign In", buildLoginPanel());
        tabs.addTab("Register Customer", buildRegisterPanel());

        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setBackground(Theme.BACKGROUND);
        centerWrap.setBorder(new EmptyBorder(20, 24, 20, 24));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        centerWrap.add(tabs, gbc);

        root.add(centerWrap, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.CARD_BG);
        panel.setBorder(new EmptyBorder(20, 24, 20, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JTextField userField = new JTextField(20);
        JPasswordField passField = new JPasswordField(20);
        JButton loginBtn = Theme.primaryButton("Sign In");
        JLabel hint = new JLabel("Demo accounts: admin / admin123  |  yash / cust123");
        hint.setForeground(Theme.TEXT_MUTED);
        hint.setFont(new Font("Segoe UI", Font.ITALIC, 12));

        gbc.gridy = 0; panel.add(new JLabel("Username"), gbc);
        gbc.gridy = 1; panel.add(userField, gbc);
        gbc.gridy = 2; panel.add(new JLabel("Password"), gbc);
        gbc.gridy = 3; panel.add(passField, gbc);
        gbc.gridy = 4; gbc.insets = new Insets(14, 4, 6, 4); panel.add(loginBtn, gbc);
        gbc.gridy = 5; gbc.insets = new Insets(6, 4, 0, 4); panel.add(hint, gbc);

        loginBtn.addActionListener(e -> {
            try {
                User user = bankingService.login(userField.getText(), new String(passField.getPassword()));
                if (user == null) {
                    JOptionPane.showMessageDialog(this, "Invalid username or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                dispose();
                if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                    new AdminDashboardFrame(bankingService, user).setVisible(true);
                } else {
                    new CustomerDashboardFrame(bankingService, user).setVisible(true);
                }
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        return panel;
    }

    private JPanel buildRegisterPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.CARD_BG);
        panel.setBorder(new EmptyBorder(16, 24, 16, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JTextField nameField = new JTextField(20);
        JTextField emailField = new JTextField(20);
        JTextField userField = new JTextField(20);
        JPasswordField passField = new JPasswordField(20);
        JButton regBtn = Theme.accentButton("Create Customer Account");

        gbc.gridy = 0; panel.add(new JLabel("Full Name"), gbc);
        gbc.gridy = 1; panel.add(nameField, gbc);
        gbc.gridy = 2; panel.add(new JLabel("Email"), gbc);
        gbc.gridy = 3; panel.add(emailField, gbc);
        gbc.gridy = 4; panel.add(new JLabel("Username"), gbc);
        gbc.gridy = 5; panel.add(userField, gbc);
        gbc.gridy = 6; panel.add(new JLabel("Password"), gbc);
        gbc.gridy = 7; panel.add(passField, gbc);
        gbc.gridy = 8; gbc.insets = new Insets(12, 4, 4, 4); panel.add(regBtn, gbc);

        regBtn.addActionListener(e -> {
            try {
                User created = bankingService.registerCustomer(
                    nameField.getText(), emailField.getText(),
                    userField.getText(), new String(passField.getPassword()));
                JOptionPane.showMessageDialog(this,
                    "Registered " + created.getUsername() + " with a new Savings Account (1000.00 opening balance).",
                    "Registration Successful", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Registration Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        return panel;
    }
}
