package com.krishisetu.desktop.ui.admin;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.EmiScheduleItem;
import com.krishisetu.desktop.model.ApiModels.ReminderRunResult;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.ExportUtil;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class AdminOverduePanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Loan Account", "Farmer", "Phone", "EMI #", "Due Date", "Days Overdue", "EMI", "Late Fee", "Total Due", "Status"}, 0);
    private final StyledTable table = new StyledTable(model);
    private List<EmiScheduleItem> overdue = List.of();

    public AdminOverduePanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("nav.overdue")), BorderLayout.WEST);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        StyledButton runJobBtn = new StyledButton("Run Reminder Check Now", StyledButton.Variant.GOLD);
        runJobBtn.addActionListener(e -> runReminderJob());
        StyledButton remindOneBtn = new StyledButton("Send Reminder to Selected", StyledButton.Variant.PRIMARY);
        remindOneBtn.addActionListener(e -> sendSelectedReminder());
        StyledButton csvBtn = new StyledButton(I18n.t("common.export_csv"), StyledButton.Variant.SECONDARY);
        csvBtn.addActionListener(e -> ExportUtil.exportTableToCsv(this, table, "Overdue_EMIs.csv"));
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.GHOST);
        refreshBtn.addActionListener(e -> refresh());
        btns.add(refreshBtn);
        btns.add(csvBtn);
        btns.add(remindOneBtn);
        btns.add(runJobBtn);
        head.add(btns, BorderLayout.EAST);

        table.getColumnModel().getColumn(9).setCellRenderer(new StatusBadgeRenderer());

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
        banner.clear();
        new SwingWorker<List<EmiScheduleItem>, Void>() {
            @Override protected List<EmiScheduleItem> doInBackground() {
                return ApiClient.listOverdueEmis();
            }
            @Override protected void done() {
                try {
                    overdue = get();
                    model.setRowCount(0);
                    for (EmiScheduleItem e : overdue) {
                        model.addRow(new Object[]{
                                e.loanAccountNo(), e.farmerName(), e.farmerPhone(),
                                e.installmentNo(), FormatUtil.date(e.dueDate()),
                                e.daysOverdue() + " days", FormatUtil.inr(e.emiAmount()),
                                FormatUtil.inr(e.lateFee()), FormatUtil.inr(e.totalPayable()),
                                e.status()
                        });
                    }
                    if (overdue.isEmpty()) banner.showSuccess("Great news — no overdue EMIs found!");
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void sendSelectedReminder() {
        int r = table.getSelectedRow();
        if (r < 0) { banner.showWarning("Select an overdue EMI first."); return; }
        EmiScheduleItem e = overdue.get(table.convertRowIndexToModel(r));
        try {
            ApiClient.sendManualReminder(e.id());
            banner.showSuccess("Reminder dispatched to " + e.farmerName() + " (" + e.farmerEmail() + ").");
        } catch (Exception ex) {
            banner.showError(ex.getMessage());
        }
    }

    private void runReminderJob() {
        try {
            ReminderRunResult res = ApiClient.runRemindersNow();
            banner.showSuccess("Reminder scan done: " + res.markedOverdueCount() + " newly marked overdue, "
                    + res.dueSoonRemindersSent() + " due-soon alerts, " + res.overdueRemindersSent() + " overdue alerts.");
            refresh();
        } catch (Exception ex) {
            banner.showError(ex.getMessage());
        }
    }
}
