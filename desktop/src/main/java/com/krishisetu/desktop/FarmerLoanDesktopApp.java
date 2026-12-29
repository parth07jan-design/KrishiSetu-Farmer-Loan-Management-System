package com.krishisetu.desktop;

import com.krishisetu.desktop.config.DesktopConfig;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.ui.MainFrame;
import com.krishisetu.desktop.ui.theme.Theme;

import javax.swing.*;

public class FarmerLoanDesktopApp {

    public static void main(String[] args) {
        System.setProperty("awt.useSystemAAFontSettings", "on");
        System.setProperty("swing.aatext", "true");
        I18n.setLanguage(DesktopConfig.getDefaultLanguage());

        SwingUtilities.invokeLater(() -> {
            Theme.applyGlobalLookAndFeel();
            MainFrame frame = new MainFrame();
            frame.setTitle(DesktopConfig.getAppName());
            frame.setVisible(true);
        });
    }
}
