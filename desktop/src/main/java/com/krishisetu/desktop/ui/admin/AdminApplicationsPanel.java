package com.krishisetu.desktop.ui.admin;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.LoanApplication;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.dialogs.ApprovalDialog;
import com.krishisetu.desktop.ui.dialogs.LoanDetailsDialog;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class AdminApplicationsPanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final JComboBox<String> filterCombo = new JComboBox<>(new String[]{"PENDING", "ALL", "APPROVED", "REJECTED"});
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"App No", "Farmer", "Phone", "Loan Type", "Requested", "Tenure", "Rate", "Docs", "Status", "Applied"}, 0);
    private final StyledTable table = new StyledTable(model);
    private List<LoanApplication> apps = List.of();

    public AdminApplicationsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("nav.applications")), BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);
        right.add(new JLabel(I18n.t("common.filter") + ":"));
        filterCombo.addActionListener(e -> refresh());
        right.add(filterCombo);
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.SECONDARY);
        refreshBtn.addActionListener(e -> refresh());
        right.add(refreshBtn);
        head.add(right, BorderLayout.EAST);

        table.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        StyledButton detailsBtn = new StyledButton("View Details & Documents", StyledButton.Variant.SECONDARY);
        detailsBtn.addActionListener(e -> {
            LoanApplication a = selected();
            if (a != null) new LoanDetailsDialog(SwingUtilities.getWindowAncestor(this), a.id(), false).setVisible(true);
        });
        StyledButton approveBtn = new StyledButton("Approve & Generate EMIs", StyledButton.Variant.PRIMARY);
        approveBtn.addActionListener(e -> decide(true));
        StyledButton rejectBtn = new StyledButton("Reject Application", StyledButton.Variant.DANGER);
        rejectBtn.addActionListener(e -> decide(false));
        actions.add(detailsBtn);
        actions.add(approveBtn);
        actions.add(rejectBtn);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
        refresh();
    }

    public void refresh() {
        String filter = String.valueOf(filterCombo.getSelectedItem());
        banner.clear();
        new SwingWorker<List<LoanApplication>, Void>() {
            @Override protected List<LoanApplication> doInBackground() {
                return ApiClient.listAdminApplications(filter);
            }
            @Override protected void done() {
                try {
                    apps = get();
                    model.setRowCount(0);
                    for (LoanApplication a : apps) {
                        model.addRow(new Object[]{
                                a.applicationNo(), a.farmerName(), a.farmerPhone(),
                                FormatUtil.loanTypeLabel(a.loanType()), FormatUtil.inr(a.requestedAmount()),
                                a.tenureMonths() + " mo", a.interestRate() + "%",
                                a.documentCount(), a.status(), FormatUtil.dateTime(a.createdAt())
                        });
                    }
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void decide(boolean approve) {
        LoanApplication a = selected();
        if (a == null) { banner.showWarning("Please select an application first."); return; }
        if (!"PENDING".equals(a.status()) && !"UNDER_REVIEW".equals(a.status())) {
            banner.showWarning("This application has already been processed (" + a.status() + ").");
            return;
        }
        ApprovalDialog dlg = new ApprovalDialog(SwingUtilities.getWindowAncestor(this), a, approve);
        dlg.setVisible(true);
        if (dlg.isConfirmed()) {
            banner.showSuccess(approve
                    ? "Application " + a.applicationNo() + " approved and EMI schedule generated!"
                    : "Application " + a.applicationNo() + " rejected with remarks.");
            refresh();
        }
    }

    private LoanApplication selected() {
        int r = table.getSelectedRow();
        if (r < 0) return null;
        return apps.get(table.convertRowIndexToModel(r));
    }
}
