package com.krishisetu.desktop.ui.components;

import com.krishisetu.desktop.ui.theme.Theme;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;

public class StatusBadgeRenderer extends DefaultTableCellRenderer {
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        String text = value == null ? "" : value.toString().toUpperCase();
        JLabel label = new JLabel(text, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(6, 5, getWidth() - 12, getHeight() - 10, 14, 14);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        label.setFont(Theme.font(Font.BOLD, 11));
        label.setOpaque(false);

        switch (text) {
            case "APPROVED", "PAID", "VERIFIED", "ACTIVE", "TRUE", "YES" -> {
                label.setBackground(Theme.SUCCESS_BG);
                label.setForeground(Theme.SUCCESS_FG);
            }
            case "PENDING", "UNDER_REVIEW", "CREATED" -> {
                label.setBackground(Theme.WARNING_BG);
                label.setForeground(Theme.WARNING_FG);
            }
            case "REJECTED", "OVERDUE", "FAILED", "DEFAULTED", "FALSE", "NO" -> {
                label.setBackground(Theme.DANGER_BG);
                label.setForeground(Theme.DANGER_FG);
            }
            default -> {
                label.setBackground(Theme.INFO_BG);
                label.setForeground(Theme.INFO_FG);
            }
        }

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(true);
        wrapper.setBackground(isSelected ? Theme.SAGE : (row % 2 == 0 ? Theme.WHITE : Theme.CREAM));
        wrapper.add(label, BorderLayout.CENTER);
        return wrapper;
    }
}
