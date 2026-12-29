package com.krishisetu.desktop.ui.dialogs;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.model.ApiModels.LoanApplication;
import com.krishisetu.desktop.ui.components.FormFieldBuilder;
import com.krishisetu.desktop.ui.components.StyledButton;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class ApprovalDialog extends JDialog {
    private boolean confirmed = false;

    public ApprovalDialog(Window owner, LoanApplication app, boolean approve) {
        super(owner, (approve ? "Approve " : "Reject ") + app.applicationNo(), ModalityType.APPLICATION_MODAL);
        setSize(480, approve ? 440 : 310);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.CREAM);
        root.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel title = FormFieldBuilder.sectionTitle(
                (approve ? "Approve Loan: " : "Reject Loan: ") + app.applicationNo());
        JLabel sub = new JLabel("Farmer: " + app.farmerName() + "  •  Requested: " + FormatUtil.inr(app.requestedAmount()));
        sub.setFont(Theme.small());
        sub.setForeground(Theme.TEXT_MUTED);

        JPanel top = new JPanel(new GridLayout(2, 1, 0, 4));
        top.setOpaque(false);
        top.add(title);
        top.add(sub);

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        JTextField amountField = new JTextField(app.requestedAmount().toPlainString());
        JTextField rateField = new JTextField(app.interestRate().toPlainString());
        JTextArea remarksArea = new JTextArea(3, 25);
        remarksArea.setLineWrap(true);
        remarksArea.setWrapStyleWord(true);
        remarksArea.setBorder(new EmptyBorder(8, 10, 8, 10));

        if (approve) {
            form.add(FormFieldBuilder.field("Sanctioned Amount (Rs.)", amountField));
            form.add(Box.createVerticalStrut(10));
            form.add(FormFieldBuilder.field("Annual Interest Rate (%)", rateField));
            form.add(Box.createVerticalStrut(10));
        }
        form.add(FormFieldBuilder.field("Remarks (Required)", new JScrollPane(remarksArea)));

        StyledButton cancelBtn = new StyledButton("Cancel", StyledButton.Variant.SECONDARY);
        cancelBtn.addActionListener(e -> dispose());

        StyledButton confirmBtn = new StyledButton(
                approve ? "Confirm Approval & Generate EMIs" : "Confirm Rejection",
                approve ? StyledButton.Variant.PRIMARY : StyledButton.Variant.DANGER);
        confirmBtn.addActionListener(e -> {
            String remarks = remarksArea.getText().trim();
            if (remarks.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter approval/rejection remarks.", "Required", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("remarks", remarks);
                if (approve) {
                    body.put("sanctionedAmount", new BigDecimal(amountField.getText().trim()));
                    body.put("interestRate", new BigDecimal(rateField.getText().trim()));
                    ApiClient.approveApplication(app.id(), body);
                } else {
                    ApiClient.rejectApplication(app.id(), body);
                }
                confirmed = true;
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.add(cancelBtn);
        btns.add(confirmBtn);

        root.add(top, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(btns, BorderLayout.SOUTH);
        setContentPane(root);
    }

    public boolean isConfirmed() { return confirmed; }
}
