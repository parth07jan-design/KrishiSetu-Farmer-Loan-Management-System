package com.krishisetu.desktop.ui.admin;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.EmiScheduleItem;
import com.krishisetu.desktop.model.ApiModels.LoanAccount;
import com.krishisetu.desktop.model.ApiModels.PortfolioReport;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.ExportUtil;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class AdminReportsPanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final KpiCard disbursed = new KpiCard("Total Disbursed", "₹0", "", "loans", Theme.FOREST);
    private final KpiCard collected = new KpiCard("Total Collected", "₹0", "", "payments", Theme.EMERALD);
    private final KpiCard outstanding = new KpiCard("Total Outstanding", "₹0", "", "reports", Theme.GOLD);
    private final KpiCard overdueAmt = new KpiCard("Overdue Amount", "₹0", "", "overdue", new Color(0xB9, 0x1C, 0x1C));

    private final DefaultTableModel loanModel = new DefaultTableModel(
            new String[]{"Loan Account", "Farmer", "Type", "Principal", "Paid", "Outstanding", "Maturity", "Status"}, 0);
    private final StyledTable loanTable = new StyledTable(loanModel);

    private final DefaultTableModel overdueModel = new DefaultTableModel(
            new String[]{"Loan Account", "Farmer", "EMI #", "Due Date", "Days Overdue", "Total Due"}, 0);
    private final StyledTable overdueTable = new StyledTable(overdueModel);

    public AdminReportsPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("nav.reports")), BorderLayout.WEST);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        StyledButton loanCsv = new StyledButton("Export Loans CSV", StyledButton.Variant.SECONDARY);
        loanCsv.addActionListener(e -> ExportUtil.exportTableToCsv(this, loanTable, "Portfolio_Loans_Report.csv"));
        StyledButton htmlBtn = new StyledButton("Printable HTML Report", StyledButton.Variant.PRIMARY);
        htmlBtn.addActionListener(e -> ExportUtil.saveHtmlAndOpen(this,
                ExportUtil.tableToHtmlReport("KrishiSetu Portfolio Report",
                        "Disbursed: " + getKpiVal(disbursed) + " | Collected: " + getKpiVal(collected) + " | Outstanding: " + getKpiVal(outstanding),
                        loanTable),
                "Portfolio_Report.html"));
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.GHOST);
        refreshBtn.addActionListener(e -> refresh());
        btns.add(refreshBtn);
        btns.add(loanCsv);
        btns.add(htmlBtn);
        head.add(btns, BorderLayout.EAST);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 12, 0));
        kpis.setOpaque(false);
        kpis.add(disbursed);
        kpis.add(collected);
        kpis.add(outstanding);
        kpis.add(overdueAmt);

        loanTable.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Loan Portfolio Summary", new JScrollPane(loanTable));
        tabs.addTab("Overdue Delinquency Report", new JScrollPane(overdueTable));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);
        top.add(Box.createVerticalStrut(10));
        top.add(kpis);

        add(top, BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        banner.clear();
        new SwingWorker<PortfolioReport, Void>() {
            @Override protected PortfolioReport doInBackground() {
                return ApiClient.getPortfolioReport();
            }
            @Override protected void done() {
                try {
                    PortfolioReport r = get();
                    var s = r.summary();
                    disbursed.setValue(FormatUtil.inrCompact(s.totalDisbursed()), s.activeLoans() + " active loans");
                    collected.setValue(FormatUtil.inrCompact(s.totalCollected()), "Verified payments");
                    outstanding.setValue(FormatUtil.inrCompact(s.totalOutstanding()), s.closedLoans() + " closed loans");
                    overdueAmt.setValue(FormatUtil.inrCompact(s.overdueAmount()), s.overdueEmis() + " overdue EMIs");

                    loanModel.setRowCount(0);
                    for (LoanAccount l : r.loans()) {
                        loanModel.addRow(new Object[]{
                                l.loanAccountNo(), l.farmerName(), FormatUtil.loanTypeLabel(l.loanType()),
                                FormatUtil.inr(l.principalAmount()), FormatUtil.inr(l.totalPaid()),
                                FormatUtil.inr(l.outstandingBalance()), FormatUtil.date(l.maturityDate()), l.status()
                        });
                    }
                    overdueModel.setRowCount(0);
                    for (EmiScheduleItem e : r.overdueEmis()) {
                        overdueModel.addRow(new Object[]{
                                e.loanAccountNo(), e.farmerName(), e.installmentNo(),
                                FormatUtil.date(e.dueDate()), e.daysOverdue() + " days", FormatUtil.inr(e.totalPayable())
                        });
                    }
                    banner.showSuccess("Report generated at " + FormatUtil.dateTime(r.generatedAt()));
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private String getKpiVal(KpiCard card) {
        return card.getValue();
    }
}
