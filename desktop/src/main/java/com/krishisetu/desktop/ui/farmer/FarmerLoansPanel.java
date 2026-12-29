package com.krishisetu.desktop.ui.farmer;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.EmiScheduleItem;
import com.krishisetu.desktop.model.ApiModels.LoanAccount;
import com.krishisetu.desktop.model.ApiModels.LoanApplication;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.dialogs.LoanDetailsDialog;
import com.krishisetu.desktop.ui.dialogs.PaymentDialog;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class FarmerLoansPanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final DefaultTableModel appModel = new DefaultTableModel(
            new String[]{"App No", "Type", "Requested", "Sanctioned", "Tenure", "Rate", "Docs", "Status", "Applied On"}, 0);
    private final StyledTable appTable = new StyledTable(appModel);

    private final DefaultTableModel loanModel = new DefaultTableModel(
            new String[]{"Loan Account", "Type", "Principal", "Monthly EMI", "Paid", "Outstanding", "Next Due", "Status"}, 0);
    private final StyledTable loanTable = new StyledTable(loanModel);

    private final DefaultTableModel emiModel = new DefaultTableModel(
            new String[]{"#", "Due Date", "Opening", "EMI", "Principal", "Interest", "Late Fee", "Total Payable", "Status"}, 0);
    private final StyledTable emiTable = new StyledTable(emiModel);

    private List<LoanApplication> apps = List.of();
    private List<LoanAccount> loans = List.of();
    private List<EmiScheduleItem> emis = List.of();

    public FarmerLoansPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("nav.my_loans")), BorderLayout.WEST);
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.SECONDARY);
        refreshBtn.addActionListener(e -> refresh());
        head.add(refreshBtn, BorderLayout.EAST);

        appTable.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer());
        loanTable.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer());
        emiTable.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());

        // Tab 1: Applications
        JPanel appsTab = new JPanel(new BorderLayout(0, 8));
        appsTab.setOpaque(false);
        appsTab.setBorder(new EmptyBorder(10, 0, 0, 0));
        JPanel appBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        appBtns.setOpaque(false);
        StyledButton viewAppBtn = new StyledButton("View Details & Documents", StyledButton.Variant.PRIMARY);
        viewAppBtn.addActionListener(e -> {
            int r = appTable.getSelectedRow();
            if (r < 0) return;
            LoanApplication a = apps.get(appTable.convertRowIndexToModel(r));
            new LoanDetailsDialog(SwingUtilities.getWindowAncestor(this), a.id(), !"REJECTED".equals(a.status())).setVisible(true);
            refresh();
        });
        appBtns.add(viewAppBtn);
        appsTab.add(new JScrollPane(appTable), BorderLayout.CENTER);
        appsTab.add(appBtns, BorderLayout.SOUTH);

        // Tab 2: Approved Loans & EMI Schedule
        JPanel loansTab = new JPanel(new BorderLayout(0, 10));
        loansTab.setOpaque(false);
        loansTab.setBorder(new EmptyBorder(10, 0, 0, 0));

        loanTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelectedSchedule();
        });

        JPanel emiPanel = new JPanel(new BorderLayout(0, 8));
        emiPanel.setOpaque(false);
        emiPanel.add(FormFieldBuilder.sectionTitle("EMI Schedule (Select a loan above)"), BorderLayout.NORTH);
        emiPanel.add(new JScrollPane(emiTable), BorderLayout.CENTER);
        JPanel emiBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        emiBtns.setOpaque(false);
        StyledButton payBtn = new StyledButton(I18n.t("pay.pay_now"), StyledButton.Variant.PRIMARY);
        payBtn.addActionListener(e -> paySelectedEmi());
        emiBtns.add(payBtn);
        emiPanel.add(emiBtns, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, new JScrollPane(loanTable), emiPanel);
        split.setDividerLocation(180);
        split.setBorder(null);
        loansTab.add(split, BorderLayout.CENTER);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Approved Loans & EMI Schedule", loansTab);
        tabs.addTab("My Loan Applications", appsTab);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);

        add(top, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        banner.clear();
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() {
                apps = ApiClient.getMyApplications();
                loans = ApiClient.getMyLoans();
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    appModel.setRowCount(0);
                    for (LoanApplication a : apps) {
                        appModel.addRow(new Object[]{
                                a.applicationNo(), FormatUtil.loanTypeLabel(a.loanType()),
                                FormatUtil.inr(a.requestedAmount()),
                                a.sanctionedAmount() != null ? FormatUtil.inr(a.sanctionedAmount()) : "—",
                                a.tenureMonths() + " mo", a.interestRate() + "%",
                                a.documentCount(), a.status(), FormatUtil.dateTime(a.createdAt())
                        });
                    }
                    loanModel.setRowCount(0);
                    for (LoanAccount l : loans) {
                        loanModel.addRow(new Object[]{
                                l.loanAccountNo(), FormatUtil.loanTypeLabel(l.loanType()),
                                FormatUtil.inr(l.principalAmount()), FormatUtil.inr(l.monthlyEmi()),
                                FormatUtil.inr(l.totalPaid()), FormatUtil.inr(l.outstandingBalance()),
                                l.nextDueDate() != null ? FormatUtil.date(l.nextDueDate()) : "Closed",
                                l.status()
                        });
                    }
                    if (!loans.isEmpty()) {
                        loanTable.setRowSelectionInterval(0, 0);
                        loadSelectedSchedule();
                    } else {
                        emiModel.setRowCount(0);
                    }
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void loadSelectedSchedule() {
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
                                FormatUtil.inr(e.openingBalance()), FormatUtil.inr(e.emiAmount()),
                                FormatUtil.inr(e.principalComponent()), FormatUtil.inr(e.interestComponent()),
                                FormatUtil.inr(e.lateFee()), FormatUtil.inr(e.totalPayable()),
                                e.status()
                        });
                    }
                } catch (Exception ex) {
                    banner.showError(ex.getMessage());
                }
            }
        }.execute();
    }

    private void paySelectedEmi() {
        int r = emiTable.getSelectedRow();
        if (r < 0) {
            banner.showWarning("Please select an unpaid EMI installment from the schedule.");
            return;
        }
        EmiScheduleItem emi = emis.get(emiTable.convertRowIndexToModel(r));
        if ("PAID".equals(emi.status())) {
            banner.showWarning("This EMI installment is already paid.");
            return;
        }
        PaymentDialog dlg = new PaymentDialog(SwingUtilities.getWindowAncestor(this), emi);
        dlg.setVisible(true);
        if (dlg.isPaid()) {
            banner.showSuccess("Payment verified and EMI marked PAID!");
            refresh();
        }
    }
}
