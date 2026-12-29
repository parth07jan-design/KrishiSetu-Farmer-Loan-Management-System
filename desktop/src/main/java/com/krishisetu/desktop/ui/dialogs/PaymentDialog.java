package com.krishisetu.desktop.ui.dialogs;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.model.ApiModels.EmiScheduleItem;
import com.krishisetu.desktop.model.ApiModels.Payment;
import com.krishisetu.desktop.model.ApiModels.RazorpayConfig;
import com.krishisetu.desktop.model.ApiModels.RazorpayOrder;
import com.krishisetu.desktop.ui.components.RoundedPanel;
import com.krishisetu.desktop.ui.components.StyledButton;
import com.krishisetu.desktop.ui.components.ToastBanner;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.net.URI;

public class PaymentDialog extends JDialog {
    private boolean paid = false;
    private RazorpayOrder activeOrder;

    public PaymentDialog(Window owner, EmiScheduleItem emi) {
        super(owner, "Pay EMI #" + emi.installmentNo() + " - " + emi.loanAccountNo(), ModalityType.APPLICATION_MODAL);
        setSize(520, 440);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.CREAM);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        RoundedPanel summary = new RoundedPanel();
        summary.setLayout(new GridLayout(0, 2, 10, 8));
        summary.setBorder(new EmptyBorder(16, 18, 16, 18));
        addRow(summary, "Loan Account", emi.loanAccountNo());
        addRow(summary, "Installment #", String.valueOf(emi.installmentNo()));
        addRow(summary, "Due Date", FormatUtil.date(emi.dueDate()));
        addRow(summary, "EMI Amount", FormatUtil.inr(emi.emiAmount()));
        addRow(summary, "Late Fee", FormatUtil.inr(emi.lateFee()));
        addRow(summary, "Total Payable", FormatUtil.inr(emi.totalPayable()));

        ToastBanner banner = new ToastBanner();
        JLabel statusText = new JLabel("<html>Checking Razorpay TEST gateway configuration...</html>");
        statusText.setFont(Theme.small());
        statusText.setForeground(Theme.TEXT_MUTED);

        StyledButton createOrderBtn = new StyledButton("Create Razorpay TEST Order & Open Checkout", StyledButton.Variant.PRIMARY);
        StyledButton checkStatusBtn = new StyledButton("Check Payment Status", StyledButton.Variant.SECONDARY);
        checkStatusBtn.setEnabled(false);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(summary, BorderLayout.NORTH);
        JPanel mid = new JPanel();
        mid.setOpaque(false);
        mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
        mid.add(banner);
        mid.add(Box.createVerticalStrut(10));
        mid.add(statusText);
        center.add(mid, BorderLayout.CENTER);

        createOrderBtn.addActionListener(e -> {
            createOrderBtn.setEnabled(false);
            try {
                activeOrder = ApiClient.createRazorpayOrder(emi.id());
                checkStatusBtn.setEnabled(true);
                banner.showSuccess("Order created: " + activeOrder.orderId() + " (" + activeOrder.receiptNo() + ")");
                statusText.setText("<html>Opening Razorpay Checkout in your browser...<br/>Complete the TEST payment, then click <b>Check Payment Status</b>.</html>");
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().browse(URI.create(activeOrder.checkoutUrl()));
                } else {
                    JOptionPane.showMessageDialog(this, "Open this URL in your browser:\n" + activeOrder.checkoutUrl());
                }
            } catch (Exception ex) {
                banner.showError(ex.getMessage());
                createOrderBtn.setEnabled(true);
            }
        });

        checkStatusBtn.addActionListener(e -> {
            if (activeOrder == null) return;
            try {
                Payment p = ApiClient.getOrderStatus(activeOrder.orderId());
                if ("VERIFIED".equals(p.status())) {
                    paid = true;
                    banner.showSuccess("Payment VERIFIED! Receipt: " + p.receiptNo());
                    new ReceiptDialog(this, p).setVisible(true);
                    dispose();
                } else if ("FAILED".equals(p.status())) {
                    banner.showError("Payment failed verification. Please retry.");
                } else {
                    banner.showWarning("Payment is still pending confirmation (Status: " + p.status() + ").");
                }
            } catch (Exception ex) {
                banner.showError(ex.getMessage());
            }
        });

        StyledButton closeBtn = new StyledButton("Close", StyledButton.Variant.GHOST);
        closeBtn.addActionListener(e -> dispose());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(closeBtn);
        actions.add(checkStatusBtn);
        actions.add(createOrderBtn);

        root.add(center, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);

        try {
            RazorpayConfig cfg = ApiClient.getPaymentConfig();
            if (cfg.configured()) {
                banner.showSuccess("Razorpay " + cfg.mode() + " ready (Key: " + maskKey(cfg.keyId()) + ")");
                statusText.setText("<html>Your payment is secured with backend order creation and HMAC-SHA256 signature verification.</html>");
            } else {
                banner.showWarning("Razorpay TEST keys not configured on backend.");
                statusText.setText("<html>To enable live Razorpay TEST payments, set <b>RAZORPAY_KEY_ID</b> and <b>RAZORPAY_KEY_SECRET</b> in <code>backend/src/main/resources/application-local.properties</code> and restart the backend.<br/>Admins can also record verified offline Cash/UPI/NEFT receipts from Admin → EMI Payments.</html>");
                createOrderBtn.setEnabled(false);
            }
        } catch (Exception ex) {
            banner.showError(ex.getMessage());
            createOrderBtn.setEnabled(false);
        }
    }

    public boolean isPaid() { return paid; }

    private void addRow(JPanel p, String k, String v) {
        JLabel lk = new JLabel(k);
        lk.setFont(Theme.smallBold());
        lk.setForeground(Theme.TEXT_MUTED);
        JLabel lv = new JLabel(v);
        lv.setFont(Theme.bodyBold());
        lv.setForeground(Theme.FOREST);
        p.add(lk);
        p.add(lv);
    }

    private String maskKey(String key) {
        if (key == null || key.length() < 8) return "***";
        return key.substring(0, 8) + "****";
    }
}
