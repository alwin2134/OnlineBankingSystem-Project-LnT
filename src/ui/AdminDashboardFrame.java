package ui;

import model.ServiceRequest;
import model.SystemSetting;
import model.Transaction;
import model.User;
import service.AdminService;
import service.BankingService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

/**
 * Admin Dashboard with navy sidebar navigation, operational metrics chart,
 * user management, transaction monitoring, and system settings.
 */
public class AdminDashboardFrame extends JFrame {
    private final BankingService bankingService;
    private final AdminService adminService;
    private final User currentUser;
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);

    private JPanel kpiRow;
    private MetricsChartPanel chartPanel;
    private DefaultTableModel userTableModel;
    private DefaultTableModel txnTableModel;
    private DefaultTableModel serviceTableModel;
    private DefaultTableModel settingsTableModel;

    public AdminDashboardFrame(BankingService bankingService, User currentUser) {
        this.bankingService = bankingService;
        this.adminService = new AdminService(bankingService);
        this.currentUser = currentUser;
        setTitle("Online Banking System - " + currentUser.getDashboardTitle());
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1040, 680);
        setMinimumSize(new Dimension(860, 560));
        setLocationRelativeTo(null);
        initUI();
        refreshData();
    }

    private void initUI() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.ACTION);
        header.setBorder(new EmptyBorder(12, 20, 12, 20));
        JLabel title = new JLabel("Admin Control Center - " + currentUser.getFullName());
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

        // Navy sidebar (matching Review 1 wireframe)
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(Theme.PRIMARY);
        sidebar.setPreferredSize(new Dimension(210, 0));
        sidebar.setBorder(new EmptyBorder(18, 12, 18, 12));

        addNavButton(sidebar, "Operational Metrics", "METRICS");
        addNavButton(sidebar, "User Management", "USERS");
        addNavButton(sidebar, "Transactions & Services", "TXNS");
        addNavButton(sidebar, "System Settings", "SETTINGS");

        root.add(sidebar, BorderLayout.WEST);

        contentPanel.setBackground(Theme.BACKGROUND);
        contentPanel.setBorder(new EmptyBorder(16, 16, 16, 16));
        contentPanel.add(buildMetricsPanel(), "METRICS");
        contentPanel.add(buildUsersPanel(), "USERS");
        contentPanel.add(buildTransactionsPanel(), "TXNS");
        contentPanel.add(buildSettingsPanel(), "SETTINGS");

        root.add(contentPanel, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addNavButton(JPanel sidebar, String label, String cardName) {
        JButton btn = new JButton(label);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setBackground(new Color(0x16, 0x3A, 0x5F));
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

    private JPanel buildMetricsPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);
        kpiRow = new JPanel(new GridLayout(1, 3, 12, 12));
        kpiRow.setOpaque(false);
        panel.add(kpiRow, BorderLayout.NORTH);

        chartPanel = new MetricsChartPanel();
        panel.add(chartPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildUsersPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);

        JPanel form = Theme.cardPanel();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 8, 6));
        JTextField nameField = new JTextField(10);
        JTextField emailField = new JTextField(12);
        JTextField userField = new JTextField(8);
        JTextField passField = new JTextField(8);
        JComboBox<String> roleBox = new JComboBox<>(new String[]{"CUSTOMER", "ADMIN"});
        JButton addBtn = Theme.accentButton("Add User");
        JButton delBtn = Theme.dangerButton("Delete Selected");

        form.add(new JLabel("Name:")); form.add(nameField);
        form.add(new JLabel("Email:")); form.add(emailField);
        form.add(new JLabel("User:")); form.add(userField);
        form.add(new JLabel("Pass:")); form.add(passField);
        form.add(roleBox);
        form.add(addBtn);
        form.add(delBtn);

        userTableModel = new DefaultTableModel(new String[]{"ID", "Full Name", "Email", "Username", "Role"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(userTableModel);
        table.setRowHeight(25);

        addBtn.addActionListener(e -> {
            try {
                adminService.createUser(nameField.getText(), emailField.getText(),
                    userField.getText(), passField.getText(), (String) roleBox.getSelectedItem());
                nameField.setText(""); emailField.setText(""); userField.setText(""); passField.setText("");
                refreshData();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        delBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) return;
            int id = (int) userTableModel.getValueAt(row, 0);
            try {
                adminService.deleteUser(id);
                refreshData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildTransactionsPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);

        txnTableModel = new DefaultTableModel(new String[]{"Txn ID", "Account ID", "Type", "Amount", "Balance After", "Note"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable txnTable = new JTable(txnTableModel);
        txnTable.setRowHeight(24);
        TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(txnTableModel);
        txnTable.setRowSorter(sorter);

        JTextField filterField = new JTextField(20);
        filterField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            private void filter() {
                String text = filterField.getText().trim();
                sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + text));
            }
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { filter(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { filter(); }
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.setOpaque(false);
        top.add(new JLabel("Search Transactions: "));
        top.add(filterField);

        serviceTableModel = new DefaultTableModel(new String[]{"Req ID", "User ID", "Type", "Amount", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable svcTable = new JTable(serviceTableModel);
        svcTable.setRowHeight(24);

        JButton approveBtn = Theme.accentButton("Approve Selected Service");
        approveBtn.addActionListener(e -> {
            int row = svcTable.getSelectedRow();
            if (row < 0) return;
            int id = (int) serviceTableModel.getValueAt(row, 0);
            try {
                adminService.updateServiceStatus(id, "APPROVED");
                refreshData();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel svcWrap = new JPanel(new BorderLayout(6, 6));
        svcWrap.setOpaque(false);
        svcWrap.add(new JScrollPane(svcTable), BorderLayout.CENTER);
        svcWrap.add(approveBtn, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(txnTable), svcWrap);
        split.setDividerLocation(260);

        panel.add(top, BorderLayout.NORTH);
        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSettingsPanel() {
        JPanel panel = new JPanel(new BorderLayout(12, 12));
        panel.setOpaque(false);

        JPanel form = Theme.cardPanel();
        form.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
        JTextField keyField = new JTextField("max_transfer_limit", 16);
        JTextField valField = new JTextField("50000.00", 12);
        JButton saveBtn = Theme.primaryButton("Save Setting");
        form.add(new JLabel("Key:")); form.add(keyField);
        form.add(new JLabel("Value:")); form.add(valField);
        form.add(saveBtn);

        settingsTableModel = new DefaultTableModel(new String[]{"Setting Key", "Setting Value"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(settingsTableModel);
        table.setRowHeight(26);

        saveBtn.addActionListener(e -> {
            try {
                adminService.updateSetting(keyField.getText().trim(), valField.getText().trim());
                refreshData();
                JOptionPane.showMessageDialog(this, "Setting saved.", "Updated", JOptionPane.INFORMATION_MESSAGE);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void refreshData() {
        try {
            List<User> users = adminService.getAllUsers();
            List<Transaction> txns = adminService.getAllTransactions();
            List<ServiceRequest> services = adminService.getAllServiceRequests();
            Map<String, Double> volume = adminService.getVolumeByTransactionType();

            userTableModel.setRowCount(0);
            for (User u : users) {
                userTableModel.addRow(new Object[]{u.getUserId(), u.getFullName(), u.getEmail(), u.getUsername(), u.getRole()});
            }

            txnTableModel.setRowCount(0);
            for (Transaction t : txns) {
                txnTableModel.addRow(new Object[]{
                    t.getTxnId(), t.getAccountId(), t.getTxnType(),
                    String.format("%.2f", t.getAmount()), String.format("%.2f", t.getBalanceAfter()), t.getReferenceNote()
                });
            }

            serviceTableModel.setRowCount(0);
            for (ServiceRequest s : services) {
                serviceTableModel.addRow(new Object[]{
                    s.getServiceId(), s.getUserId(), s.getServiceType(), String.format("%.2f", s.getAmount()), s.getStatus()
                });
            }

            settingsTableModel.setRowCount(0);
            for (SystemSetting ss : adminService.getAllSettings().values()) {
                settingsTableModel.addRow(new Object[]{ss.getSettingKey(), ss.getSettingValue()});
            }

            kpiRow.removeAll();
            kpiRow.add(Theme.kpiCard("Total Users", String.valueOf(users.size()), Theme.PRIMARY));
            kpiRow.add(Theme.kpiCard("Total Transactions", String.valueOf(txns.size()), Theme.ACTION));
            kpiRow.add(Theme.kpiCard("Total Volume", String.format("%.2f",
                volume.values().stream().mapToDouble(Double::doubleValue).sum()), Theme.SUCCESS));
            kpiRow.revalidate();
            kpiRow.repaint();

            chartPanel.setData(volume);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load admin data: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Custom Swing bar chart rendering operational transaction volumes by type.
     */
    private static class MetricsChartPanel extends JPanel {
        private Map<String, Double> data = Map.of();

        MetricsChartPanel() {
            setBackground(Theme.CARD_BG);
            setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER_COLOR, 1),
                new EmptyBorder(16, 16, 16, 16)
            ));
        }

        void setData(Map<String, Double> data) {
            this.data = data;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (data == null || data.isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(Theme.PRIMARY);
            g2.setFont(Theme.SUBTITLE_FONT);
            g2.drawString("Transaction Volume by Type", 20, 32);

            double max = data.values().stream().mapToDouble(Double::doubleValue).max().orElse(1.0);
            if (max <= 0) max = 1.0;

            int chartTop = 55;
            int chartBottom = getHeight() - 50;
            int chartHeight = Math.max(40, chartBottom - chartTop);
            int barWidth = Math.max(50, (getWidth() - 120) / Math.max(1, data.size() * 2));
            int x = 60;
            Color[] colors = {Theme.SUCCESS, Theme.DANGER, Theme.ACTION, Theme.PRIMARY};
            int idx = 0;

            for (Map.Entry<String, Double> entry : data.entrySet()) {
                int barH = (int) ((entry.getValue() / max) * chartHeight);
                int y = chartBottom - barH;
                g2.setColor(colors[idx % colors.length]);
                g2.fillRoundRect(x, y, barWidth, barH, 8, 8);

                g2.setColor(Theme.PRIMARY);
                g2.setFont(Theme.BOLD_FONT);
                g2.drawString(String.format("%.0f", entry.getValue()), x, Math.max(chartTop - 4, y - 6));
                g2.drawString(entry.getKey(), x, chartBottom + 20);

                x += barWidth * 2;
                idx++;
            }
            g2.dispose();
        }
    }
}
