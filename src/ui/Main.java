package ui;

import service.BankingService;

import javax.swing.*;

/**
 * Application entry point for the Online Banking System Swing GUI.
 */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing look and feel
        }
        SwingUtilities.invokeLater(() -> {
            BankingService service = new BankingService();
            new LoginFrame(service).setVisible(true);
        });
    }
}
