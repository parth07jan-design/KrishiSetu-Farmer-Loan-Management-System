package com.krishisetu.desktop.ui.dialogs;

import com.krishisetu.desktop.model.ApiModels.Payment;
import com.krishisetu.desktop.ui.components.RoundedPanel;
import com.krishisetu.desktop.ui.components.StyledButton;
import com.krishisetu.desktop.ui.theme.Icons;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.ExportUtil;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class ReceiptDialog extends JDialog {

    public ReceiptDialog(Window owner, Payment payment) {
        super(owner, "Payment Receipt - " + payment.receiptNo(), ModalityType.APPLICATION_MODAL);
        setSize(520, 560);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.CREAM);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        RoundedPanel card = new RoundedPanel(14, Theme.WHITE, Theme.EMERALD);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(22, 24, 22, 24));

        // Header
        JPanel hdr = new JPanel(new BorderLayout(12, 0));
        hdr.setOpaque(false);
        hdr.add(new JLabel(Icons.leafLogo(40, Theme.MINT)), BorderLayout.WEST);
        JPanel titles = new JPanel(new GridLayout(2, 1));
        titles.setOpaque(false);
        JLabel brand = new JLabel("KrishiSetu Payment Receipt");
        brand.setFont(Theme.heading());
        brand.setForeground(Theme.FOREST);
        JLabel rcpt = new JLabel("Receipt No: " + payment.receiptNo() + "  •  " + payment.status());
        rcpt.setFont(Theme.smallBold());
        rcpt.setForeground("VERIFIED".equals(payment.status()) ? Theme.EMERALD : Theme.DANGER_FG);
        titles.add(brand);
        titles.add(rcpt);
        hdr.add(titles, BorderLayout.CENTER);
        card.add(hdr, BorderLayout.NORTH);

        // Details grid
        JPanel grid = new JPanel(new GridLayout(0, 2, 10, 10));
        grid.setOpaque(false);
        addRow(grid, "Farmer Name", payment.farmerName());
        addRow(grid, "Email", payment.farmerEmail());
        addRow(grid, "Loan Account", payment.loanAccountNo());
        addRow(grid, "Installment #", String.valueOf(payment.installmentNo()));
        addRow(grid, "Amount Paid", FormatUtil.inr(payment.amount()));
        addRow(grid, "Payment Method", String.valueOf(payment.paymentMethod()));
        addRow(grid, "Payment Date", FormatUtil.dateTime(payment.paidAt() != null ? payment.paidAt() : payment.createdAt()));
        addRow(grid, "Order ID", FormatUtil.safe(payment.razorpayOrderId()));
        addRow(grid, "Payment / Ref ID", FormatUtil.safe(
                payment.razorpayPaymentId() != null ? payment.razorpayPaymentId() : payment.externalReference()));
        addRow(grid, "Verification Status", payment.status());
        addRow(grid, "Note", FormatUtil.safe(payment.verificationNote()));
        card.add(grid, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        StyledButton printBtn = new StyledButton("Print / Save HTML", StyledButton.Variant.SECONDARY);
        printBtn.addActionListener(e -> ExportUtil.saveHtmlAndOpen(this, buildHtml(payment), "Receipt_" + payment.receiptNo()));
        StyledButton closeBtn = new StyledButton("Close", StyledButton.Variant.PRIMARY);
        closeBtn.addActionListener(e -> dispose());
        footer.add(printBtn);
        footer.add(closeBtn);

        root.add(card, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void addRow(JPanel grid, String label, String value) {
        JLabel k = new JLabel(label);
        k.setFont(Theme.smallBold());
        k.setForeground(Theme.TEXT_MUTED);
        JLabel v = new JLabel(value);
        v.setFont(Theme.small());
        v.setForeground(Theme.TEXT_PRIMARY);
        grid.add(k);
        grid.add(v);
    }

    private String buildHtml(Payment p) {
        return """
                <!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"/>
                <title>Receipt %s</title>
                <style>
                  body { font-family:'Segoe UI',sans-serif; background:#FAF8F2; padding:40px; color:#1B4332; }
                  .card { max-width:560px; margin:auto; background:#fff; border:2px solid #2D6A4F; border-radius:14px; padding:30px; }
                  h1 { margin:0; font-size:22px; } .sub { color:#2D6A4F; font-weight:600; margin:6px 0 20px; }
                  table { width:100%%; border-collapse:collapse; }
                  td { padding:10px 6px; border-bottom:1px solid #ECE7DA; font-size:14px; }
                  td.k { color:#5A6B63; font-weight:600; width:42%%; }
                  .amt { font-size:20px; font-weight:700; color:#1B4332; }
                  .print { margin-top:20px; text-align:right; }
                  @media print { .print { display:none; } body { background:#fff; padding:0; } }
                </style></head><body><div class="card">
                <h1>KrishiSetu Payment Receipt</h1>
                <div class="sub">Receipt: %s &nbsp;|&nbsp; Status: %s</div>
                <table>
                  <tr><td class="k">Farmer Name</td><td>%s</td></tr>
                  <tr><td class="k">Loan Account</td><td>%s</td></tr>
                  <tr><td class="k">Installment #</td><td>%d</td></tr>
                  <tr><td class="k">Amount Paid</td><td class="amt">%s</td></tr>
                  <tr><td class="k">Payment Method</td><td>%s</td></tr>
                  <tr><td class="k">Date & Time</td><td>%s</td></tr>
                  <tr><td class="k">Gateway Order ID</td><td>%s</td></tr>
                  <tr><td class="k">Payment / Ref ID</td><td>%s</td></tr>
                  <tr><td class="k">Verification Note</td><td>%s</td></tr>
                </table>
                <div class="print"><button onclick="window.print()">Print Receipt</button></div>
                </div></body></html>
                """.formatted(
                ExportUtil.esc(p.receiptNo()), ExportUtil.esc(p.receiptNo()), ExportUtil.esc(p.status()),
                ExportUtil.esc(p.farmerName()), ExportUtil.esc(p.loanAccountNo()), p.installmentNo(),
                ExportUtil.esc(FormatUtil.inr(p.amount())), ExportUtil.esc(p.paymentMethod()),
                ExportUtil.esc(FormatUtil.dateTime(p.paidAt() != null ? p.paidAt() : p.createdAt())),
                ExportUtil.esc(FormatUtil.safe(p.razorpayOrderId())),
                ExportUtil.esc(FormatUtil.safe(p.razorpayPaymentId() != null ? p.razorpayPaymentId() : p.externalReference())),
                ExportUtil.esc(FormatUtil.safe(p.verificationNote()))
        );
    }
}
