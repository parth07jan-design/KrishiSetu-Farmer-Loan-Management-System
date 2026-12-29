package com.krishisetu.desktop.ui.farmer;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.FarmerDashboardStats;
import com.krishisetu.desktop.state.SessionManager;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

public class FarmerDashboardPanel extends JPanel {

    private final Consumer<String> navigate;
    private final ToastBanner banner = new ToastBanner();
    private final KpiCard borrowedCard = new KpiCard(I18n.t("farmer.dash.total_borrowed"), "₹0", "", "loans", Theme.FOREST);
    private final KpiCard paidCard = new KpiCard(I18n.t("farmer.dash.total_paid"), "₹0", "", "payments", Theme.EMERALD);
    private final KpiCard outstandingCard = new KpiCard(I18n.t("farmer.dash.outstanding"), "₹0", "", "reports", Theme.GOLD);
    private final KpiCard nextEmiCard = new KpiCard(I18n.t("farmer.dash.next_emi"), "—", "", "bell", new Color(0x07, 0x59, 0x85));
    private final DonutChartPanel repaymentChart = new DonutChartPanel(I18n.t("farmer.dash.repayment_chart"));
    private final JLabel summaryLine = new JLabel(" ");

    public FarmerDashboardPanel(Consumer<String> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        String userName = SessionManager.getCurrentUser() != null ? SessionManager.getCurrentUser().fullName() : "";
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("farmer.dash.welcome") + ", " + userName), BorderLayout.WEST);
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.SECONDARY);
        refreshBtn.addActionListener(e -> refresh());
        head.add(refreshBtn, BorderLayout.EAST);

        JPanel kpis = new JPanel(new GridLayout(1, 4, 14, 0));
        kpis.setOpaque(false);
        kpis.add(borrowedCard);
        kpis.add(paidCard);
        kpis.add(outstandingCard);
        kpis.add(nextEmiCard);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);
        top.add(Box.createVerticalStrut(10));
        top.add(kpis);

        // Quick actions card
        RoundedPanel actionsCard = new RoundedPanel();
        actionsCard.setLayout(new BorderLayout(0, 14));
        actionsCard.setBorder(new EmptyBorder(20, 22, 20, 22));
        actionsCard.add(FormFieldBuilder.sectionTitle(I18n.t("farmer.dash.quick_actions")), BorderLayout.NORTH);

        JPanel btnGrid = new JPanel(new GridLayout(2, 2, 12, 12));
        btnGrid.setOpaque(false);
        StyledButton applyBtn = new StyledButton(I18n.t("nav.apply_loan"), StyledButton.Variant.PRIMARY);
        applyBtn.addActionListener(e -> navigate.accept("APPLY_LOAN"));
        StyledButton loansBtn = new StyledButton(I18n.t("nav.my_loans"), StyledButton.Variant.SECONDARY);
        loansBtn.addActionListener(e -> navigate.accept("MY_LOANS"));
        StyledButton calcBtn = new StyledButton(I18n.t("nav.emi_calc"), StyledButton.Variant.SECONDARY);
        calcBtn.addActionListener(e -> navigate.accept("EMI_CALC"));
        StyledButton profBtn = new StyledButton(I18n.t("nav.profile"), StyledButton.Variant.SECONDARY);
        profBtn.addActionListener(e -> navigate.accept("PROFILE"));
        btnGrid.add(applyBtn);
        btnGrid.add(loansBtn);
        btnGrid.add(calcBtn);
        btnGrid.add(profBtn);
        actionsCard.add(btnGrid, BorderLayout.CENTER);

        summaryLine.setFont(Theme.smallBold());
        summaryLine.setForeground(Theme.TEXT_MUTED);
        actionsCard.add(summaryLine, BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridLayout(1, 2, 14, 0));
        center.setOpaque(false);
        center.add(repaymentChart);
        center.add(actionsCard);

        add(top, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        banner.clear();
        new SwingWorker<FarmerDashboardStats, Void>() {
            @Override protected FarmerDashboardStats doInBackground() {
                return ApiClient.getFarmerDashboard();
            }
            @Override protected void done() {
                try {
                    FarmerDashboardStats s = get();
                    borrowedCard.setValue(FormatUtil.inrCompact(s.totalBorrowed()), s.activeLoans() + " active loans");
                    paidCard.setValue(FormatUtil.inrCompact(s.totalPaid()), s.approvedApplications() + " approved apps");
                    outstandingCard.setValue(FormatUtil.inrCompact(s.totalOutstanding()), s.overdueEmis() + " overdue EMIs");
                    nextEmiCard.setValue(
                            s.nextDueDate() != null ? FormatUtil.inr(s.nextDueAmount()) : "None",
                            s.nextDueDate() != null ? "Due: " + s.nextDueDate() : "All clear");
                    repaymentChart.setData(s.loanSummaryByStatus());
                    summaryLine.setText("Applications: " + s.totalApplications()
                            + "  •  Pending: " + s.pendingApplications()
                            + "  •  Unread Alerts: " + s.unreadNotifications());
                    if (s.overdueEmis() > 0) {
                        banner.showWarning("You have " + s.overdueEmis() + " overdue EMI installment(s). Please visit My Loans & EMIs to pay.");
                    }
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }
}
