package ui;

import model.Account;
import model.ServiceRequest;
import model.Transaction;
import model.User;
import service.BankingService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;

/**
 * Customer Dashboard with teal sidebar navigation, account overview, transactions,
 * loan/investment applications, and profile management.
 */
public class CustomerDashboardFrame extends JFrame {
    private final BankingService bankingService;
    private final User currentUser;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);

    private JPanel kpiRow;
    private DefaultTableModel accountTableModel;
    private DefaultTableModel txnTableModel;
    private DefaultTableModel serviceTableModel;
    private JComboBox<String> accountSelector;

    public CustomerDashboardFrame(BankingService bankingService, User currentUser) {
        this.bankingService = bankingService;
        this.currentUser = currentUser;
        setTitle("Online Banking System - " + currentUser.getDashboardTitle());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 640);
        setMinimumSize(new Dimension(820, 540));
        setLocationRelativeTo(null);
        initUI();
        refreshData();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);

        // Top header
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.ACTION);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel("Welcome, " + currentUser.getFullName());
        title.setForeground(Color.WHITE);
        title.setFont(Theme.TITLE_FONT);
        JButton logoutBtn = Theme.dangerButton("Sign Out");
        logoutBtn.addActionListener(e -> {
            dispose();
            new LoginFrame(bankingService).setVisible(true);
        });
        header.add(title, BorderLayout.WEST);
        header.add(logoutBtn, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        // Teal sidebar (matching Review 1 wireframe)
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.SUCCESS);
        sidebar.setPreferredSize(new Dimension(210, 0));
        sidebar.setBorder(new EmptyBorder(18, 12, 18, 12));

        addNavButton(sidebar, "Accounts & History", "ACCOUNTS");
        addNavButton(sidebar, "Perform Transaction", "TRANSACT");
        addNavButton(sidebar, "Loans & Investments", "SERVICES");
        addNavButton(sidebar, "Profile Settings", "PROFILE");

        root.add(sidebar, BorderLayout.WEST);

        contentPanel.setBackground(Theme.BACKGROUND);
        contentPanel.setBorder(new EmptyBorder(16, 16, 16, 16));
        contentPanel.add(buildAccountsPanel(), "ACCOUNTS");
        contentPanel.add(buildTransactionPanel(), "TRANSACT");
        contentPanel.add(buildServicesPanel(), "SERVICES");
        contentPanel.add(buildProfilePanel(), "PROFILE");

        root.add(contentPanel, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addNavButton(JPanel sidebar, String label, String cardName) {
        JButton btn = new JButton(label);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setBackground(new Color(0x0F, 0x76, 0x6E));
        btn.setForeground(Color.WHITE);
        btn.setFont(Theme.BOLD_FONT);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(8, 12, 8, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addActionListener(e -> {
            refreshData();
            cardLayout.show(contentPanel, cardName);
        });
        sidebar.add(btn);
        sidebar.add(Box.createVerticalStrut(10));
    }

    private JPanel buildAccountsPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);

        kpiRow = new JPanel(new GridLayout(1, 3, 12, 12));
        kpiRow.setOpaque(false);
        panel.add(kpiRow, BorderLayout.NORTH);

        accountTableModel = new DefaultTableModel(new String[]{"Account #", "Type", "Balance", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable accountTable = new JTable(accountTableModel);
        accountTable.setRowHeight(26);

        txnTableModel = new DefaultTableModel(new String[]{"Txn ID", "Type", "Amount", "Balance After", "Note", "Date"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable txnTable = new JTable(txnTableModel);
        txnTable.setRowHeight(25);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(txnTableModel);
        txnTable.setRowSorter(sorter);

        JTextField filterField = new JTextField(18);
        filterField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void filter() {
                String text = filterField.getText().trim();
                sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + text));
            }
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
        });

        JPanel txnWrap = new JPanel(new BorderLayout(8, 8));
        txnWrap.setOpaque(false);
        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Transaction History (Filter): "));
        filterBar.add(filterField);
        txnWrap.add(filterBar, BorderLayout.NORTH);
        txnWrap.add(new JScrollPane(txnTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
            new JScrollPane(accountTable), txnWrap);
        split.setDividerLocation(140);
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTransactionPanel() {
        JPanel card = Theme.cardPanel();
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        accountSelector = new JComboBox<>();
        JComboBox<String> typeBox = new JComboBox<>(new String[]{"DEPOSIT", "WITHDRAW", "TRANSFER"});
        JTextField targetField = new JTextField(16);
        JTextField amountField = new JTextField(16);
        JTextField noteField = new JTextField(16);
        JButton submitBtn = Theme.primaryButton("Execute Transaction");

        gbc.gridx = 0; gbc.gridy = 0; card.add(new JLabel("Source Account"), gbc);
        gbc.gridx = 1; card.add(accountSelector, gbc);
        gbc.gridx = 0; gbc.gridy = 1; card.add(new JLabel("Operation"), gbc);
        gbc.gridx = 1; card.add(typeBox, gbc);
        gbc.gridx = 0; gbc.gridy = 2; card.add(new JLabel("Target Account # (Transfers only)"), gbc);
        gbc.gridx = 1; card.add(targetField, gbc);
        gbc.gridx = 0; gbc.gridy = 3; card.add(new JLabel("Amount"), gbc);
        gbc.gridx = 1; card.add(amountField, gbc);
        gbc.gridx = 0; gbc.gridy = 4; card.add(new JLabel("Reference Note"), gbc);
        gbc.gridx = 1; card.add(noteField, gbc);
        gbc.gridx = 1; gbc.gridy = 5; card.add(submitBtn, gbc);

        submitBtn.addActionListener(e -> {
            String accNum = (String) accountSelector.getSelectedItem();
            String op = (String) typeBox.getSelectedItem();
            if (accNum == null) return;
            try {
                double amount = Double.parseDouble(amountField.getText().trim());
                int confirm = JOptionPane.showConfirmDialog(this,
                    String.format("Confirm %s of %.2f on %s?", op, amount, accNum),
                    "Confirm Transaction", JOptionPane.YES_NO_OPTION);
                if (confirm != JOptionPane.YES_OPTION) return;

                if ("DEPOSIT".equals(op)) {
                    bankingService.deposit(accNum, amount, noteField.getText().trim());
                } else if ("WITHDRAW".equals(op)) {
                    bankingService.withdraw(accNum, amount, noteField.getText().trim());
                } else {
                    bankingService.transfer(accNum, targetField.getText().trim(), amount, noteField.getText().trim());
                }
                JOptionPane.showMessageDialog(this, op + " completed successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                amountField.setText("");
                noteField.setText("");
                refreshData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Transaction Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        return card;
    }

    private JPanel buildServicesPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);

        JPanel form = Theme.cardPanel();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 12, 8));
        JComboBox<String> serviceType = new JComboBox<>(new String[]{"LOAN", "INVESTMENT"});
        JTextField amountField = new JTextField(10);
        JButton applyBtn = Theme.accentButton("Apply Now");
        form.add(new JLabel("Service Type:"));
        form.add(serviceType);
        form.add(new JLabel("Amount:"));
        form.add(amountField);
        form.add(applyBtn);

        serviceTableModel = new DefaultTableModel(new String[]{"ID", "Type", "Amount", "Status", "Submitted"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(serviceTableModel);
        table.setRowHeight(25);

        applyBtn.addActionListener(e -> {
            try {
                double amt = Double.parseDouble(amountField.getText().trim());
                bankingService.applyForService(currentUser.getUserId(), (String) serviceType.getSelectedItem(), amt);
                amountField.setText("");
                refreshData();
                JOptionPane.showMessageDialog(this, "Application submitted!", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildProfilePanel() {
        JPanel card = Theme.cardPanel();
        card.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JTextField nameField = new JTextField(currentUser.getFullName(), 20);
        JTextField emailField = new JTextField(currentUser.getEmail(), 20);
        JPasswordField passField = new JPasswordField(20);
        JButton saveBtn = Theme.primaryButton("Update Profile");

        gbc.gridx = 0; gbc.gridy = 0; card.add(new JLabel("Full Name"), gbc);
        gbc.gridx = 1; card.add(nameField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; card.add(new JLabel("Email"), gbc);
        gbc.gridx = 1; card.add(emailField, gbc);
        gbc.gridx = 0; gbc.gridy = 2; card.add(new JLabel("New Password (optional)"), gbc);
        gbc.gridx = 1; card.add(passField, gbc);
        gbc.gridx = 1; gbc.gridy = 3; card.add(saveBtn, gbc);

        saveBtn.addActionListener(e -> {
            try {
                bankingService.updateProfile(currentUser, nameField.getText(), emailField.getText(),
                    new String(passField.getPassword()));
                passField.setText("");
                JOptionPane.showMessageDialog(this, "Profile updated.", "Saved", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        return card;
    }

    private void refreshData() {
        try {
            List<Account> accounts = bankingService.getAccountsForUser(currentUser.getUserId());
            accountTableModel.setRowCount(0);
            txnTableModel.setRowCount(0);
            if (accountSelector != null) accountSelector.removeAllItems();

            double totalBal = 0.0;
            for (Account a : accounts) {
                totalBal += a.getBalance();
                accountTableModel.addRow(new Object[]{
                    a.getAccountNumber(), a.getAccountType(), String.format("%.2f", a.getBalance()), a.getStatus()
                });
                if (accountSelector != null) accountSelector.addItem(a.getAccountNumber());
                for (Transaction t : bankingService.getTransactionsForAccount(a.getAccountId())) {
                    txnTableModel.addRow(new Object[]{
                        t.getTxnId(), t.getTxnType(), String.format("%.2f", t.getAmount()),
                        String.format("%.2f", t.getBalanceAfter()), t.getReferenceNote(), t.getTxnDate()
                    });
                }
            }

            List<ServiceRequest> services = bankingService.getServicesForUser(currentUser.getUserId());
            if (serviceTableModel != null) {
                serviceTableModel.setRowCount(0);
                for (ServiceRequest s : services) {
                    serviceTableModel.addRow(new Object[]{
                        s.getServiceId(), s.getServiceType(), String.format("%.2f", s.getAmount()),
                        s.getStatus(), s.getCreatedAt()
                    });
                }
            }

            kpiRow.removeAll();
            kpiRow.add(Theme.kpiCard("Total Balance", String.format("%.2f", totalBal), Theme.SUCCESS));
            kpiRow.add(Theme.kpiCard("Active Accounts", String.valueOf(accounts.size()), Theme.ACTION));
            kpiRow.add(Theme.kpiCard("Service Requests", String.valueOf(services.size()), Theme.PRIMARY));
            kpiRow.revalidate();
            kpiRow.repaint();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load data: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
