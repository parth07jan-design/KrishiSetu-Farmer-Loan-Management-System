package com.krishisetu.desktop.ui.admin;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.EmiScheduleItem;
import com.krishisetu.desktop.model.ApiModels.LoanAccount;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.ExportUtil;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AdminLoansPanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final DefaultTableModel loanModel = new DefaultTableModel(
            new String[]{"Loan Account", "Farmer", "Type", "Principal", "Rate", "EMI", "Paid", "Outstanding", "EMIs (P/O/L)", "Status"}, 0);
    private final StyledTable loanTable = new StyledTable(loanModel);

    private final DefaultTableModel emiModel = new DefaultTableModel(
            new String[]{"#", "Due Date", "EMI", "Principal", "Interest", "Late Fee", "Total", "Status", "Paid At"}, 0);
    private final StyledTable emiTable = new StyledTable(emiModel);

    private List<LoanAccount> loans = List.of();
    private List<EmiScheduleItem> emis = List.of();

    public AdminLoansPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("nav.all_loans")), BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        StyledButton csvBtn = new StyledButton(I18n.t("common.export_csv"), StyledButton.Variant.SECONDARY);
        csvBtn.addActionListener(e -> ExportUtil.exportTableToCsv(this, loanTable, "Loan_Accounts.csv"));
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.GHOST);
        refreshBtn.addActionListener(e -> refresh());
        btns.add(refreshBtn);
        btns.add(csvBtn);
        head.add(btns, BorderLayout.EAST);

        loanTable.getColumnModel().getColumn(9).setCellRenderer(new StatusBadgeRenderer());
        emiTable.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer());
        loanTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSchedule();
        });

        JPanel emiPanel = new JPanel(new BorderLayout(0, 8));
        emiPanel.setOpaque(false);
        emiPanel.add(FormFieldBuilder.sectionTitle("EMI Schedule for Selected Loan"), BorderLayout.NORTH);
        emiPanel.add(new JScrollPane(emiTable), BorderLayout.CENTER);

        JPanel emiBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        emiBtns.setOpaque(false);
        StyledButton manualPayBtn = new StyledButton(I18n.t("pay.record_manual"), StyledButton.Variant.PRIMARY);
        manualPayBtn.addActionListener(e -> recordManualPayment());
        StyledButton remindBtn = new StyledButton("Send Reminder", StyledButton.Variant.SECONDARY);
        remindBtn.addActionListener(e -> sendReminder());
        emiBtns.add(manualPayBtn);
        emiBtns.add(remindBtn);
        emiPanel.add(emiBtns, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(loanTable), emiPanel);
        split.setDividerLocation(230);
        split.setBorder(null);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);

        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        banner.clear();
        new SwingWorker<List<LoanAccount>, Void>() {
            @Override protected List<LoanAccount> doInBackground() {
                return ApiClient.listAllLoans();
            }
            @Override protected void done() {
                try {
                    loans = get();
                    loanModel.setRowCount(0);
                    for (LoanAccount l : loans) {
                        loanModel.addRow(new Object[]{
                                l.loanAccountNo(), l.farmerName(), FormatUtil.loanTypeLabel(l.loanType()),
                                FormatUtil.inr(l.principalAmount()), l.interestRate() + "%",
                                FormatUtil.inr(l.monthlyEmi()), FormatUtil.inr(l.totalPaid()),
                                FormatUtil.inr(l.outstandingBalance()),
                                l.paidEmis() + "/" + l.pendingEmis() + "/" + l.overdueEmis(),
                                l.status()
                        });
                    }
                    if (!loans.isEmpty()) {
                        loanTable.setRowSelectionInterval(0, 0);
                        loadSchedule();
                    } else {
                        emiModel.setRowCount(0);
                    }
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void loadSchedule() {
        int r = loanTable.getSelectedRow();
        if (r < 0) return;
        LoanAccount l = loans.get(loanTable.convertRowIndexToModel(r));
        new SwingWorker<List<EmiScheduleItem>, Void>() {
            @Override protected List<EmiScheduleItem> doInBackground() {
                return ApiClient.getEmiSchedule(l.id());
            }
            @Override protected void done() {
                try {
                    emis = get();
                    emiModel.setRowCount(0);
                    for (EmiScheduleItem e : emis) {
                        emiModel.addRow(new Object[]{
                                e.installmentNo(), FormatUtil.date(e.dueDate()),
                                FormatUtil.inr(e.emiAmount()), FormatUtil.inr(e.principalComponent()),
                                FormatUtil.inr(e.interestComponent()), FormatUtil.inr(e.lateFee()),
                                FormatUtil.inr(e.totalPayable()), e.status(),
                                FormatUtil.dateTime(e.paidAt())
                        });
                    }
                } catch (Exception ex) {
                    banner.showError(ex.getMessage());
                }
            }
        }.execute();
    }

    private void recordManualPayment() {
        int r = emiTable.getSelectedRow();
        if (r < 0) { banner.showWarning("Select an unpaid EMI row first."); return; }
        EmiScheduleItem emi = emis.get(emiTable.convertRowIndexToModel(r));
        if ("PAID".equals(emi.status())) { banner.showWarning("EMI is already PAID."); return; }

        JComboBox<String> methodBox = new JComboBox<>(new String[]{"UPI", "NEFT", "CASH", "CHEQUE"});
        JTextField refField = new JTextField();
        JTextField noteField = new JTextField("Verified branch collection");
        JPanel p = new JPanel(new GridLayout(0, 1, 0, 6));
        p.add(new JLabel("EMI #" + emi.installmentNo() + " • Amount: " + FormatUtil.inr(emi.totalPayable())));
        p.add(FormFieldBuilder.field("Payment Method", methodBox));
        p.add(FormFieldBuilder.field("Unique Transaction / Receipt Ref *", refField));
        p.add(FormFieldBuilder.field("Verification Note", noteField));

        int opt = JOptionPane.showConfirmDialog(this, p, "Record Verified Payment", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (opt != JOptionPane.OK_OPTION) return;
        String ref = refField.getText().trim();
        if (ref.length() < 4) { banner.showWarning("Reference must be at least 4 characters."); return; }

        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("emiScheduleId", emi.id());
            body.put("paymentMethod", methodBox.getSelectedItem());
            body.put("externalReference", ref);
            body.put("verificationNote", noteField.getText().trim());
            var pay = ApiClient.recordManualPayment(body);
            banner.showSuccess("Verified payment recorded! Receipt: " + pay.receiptNo());
            refresh();
        } catch (Exception ex) {
            banner.showError(ex.getMessage());
        }
    }

    private void sendReminder() {
        int r = emiTable.getSelectedRow();
        if (r < 0) return;
        EmiScheduleItem emi = emis.get(emiTable.convertRowIndexToModel(r));
        try {
            ApiClient.sendManualReminder(emi.id());
            banner.showSuccess("Reminder sent to " + emi.farmerName() + " for EMI #" + emi.installmentNo());
        } catch (Exception ex) {
            banner.showError(ex.getMessage());
        }
    }
}
