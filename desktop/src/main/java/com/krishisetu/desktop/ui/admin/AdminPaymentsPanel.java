package com.krishisetu.desktop.ui.admin;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.Payment;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.dialogs.ReceiptDialog;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.ExportUtil;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class AdminPaymentsPanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Receipt No", "Farmer", "Loan Account", "EMI #", "Amount", "Method", "Reference / Order", "Status", "Paid At"}, 0);
    private final StyledTable table = new StyledTable(model);
    private List<Payment> payments = List.of();

    public AdminPaymentsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("nav.all_payments")), BorderLayout.WEST);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        StyledButton receiptBtn = new StyledButton(I18n.t("pay.view_receipt"), StyledButton.Variant.PRIMARY);
        receiptBtn.addActionListener(e -> {
            int r = table.getSelectedRow();
            if (r < 0) return;
            Payment p = payments.get(table.convertRowIndexToModel(r));
            new ReceiptDialog(SwingUtilities.getWindowAncestor(this), p).setVisible(true);
        });
        StyledButton csvBtn = new StyledButton(I18n.t("common.export_csv"), StyledButton.Variant.SECONDARY);
        csvBtn.addActionListener(e -> ExportUtil.exportTableToCsv(this, table, "All_Payments.csv"));
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.GHOST);
        refreshBtn.addActionListener(e -> refresh());
        btns.add(refreshBtn);
        btns.add(csvBtn);
        btns.add(receiptBtn);
        head.add(btns, BorderLayout.EAST);

        table.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer());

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
        new SwingWorker<List<Payment>, Void>() {
            @Override protected List<Payment> doInBackground() {
                return ApiClient.listAllPayments();
            }
            @Override protected void done() {
                try {
                    payments = get();
                    model.setRowCount(0);
                    for (Payment p : payments) {
                        String ref = p.razorpayPaymentId() != null ? p.razorpayPaymentId()
                                : (p.externalReference() != null ? p.externalReference() : p.razorpayOrderId());
                        model.addRow(new Object[]{
                                p.receiptNo(), p.farmerName(), p.loanAccountNo(), p.installmentNo(),
                                FormatUtil.inr(p.amount()), p.paymentMethod(),
                                FormatUtil.safe(ref), p.status(),
                                FormatUtil.dateTime(p.paidAt() != null ? p.paidAt() : p.createdAt())
                        });
                    }
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }
}
