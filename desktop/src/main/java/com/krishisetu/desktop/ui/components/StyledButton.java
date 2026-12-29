package com.krishisetu.desktop.ui.components;

import com.krishisetu.desktop.ui.theme.Theme;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class StyledButton extends JButton {

    public enum Variant { PRIMARY, SECONDARY, DANGER, GOLD, GHOST }

    private Color baseBg;
    private Color hoverBg;
    private Color fg;
    private Color border;
    private boolean hovered = false;

    public StyledButton(String text, Variant variant) {
        super(text);
        setVariant(variant);
        setFont(Theme.bodyBold());
        setFocusPainted(false);
        setContentAreaFilled(false);
        setOpaque(false);
        setBorderPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setBorder(new EmptyBorder(10, 18, 10, 18));

        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hovered = false; repaint(); }
        });
    }

    public StyledButton(String text) {
        this(text, Variant.PRIMARY);
    }

    public void setVariant(Variant v) {
        switch (v) {
            case PRIMARY -> { baseBg = Theme.EMERALD; hoverBg = Theme.FOREST; fg = Theme.WHITE; border = null; }
            case SECONDARY -> { baseBg = Theme.WHITE; hoverBg = Theme.SAGE; fg = Theme.FOREST; border = Theme.EMERALD; }
            case DANGER -> { baseBg = new Color(0xB9, 0x1C, 0x1C); hoverBg = new Color(0x99, 0x1B, 0x1B); fg = Theme.WHITE; border = null; }
            case GOLD -> { baseBg = Theme.GOLD; hoverBg = new Color(0xB4, 0x80, 0x10); fg = Theme.WHITE; border = null; }
            case GHOST -> { baseBg = new Color(0, 0, 0, 0); hoverBg = Theme.CREAM_DARK; fg = Theme.FOREST; border = null; }
        }
        setForeground(fg);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Color fill = !isEnabled() ? new Color(0xCC, 0xCC, 0xCC) : (hovered ? hoverBg : baseBg);
        if (fill.getAlpha() > 0) {
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        }
        if (border != null) {
            g2.setColor(border);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        }
        g2.dispose();
        super.paintComponent(g);
    }
}
