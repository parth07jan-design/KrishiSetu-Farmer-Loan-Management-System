package com.krishisetu.desktop.ui.components;

import com.krishisetu.desktop.ui.theme.Theme;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ToastBanner extends RoundedPanel {
    private final JLabel msgLabel = new JLabel();

    public ToastBanner() {
        super(10, Theme.INFO_BG, Theme.INFO_FG);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 14, 10, 14));
        msgLabel.setFont(Theme.smallBold());
        add(msgLabel, BorderLayout.CENTER);
        setVisible(false);
    }

    public void showSuccess(String msg) {
        setCardColors(Theme.SUCCESS_BG, Theme.EMERALD);
        msgLabel.setForeground(Theme.SUCCESS_FG);
        msgLabel.setText(msg);
        setVisible(true);
    }

    public void showWarning(String msg) {
        setCardColors(Theme.WARNING_BG, Theme.WARNING_FG);
        msgLabel.setForeground(Theme.WARNING_FG);
        msgLabel.setText(msg);
        setVisible(true);
    }

    public void showError(String msg) {
        setCardColors(Theme.DANGER_BG, Theme.DANGER_FG);
        msgLabel.setForeground(Theme.DANGER_FG);
        msgLabel.setText(msg);
        setVisible(true);
    }

    public void clear() {
        setVisible(false);
        msgLabel.setText("");
    }
}
