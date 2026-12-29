package com.krishisetu.desktop.ui.admin;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.FarmerListItem;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.dialogs.FarmerDetailDialog;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.ExportUtil;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class AdminFarmersPanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final JTextField searchField = new JTextField(20);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"ID", "Full Name", "Email", "Phone", "Village", "District", "Land (Ac)", "Crop", "Apps", "Active Loans", "Active"}, 0);
    private final StyledTable table = new StyledTable(model);
    private List<FarmerListItem> farmers = List.of();

    public AdminFarmersPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout(10, 0));
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("nav.farmers")), BorderLayout.WEST);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        controls.add(searchField);
        StyledButton searchBtn = new StyledButton(I18n.t("common.search"), StyledButton.Variant.PRIMARY);
        searchBtn.addActionListener(e -> refresh());
        searchField.addActionListener(e -> refresh());
        StyledButton viewBtn = new StyledButton("View Profile", StyledButton.Variant.SECONDARY);
        viewBtn.addActionListener(e -> viewSelected());
        StyledButton csvBtn = new StyledButton(I18n.t("common.export_csv"), StyledButton.Variant.GHOST);
        csvBtn.addActionListener(e -> ExportUtil.exportTableToCsv(this, table, "Farmers.csv"));
        controls.add(searchBtn);
        controls.add(viewBtn);
        controls.add(csvBtn);
        head.add(controls, BorderLayout.EAST);

        table.getColumnModel().getColumn(10).setCellRenderer(new StatusBadgeRenderer());

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        String q = searchField.getText().trim();
        banner.clear();
        new SwingWorker<List<FarmerListItem>, Void>() {
            @Override protected List<FarmerListItem> doInBackground() {
                return ApiClient.listFarmers(q);
            }
            @Override protected void done() {
                try {
                    farmers = get();
                    model.setRowCount(0);
                    for (FarmerListItem f : farmers) {
                        model.addRow(new Object[]{
                                f.userId(), f.fullName(), f.email(), f.phone(),
                                FormatUtil.safe(f.village()), FormatUtil.safe(f.district()),
                                f.landAreaAcres() != null ? f.landAreaAcres() : "—",
                                FormatUtil.safe(f.primaryCrop()), f.totalApplications(), f.activeLoans(),
                                f.active() ? "YES" : "NO"
                        });
                    }
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void viewSelected() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        FarmerListItem f = farmers.get(table.convertRowIndexToModel(r));
        new FarmerDetailDialog(SwingUtilities.getWindowAncestor(this), f.userId(), f.fullName()).setVisible(true);
    }
}
