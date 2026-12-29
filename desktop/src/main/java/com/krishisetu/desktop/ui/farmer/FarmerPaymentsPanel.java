package com.krishisetu.desktop.ui.farmer;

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

public class FarmerPaymentsPanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Receipt No", "Loan Account", "EMI #", "Amount", "Method", "Reference / Order", "Status", "Paid At"}, 0);
    private final StyledTable table = new StyledTable(model);
    private List<Payment> payments = List.of();

    public FarmerPaymentsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("pay.title")), BorderLayout.WEST);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        StyledButton receiptBtn = new StyledButton(I18n.t("pay.view_receipt"), StyledButton.Variant.PRIMARY);
        receiptBtn.addActionListener(e -> openReceipt());
        StyledButton csvBtn = new StyledButton(I18n.t("common.export_csv"), StyledButton.Variant.SECONDARY);
        csvBtn.addActionListener(e -> ExportUtil.exportTableToCsv(this, table, "My_Payments.csv"));
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.GHOST);
        refreshBtn.addActionListener(e -> refresh());
        btns.add(refreshBtn);
        btns.add(csvBtn);
        btns.add(receiptBtn);
        head.add(btns, BorderLayout.EAST);

        table.getColumnModel().getColumn(6).setCellRenderer(new StatusBadgeRenderer());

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
                return ApiClient.getMyPayments();
            }
            @Override protected void done() {
                try {
                    payments = get();
                    model.setRowCount(0);
                    for (Payment p : payments) {
                        String ref = p.razorpayPaymentId() != null ? p.razorpayPaymentId()
                                : (p.externalReference() != null ? p.externalReference() : p.razorpayOrderId());
                        model.addRow(new Object[]{
                                p.receiptNo(), p.loanAccountNo(), p.installmentNo(),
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

    private void openReceipt() {
        int r = table.getSelectedRow();
        if (r < 0) {
            banner.showWarning("Please select a payment to view its receipt.");
            return;
        }
        Payment p = payments.get(table.convertRowIndexToModel(r));
        new ReceiptDialog(SwingUtilities.getWindowAncestor(this), p).setVisible(true);
    }
}
