package com.krishisetu.desktop.ui.components;

import com.krishisetu.desktop.ui.theme.Icons;
import com.krishisetu.desktop.ui.theme.Theme;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class KpiCard extends RoundedPanel {
    private final JLabel titleLabel = new JLabel();
    private final JLabel valueLabel = new JLabel("—");
    private final JLabel subtitleLabel = new JLabel();
    private final Color accent;

    public KpiCard(String title, String value, String subtitle, String iconKind, Color accent) {
        super(14, Theme.WHITE, Theme.BORDER);
        this.accent = accent;
        setLayout(new BorderLayout(10, 6));
        setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        titleLabel.setText(title);
        titleLabel.setFont(Theme.smallBold());
        titleLabel.setForeground(Theme.TEXT_MUTED);

        JLabel iconBadge = new JLabel(Icons.navIcon(iconKind, 18, accent));
        iconBadge.setOpaque(true);
        iconBadge.setBackground(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 28));
        iconBadge.setHorizontalAlignment(SwingConstants.CENTER);
        iconBadge.setPreferredSize(new Dimension(34, 34));

        top.add(titleLabel, BorderLayout.CENTER);
        top.add(iconBadge, BorderLayout.EAST);

        valueLabel.setText(value);
        valueLabel.setFont(Theme.kpiValue());
        valueLabel.setForeground(Theme.FOREST);

        subtitleLabel.setText(subtitle);
        subtitleLabel.setFont(Theme.small());
        subtitleLabel.setForeground(Theme.TEXT_MUTED);

        add(top, BorderLayout.NORTH);
        add(valueLabel, BorderLayout.CENTER);
        add(subtitleLabel, BorderLayout.SOUTH);
    }

    public void updateData(String title, String value, String subtitle) {
        titleLabel.setText(title);
        valueLabel.setText(value);
        subtitleLabel.setText(subtitle);
    }

    public void setValue(String value, String subtitle) {
        valueLabel.setText(value);
        if (subtitle != null) subtitleLabel.setText(subtitle);
    }

    public String getValue() {
        return valueLabel.getText();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(accent);
        g2.fillRoundRect(16, getHeight() - 4, getWidth() - 32, 3, 3, 3);
        g2.dispose();
    }
}
