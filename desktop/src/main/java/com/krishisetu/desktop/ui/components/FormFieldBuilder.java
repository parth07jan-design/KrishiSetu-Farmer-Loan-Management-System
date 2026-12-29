package com.krishisetu.desktop.ui.components;

import com.krishisetu.desktop.ui.theme.Theme;
import javax.swing.*;
import java.awt.*;

public final class FormFieldBuilder {
    private FormFieldBuilder() {}

    public static JPanel field(String labelText, JComponent input) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(Theme.smallBold());
        lbl.setForeground(Theme.FOREST);
        p.add(lbl, BorderLayout.NORTH);
        p.add(input, BorderLayout.CENTER);
        return p;
    }

    public static JLabel sectionTitle(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.heading());
        l.setForeground(Theme.FOREST);
        return l;
    }

    public static JLabel pageHeader(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.title());
        l.setForeground(Theme.FOREST);
        return l;
    }
}
