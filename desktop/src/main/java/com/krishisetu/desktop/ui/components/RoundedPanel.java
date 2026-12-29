package com.krishisetu.desktop.ui.components;

import com.krishisetu.desktop.ui.theme.Theme;
import javax.swing.*;
import java.awt.*;

public class RoundedPanel extends JPanel {
    private final int arc;
    private Color bgColor;
    private Color borderColor;

    public RoundedPanel(int arc, Color bgColor, Color borderColor) {
        this.arc = arc;
        this.bgColor = bgColor;
        this.borderColor = borderColor;
        setOpaque(false);
    }

    public RoundedPanel() {
        this(14, Theme.WHITE, Theme.BORDER);
    }

    public void setCardColors(Color bg, Color border) {
        this.bgColor = bg;
        this.borderColor = border;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(bgColor);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        if (borderColor != null) {
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
