package com.krishisetu.desktop.ui.theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class Theme {

    // Forest Green, Emerald Green, White & Warm Cream agricultural fintech palette
    public static final Color FOREST = new Color(0x1B, 0x43, 0x32);
    public static final Color FOREST_DARK = new Color(0x13, 0x30, 0x24);
    public static final Color EMERALD = new Color(0x2D, 0x6A, 0x4F);
    public static final Color EMERALD_LIGHT = new Color(0x40, 0x91, 0x6C);
    public static final Color MINT = new Color(0x52, 0xB7, 0x88);
    public static final Color SAGE = new Color(0xD8, 0xF3, 0xDC);
    public static final Color CREAM = new Color(0xFA, 0xF8, 0xF2);
    public static final Color CREAM_DARK = new Color(0xF0, 0xEB, 0xDF);
    public static final Color WHITE = Color.WHITE;
    public static final Color BORDER = new Color(0xE1, 0xDC, 0xD0);
    public static final Color TEXT_PRIMARY = new Color(0x1B, 0x2A, 0x24);
    public static final Color TEXT_MUTED = new Color(0x5A, 0x6B, 0x63);
    public static final Color GOLD = new Color(0xD4, 0x9A, 0x1A);

    // Semantic status colors
    public static final Color SUCCESS_BG = new Color(0xD8, 0xF3, 0xDC);
    public static final Color SUCCESS_FG = new Color(0x1B, 0x43, 0x32);
    public static final Color WARNING_BG = new Color(0xFE, 0xF3, 0xC7);
    public static final Color WARNING_FG = new Color(0x92, 0x40, 0x0E);
    public static final Color DANGER_BG = new Color(0xFD, 0xE8, 0xE8);
    public static final Color DANGER_FG = new Color(0x9B, 0x1C, 0x1C);
    public static final Color INFO_BG = new Color(0xE0, 0xF2, 0xFE);
    public static final Color INFO_FG = new Color(0x07, 0x59, 0x85);

    private static final String FONT_NAME = detectBestFont();

    private Theme() {}

    private static String detectBestFont() {
        String[] preferred = {"Nirmala UI", "Segoe UI", "Noto Sans Devanagari", "Dialog"};
        GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
        var available = java.util.Set.of(ge.getAvailableFontFamilyNames());
        for (String f : preferred) {
            if (available.contains(f)) return f;
        }
        return Font.SANS_SERIF;
    }

    public static Font font(int style, int size) {
        return new Font(FONT_NAME, style, size);
    }

    public static Font title() { return font(Font.BOLD, 24); }
    public static Font subtitle() { return font(Font.PLAIN, 14); }
    public static Font heading() { return font(Font.BOLD, 17); }
    public static Font body() { return font(Font.PLAIN, 14); }
    public static Font bodyBold() { return font(Font.BOLD, 14); }
    public static Font small() { return font(Font.PLAIN, 12); }
    public static Font smallBold() { return font(Font.BOLD, 12); }
    public static Font kpiValue() { return font(Font.BOLD, 26); }

    public static void applyGlobalLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {}

        UIManager.put("Panel.background", CREAM);
        UIManager.put("OptionPane.background", WHITE);
        UIManager.put("OptionPane.messageForeground", TEXT_PRIMARY);
        UIManager.put("OptionPane.messageFont", body());
        UIManager.put("Button.font", bodyBold());
        UIManager.put("Label.font", body());
        UIManager.put("TextField.font", body());
        UIManager.put("PasswordField.font", body());
        UIManager.put("TextArea.font", body());
        UIManager.put("ComboBox.font", body());
        UIManager.put("Table.font", small());
        UIManager.put("TableHeader.font", smallBold());
        UIManager.put("TabbedPane.font", bodyBold());
        UIManager.put("TabbedPane.selected", WHITE);
        UIManager.put("TabbedPane.background", CREAM_DARK);
        UIManager.put("TabbedPane.foreground", FOREST);
        UIManager.put("ScrollPane.border", BorderFactory.createLineBorder(BORDER));
        UIManager.put("TextField.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                new EmptyBorder(8, 10, 8, 10)));
        UIManager.put("PasswordField.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                new EmptyBorder(8, 10, 8, 10)));
    }
}
