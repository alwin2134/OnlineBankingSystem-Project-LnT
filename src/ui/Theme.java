package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Shared UI theme matching Review 1 aesthetics:
 * Banking blues with teal accent, consistent fonts, and layout-manager spacing.
 */
public final class Theme {
    public static final Color PRIMARY = new Color(0x0A, 0x25, 0x40);     // Deep Navy
    public static final Color ACTION = new Color(0x14, 0x58, 0xE5);      // Action Blue
    public static final Color SUCCESS = new Color(0x0D, 0x94, 0x88);     // Teal Accent
    public static final Color BACKGROUND = new Color(0xF0, 0xF4, 0xFA);  // Light Ice Blue
    public static final Color CARD_BG = Color.WHITE;
    public static final Color TEXT_MUTED = new Color(0x52, 0x60, 0x6D);
    public static final Color BORDER_COLOR = new Color(0xCB, 0xD5, 0xE1);
    public static final Color DANGER = new Color(0xDC, 0x26, 0x26);

    public static final Font TITLE_FONT = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font SUBTITLE_FONT = new Font("Segoe UI", Font.BOLD, 15);
    public static final Font BODY_FONT = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font BOLD_FONT = new Font("Segoe UI", Font.BOLD, 13);

    private Theme() {}

    public static JButton primaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setBackground(ACTION);
        btn.setForeground(Color.WHITE);
        btn.setFont(BOLD_FONT);
        btn.setFocusPainted(false);
        btn.setBorder(new EmptyBorder(10, 18, 10, 18));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JButton accentButton(String text) {
        JButton btn = primaryButton(text);
        btn.setBackground(SUCCESS);
        return btn;
    }

    public static JButton dangerButton(String text) {
        JButton btn = primaryButton(text);
        btn.setBackground(DANGER);
        return btn;
    }

    public static JPanel cardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_COLOR, 1),
            new EmptyBorder(16, 16, 16, 16)
        ));
        return panel;
    }

    public static JLabel kpiCard(String title, String value, Color accent) {
        JLabel label = new JLabel("<html><div style='color:#52606D;font-size:11px;'>" + title
            + "</div><div style='font-size:18px;font-weight:bold;margin-top:4px;'>" + value + "</div></html>");
        label.setOpaque(true);
        label.setBackground(CARD_BG);
        label.setForeground(PRIMARY);
        label.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(4, 1, 1, 1, accent),
            new EmptyBorder(12, 14, 12, 14)
        ));
        return label;
    }
}
