package com.krishisetu.desktop.ui.admin;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.AuditLogItem;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AdminSettingsPanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final JCheckBox remindersEnabled = new JCheckBox("Enable automated EMI reminders");
    private final JCheckBox emailEnabled = new JCheckBox("Enable SMTP email reminders (when configured)");
    private final JTextField daysBeforeField = new JTextField("3");
    private final JTextField lateFeeField = new JTextField("1.0");
    private final JTextField cronField = new JTextField("0 0 8 * * *");
    private final DefaultTableModel logModel = new DefaultTableModel(
            new String[]{"Time", "Actor", "Action", "Entity", "Details"}, 0);
    private final StyledTable logTable = new StyledTable(logModel);

    public AdminSettingsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("nav.settings")), BorderLayout.WEST);
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.SECONDARY);
        refreshBtn.addActionListener(e -> refresh());
        head.add(refreshBtn, BorderLayout.EAST);

        RoundedPanel cfgCard = new RoundedPanel();
        cfgCard.setLayout(new BorderLayout(0, 12));
        cfgCard.setBorder(new EmptyBorder(18, 20, 18, 20));
        cfgCard.add(FormFieldBuilder.sectionTitle("Reminder Schedule & Policy Settings"), BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(3, 2, 14, 10));
        form.setOpaque(false);
        remindersEnabled.setOpaque(false);
        emailEnabled.setOpaque(false);
        form.add(remindersEnabled);
        form.add(emailEnabled);
        form.add(FormFieldBuilder.field("Days Before Due Date", daysBeforeField));
        form.add(FormFieldBuilder.field("Late Fee (% monthly indicative)", lateFeeField));
        form.add(FormFieldBuilder.field("Default Cron Schedule", cronField));
        cfgCard.add(form, BorderLayout.CENTER);

        JPanel saveRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        saveRow.setOpaque(false);
        StyledButton runNowBtn = new StyledButton("Run Reminder Job Now", StyledButton.Variant.GOLD);
        runNowBtn.addActionListener(e -> {
            try {
                var r = ApiClient.runRemindersNow();
                banner.showSuccess("Reminders executed: overdue=" + r.markedOverdueCount()
                        + ", dueSoon=" + r.dueSoonRemindersSent() + ", overdueAlerts=" + r.overdueRemindersSent());
                refresh();
            } catch (Exception ex) {
                banner.showError(ex.getMessage());
            }
        });
        StyledButton saveBtn = new StyledButton(I18n.t("common.save"), StyledButton.Variant.PRIMARY);
        saveBtn.addActionListener(e -> saveSettings());
        saveRow.add(runNowBtn);
        saveRow.add(saveBtn);
        cfgCard.add(saveRow, BorderLayout.SOUTH);

        JPanel logsPanel = new JPanel(new BorderLayout(0, 8));
        logsPanel.setOpaque(false);
        logsPanel.add(FormFieldBuilder.sectionTitle("Security & Activity Audit Logs"), BorderLayout.NORTH);
        logTable.getColumnModel().getColumn(4).setPreferredWidth(360);
        logsPanel.add(new JScrollPane(logTable), BorderLayout.CENTER);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);
        top.add(Box.createVerticalStrut(10));
        top.add(cfgCard);

        add(top, BorderLayout.NORTH);
        add(logsPanel, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        banner.clear();
        new SwingWorker<Void, Void>() {
            Map<String, String> settings;
            List<AuditLogItem> logs;
            @Override protected Void doInBackground() {
                settings = ApiClient.getSettings();
                logs = ApiClient.getAuditLogs();
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    remindersEnabled.setSelected(Boolean.parseBoolean(settings.getOrDefault("reminders.enabled", "true")));
                    emailEnabled.setSelected(Boolean.parseBoolean(settings.getOrDefault("reminders.email_enabled", "true")));
                    daysBeforeField.setText(settings.getOrDefault("reminders.days_before_due", "3"));
                    lateFeeField.setText(settings.getOrDefault("loans.late_fee_percent_monthly", "1.0"));
                    cronField.setText(settings.getOrDefault("reminders.cron", "0 0 8 * * *"));

                    logModel.setRowCount(0);
                    for (AuditLogItem a : logs) {
                        logModel.addRow(new Object[]{
                                FormatUtil.dateTime(a.createdAt()), FormatUtil.safe(a.actorEmail()),
                                a.action(), a.entityType() + (a.entityId() != null ? " #" + a.entityId() : ""),
                                a.details()
                        });
                    }
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void saveSettings() {
        try {
            Map<String, String> map = new LinkedHashMap<>();
            map.put("reminders.enabled", String.valueOf(remindersEnabled.isSelected()));
            map.put("reminders.email_enabled", String.valueOf(emailEnabled.isSelected()));
            map.put("reminders.days_before_due", String.valueOf(Math.max(0, Integer.parseInt(daysBeforeField.getText().trim()))));
            map.put("loans.late_fee_percent_monthly", lateFeeField.getText().trim());
            map.put("reminders.cron", cronField.getText().trim());
            ApiClient.updateSettings(map);
            banner.showSuccess("Reminder settings saved successfully.");
        } catch (Exception ex) {
            banner.showError(ex.getMessage());
        }
    }
}
