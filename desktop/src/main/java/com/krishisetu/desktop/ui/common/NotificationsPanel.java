package com.krishisetu.desktop.ui.common;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.NotificationItem;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class NotificationsPanel extends JPanel {

    private final Runnable onCountChanged;
    private final ToastBanner banner = new ToastBanner();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Read", "Type", "Title", "Message", "Email Sent", "Date"}, 0);
    private final StyledTable table = new StyledTable(model);
    private List<NotificationItem> items = List.of();

    public NotificationsPanel(Runnable onCountChanged) {
        this.onCountChanged = onCountChanged;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("notif.title")), BorderLayout.WEST);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        StyledButton readBtn = new StyledButton(I18n.t("notif.mark_read"), StyledButton.Variant.SECONDARY);
        readBtn.addActionListener(e -> markSelected());
        StyledButton allBtn = new StyledButton(I18n.t("notif.mark_all"), StyledButton.Variant.PRIMARY);
        allBtn.addActionListener(e -> markAll());
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.GHOST);
        refreshBtn.addActionListener(e -> refresh());
        btns.add(refreshBtn);
        btns.add(readBtn);
        btns.add(allBtn);
        head.add(btns, BorderLayout.EAST);

        table.getColumnModel().getColumn(0).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(3).setPreferredWidth(340);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(10));
        top.add(banner);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        banner.clear();
        new SwingWorker<List<NotificationItem>, Void>() {
            @Override protected List<NotificationItem> doInBackground() {
                return ApiClient.getNotifications();
            }
            @Override protected void done() {
                try {
                    items = get();
                    model.setRowCount(0);
                    for (NotificationItem n : items) {
                        model.addRow(new Object[]{
                                n.read() ? "YES" : "NO",
                                n.type().replace('_', ' '),
                                n.title(),
                                n.message(),
                                n.emailSent() ? "YES" : "NO",
                                FormatUtil.dateTime(n.createdAt())
                        });
                    }
                    if (onCountChanged != null) onCountChanged.run();
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void markSelected() {
        int r = table.getSelectedRow();
        if (r < 0) return;
        NotificationItem n = items.get(table.convertRowIndexToModel(r));
        try {
            ApiClient.markNotificationRead(n.id());
            banner.showSuccess("Notification marked as read.");
            refresh();
        } catch (Exception ex) {
            banner.showError(ex.getMessage());
        }
    }

    private void markAll() {
        try {
            ApiClient.markAllNotificationsRead();
            banner.showSuccess("All notifications marked as read.");
            refresh();
        } catch (Exception ex) {
            banner.showError(ex.getMessage());
        }
    }
}
