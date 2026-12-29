package com.krishisetu.desktop.ui.theme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Crisp anti-aliased vector icons drawn via Graphics2D (no external image assets required).
 */
public final class Icons {

    private Icons() {}

    public static Icon leafLogo(int size, Color color) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setColor(color);
                Path2D leaf = new Path2D.Double();
                leaf.moveTo(size * 0.2, size * 0.82);
                leaf.curveTo(size * 0.12, size * 0.42, size * 0.45, size * 0.12, size * 0.86, size * 0.14);
                leaf.curveTo(size * 0.88, size * 0.54, size * 0.58, size * 0.88, size * 0.2, size * 0.82);
                leaf.closePath();
                g2.fill(leaf);

                g2.setColor(Theme.FOREST);
                g2.setStroke(new BasicStroke(Math.max(1.6f, size * 0.06f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine((int) (size * 0.24), (int) (size * 0.78), (int) (size * 0.72), (int) (size * 0.28));
                g2.drawLine((int) (size * 0.44), (int) (size * 0.58), (int) (size * 0.62), (int) (size * 0.58));
                g2.drawLine((int) (size * 0.52), (int) (size * 0.48), (int) (size * 0.52), (int) (size * 0.32));
                g2.dispose();
            }
        };
    }

    public static Icon navIcon(String kind, int size, Color color) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.translate(x, y);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int p = 2;
                int w = size - 4;
                switch (kind) {
                    case "dashboard" -> {
                        g2.draw(new RoundRectangle2D.Double(p, p, w * 0.44, w * 0.44, 3, 3));
                        g2.draw(new RoundRectangle2D.Double(p + w * 0.56, p, w * 0.44, w * 0.44, 3, 3));
                        g2.draw(new RoundRectangle2D.Double(p, p + w * 0.56, w * 0.44, w * 0.44, 3, 3));
                        g2.draw(new RoundRectangle2D.Double(p + w * 0.56, p + w * 0.56, w * 0.44, w * 0.44, 3, 3));
                    }
                    case "profile", "farmers" -> {
                        g2.draw(new Ellipse2D.Double(size * 0.3, p, size * 0.4, size * 0.38));
                        g2.drawArc(p + 1, (int) (size * 0.54), w - 2, (int) (size * 0.6), 0, 180);
                    }
                    case "apply", "applications" -> {
                        g2.draw(new RoundRectangle2D.Double(p + 1, p, w - 2, w, 3, 3));
                        g2.drawLine(p + 5, (int) (size * 0.38), size - p - 5, (int) (size * 0.38));
                        g2.drawLine(p + 5, (int) (size * 0.58), size - p - 5, (int) (size * 0.58));
                        g2.drawLine(p + 5, (int) (size * 0.76), size - p - 8, (int) (size * 0.76));
                    }
                    case "loans" -> {
                        g2.draw(new RoundRectangle2D.Double(p, size * 0.25, w, size * 0.56, 4, 4));
                        g2.drawLine(p, (int) (size * 0.46), p + w, (int) (size * 0.46));
                        g2.fill(new Ellipse2D.Double(size * 0.65, size * 0.58, 3, 3));
                    }
                    case "payments" -> {
                        g2.draw(new Ellipse2D.Double(p, p, w, w));
                        g2.setFont(Theme.font(Font.BOLD, Math.max(10, (int) (size * 0.58))));
                        FontMetrics fm = g2.getFontMetrics();
                        String s = "₹";
                        g2.drawString(s, (size - fm.stringWidth(s)) / 2, (size + fm.getAscent() - fm.getDescent()) / 2);
                    }
                    case "calc" -> {
                        g2.draw(new RoundRectangle2D.Double(p + 1, p, w - 2, w, 3, 3));
                        g2.drawLine(p + 4, (int) (size * 0.32), size - p - 4, (int) (size * 0.32));
                        g2.fillRect(p + 4, (int) (size * 0.48), 3, 3);
                        g2.fillRect(size / 2 - 1, (int) (size * 0.48), 3, 3);
                        g2.fillRect(p + 4, (int) (size * 0.68), 3, 3);
                        g2.fillRect(size / 2 - 1, (int) (size * 0.68), 3, 3);
                    }
                    case "bell" -> {
                        g2.drawArc((int) (size * 0.22), p + 1, (int) (size * 0.56), (int) (size * 0.55), 0, 180);
                        g2.drawLine((int) (size * 0.22), (int) (size * 0.36), (int) (size * 0.16), (int) (size * 0.72));
                        g2.drawLine((int) (size * 0.78), (int) (size * 0.36), (int) (size * 0.84), (int) (size * 0.72));
                        g2.drawLine((int) (size * 0.14), (int) (size * 0.72), (int) (size * 0.86), (int) (size * 0.72));
                        g2.drawArc((int) (size * 0.4), (int) (size * 0.72), (int) (size * 0.2), (int) (size * 0.16), 180, 180);
                    }
                    case "overdue" -> {
                        Path2D tri = new Path2D.Double();
                        tri.moveTo(size / 2.0, p);
                        tri.lineTo(size - p, size - p);
                        tri.lineTo(p, size - p);
                        tri.closePath();
                        g2.draw(tri);
                        g2.drawLine(size / 2, (int) (size * 0.38), size / 2, (int) (size * 0.64));
                        g2.fillOval(size / 2 - 1, (int) (size * 0.72), 3, 3);
                    }
                    case "reports" -> {
                        g2.drawLine(p, size - p, size - p, size - p);
                        g2.drawRect(p + 2, (int) (size * 0.52), 3, (int) (size * 0.35));
                        g2.drawRect(size / 2 - 1, (int) (size * 0.28), 3, (int) (size * 0.59));
                        g2.drawRect(size - p - 5, (int) (size * 0.4), 3, (int) (size * 0.47));
                    }
                    default -> {
                        g2.draw(new Ellipse2D.Double(p + 3, p + 3, w - 6, w - 6));
                        g2.draw(new Ellipse2D.Double(p, p, w, w));
                    }
                }
                g2.dispose();
            }
        };
    }
}
