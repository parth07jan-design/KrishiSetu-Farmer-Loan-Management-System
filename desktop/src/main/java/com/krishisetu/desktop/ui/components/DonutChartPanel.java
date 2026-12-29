package com.krishisetu.desktop.ui.components;

import com.krishisetu.desktop.ui.theme.Theme;
import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class DonutChartPanel extends RoundedPanel {
    private static final Color[] PALETTE = {
            Theme.EMERALD, Theme.GOLD, new Color(0xB9, 0x1C, 0x1C),
            Theme.MINT, new Color(0x07, 0x59, 0x85)
    };

    private String title;
    private Map<String, Double> data = new LinkedHashMap<>();

    public DonutChartPanel(String title) {
        super(14, Theme.WHITE, Theme.BORDER);
        this.title = title;
        setPreferredSize(new Dimension(320, 260));
    }

    public void setTitle(String title) {
        this.title = title;
        repaint();
    }

    public void setData(Map<String, ? extends Number> newData) {
        this.data = new LinkedHashMap<>();
        if (newData != null) {
            newData.forEach((k, v) -> this.data.put(k, v != null ? Math.max(0, v.doubleValue()) : 0.0));
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(Theme.FOREST);
        g2.setFont(Theme.heading());
        g2.drawString(title, 20, 30);

        double total = data.values().stream().mapToDouble(Double::doubleValue).sum();
        int diameter = Math.min(getHeight() - 80, Math.min(165, getWidth() / 2));
        if (diameter < 70) { g2.dispose(); return; }
        int cx = 24;
        int cy = 48 + (getHeight() - 68 - diameter) / 2;

        if (total <= 0) {
            g2.setColor(Theme.CREAM_DARK);
            g2.fillOval(cx, cy, diameter, diameter);
            g2.setColor(Theme.WHITE);
            int inner = (int) (diameter * 0.56);
            g2.fillOval(cx + (diameter - inner) / 2, cy + (diameter - inner) / 2, inner, inner);
            g2.setColor(Theme.TEXT_MUTED);
            g2.setFont(Theme.small());
            String msg = "No Data";
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(msg, cx + (diameter - fm.stringWidth(msg)) / 2, cy + diameter / 2 + 4);
        } else {
            double start = 90.0;
            int idx = 0;
            for (Map.Entry<String, Double> e : data.entrySet()) {
                double sweep = (e.getValue() / total) * 360.0;
                if (sweep > 0) {
                    g2.setColor(PALETTE[idx % PALETTE.length]);
                    g2.fillArc(cx, cy, diameter, diameter, (int) Math.round(start), -(int) Math.ceil(sweep));
                    start -= sweep;
                }
                idx++;
            }
            int inner = (int) (diameter * 0.56);
            g2.setColor(Theme.WHITE);
            g2.fillOval(cx + (diameter - inner) / 2, cy + (diameter - inner) / 2, inner, inner);
        }

        // Legend
        int lx = cx + diameter + 24;
        int ly = cy + 20;
        int idx = 0;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            Color c = PALETTE[idx % PALETTE.length];
            g2.setColor(c);
            g2.fillRoundRect(lx, ly - 10, 12, 12, 4, 4);
            g2.setColor(Theme.TEXT_PRIMARY);
            g2.setFont(Theme.smallBold());
            double pct = total > 0 ? (e.getValue() / total) * 100.0 : 0;
            g2.drawString(e.getKey(), lx + 20, ly);
            g2.setColor(Theme.TEXT_MUTED);
            g2.setFont(Theme.font(Font.PLAIN, 11));
            g2.drawString(String.format("%.1f%%", pct), lx + 20, ly + 15);
            ly += 38;
            idx++;
        }
        g2.dispose();
    }
}
