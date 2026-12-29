package com.krishisetu.desktop.ui.components;

import com.krishisetu.desktop.ui.theme.Theme;
import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class BarChartPanel extends RoundedPanel {
    private String title;
    private Map<String, Double> data = new LinkedHashMap<>();

    public BarChartPanel(String title) {
        super(14, Theme.WHITE, Theme.BORDER);
        this.title = title;
        setPreferredSize(new Dimension(380, 260));
    }

    public void setTitle(String title) {
        this.title = title;
        repaint();
    }

    public void setData(Map<String, ? extends Number> newData) {
        this.data = new LinkedHashMap<>();
        if (newData != null) {
            newData.forEach((k, v) -> this.data.put(k, v != null ? v.doubleValue() : 0.0));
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

        int top = 54, bottom = 44, left = 48, right = 20;
        int w = getWidth() - left - right;
        int h = getHeight() - top - bottom;
        if (w <= 40 || h <= 40) { g2.dispose(); return; }

        if (data.isEmpty()) {
            g2.setColor(Theme.TEXT_MUTED);
            g2.setFont(Theme.body());
            g2.drawString("No data available yet", left + w / 2 - 65, top + h / 2);
            g2.dispose();
            return;
        }

        double max = data.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        if (max <= 0) max = 100;

        // Horizontal gridlines
        g2.setStroke(new BasicStroke(1f));
        g2.setFont(Theme.font(Font.PLAIN, 10));
        for (int i = 0; i <= 4; i++) {
            int y = top + h - (int) ((h * i) / 4.0);
            g2.setColor(Theme.CREAM_DARK);
            g2.drawLine(left, y, left + w, y);
            g2.setColor(Theme.TEXT_MUTED);
            String lbl = formatShort(max * i / 4.0);
            g2.drawString(lbl, 8, y + 4);
        }

        int count = data.size();
        int slot = w / count;
        int barW = Math.max(16, Math.min(48, slot - 18));
        int idx = 0;
        for (Map.Entry<String, Double> e : data.entrySet()) {
            double val = e.getValue();
            int barH = (int) ((val / max) * (h - 10));
            int x = left + idx * slot + (slot - barW) / 2;
            int y = top + h - barH;

            g2.setColor(idx == count - 1 ? Theme.FOREST : Theme.EMERALD_LIGHT);
            g2.fillRoundRect(x, y, barW, Math.max(barH, 3), 8, 8);

            g2.setColor(Theme.TEXT_PRIMARY);
            g2.setFont(Theme.font(Font.BOLD, 10));
            String valStr = formatShort(val);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(valStr, x + (barW - fm.stringWidth(valStr)) / 2, Math.max(top + 10, y - 5));

            g2.setColor(Theme.TEXT_MUTED);
            g2.setFont(Theme.font(Font.PLAIN, 11));
            String k = e.getKey();
            fm = g2.getFontMetrics();
            g2.drawString(k, x + (barW - fm.stringWidth(k)) / 2, top + h + 20);
            idx++;
        }
        g2.dispose();
    }

    private String formatShort(double v) {
        if (v >= 1_00_000) return String.format("%.1fL", v / 1_00_000.0);
        if (v >= 1000) return String.format("%.0fK", v / 1000.0);
        return String.format("%.0f", v);
    }
}
