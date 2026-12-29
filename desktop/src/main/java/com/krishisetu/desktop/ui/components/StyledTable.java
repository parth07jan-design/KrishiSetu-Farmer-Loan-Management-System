package com.krishisetu.desktop.ui.components;

import com.krishisetu.desktop.ui.theme.Theme;
import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;
import java.awt.*;

public class StyledTable extends JTable {

    public StyledTable(TableModel model) {
        super(model);
        setRowHeight(36);
        setShowGrid(false);
        setIntercellSpacing(new Dimension(0, 0));
        setSelectionBackground(Theme.SAGE);
        setSelectionForeground(Theme.FOREST);
        setFillsViewportHeight(true);
        setBackground(Theme.WHITE);
        setFont(Theme.small());
        setAutoCreateRowSorter(true);

        JTableHeader header = getTableHeader();
        header.setBackground(Theme.FOREST);
        header.setForeground(Theme.WHITE);
        header.setFont(Theme.smallBold());
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setReorderingAllowed(false);

        setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                           boolean isSelected, boolean hasFocus,
                                                           int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? Theme.WHITE : Theme.CREAM);
                    c.setForeground(Theme.TEXT_PRIMARY);
                }
                return c;
            }
        });
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }
}
