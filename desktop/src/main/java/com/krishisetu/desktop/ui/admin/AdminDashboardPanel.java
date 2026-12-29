package com.krishisetu.desktop.ui.admin;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.AdminDashboardStats;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.function.Consumer;

public class AdminDashboardPanel extends JPanel {

    private final Consumer<String> navigate;
    private final ToastBanner banner = new ToastBanner();
    private final KpiCard farmersCard = new KpiCard(I18n.t("admin.dash.total_farmers"), "0", "", "farmers", Theme.FOREST);
    private final KpiCard pendingCard = new KpiCard(I18n.t("admin.dash.pending_apps"), "0", "", "applications", Theme.GOLD);
    private final KpiCard disbursedCard = new KpiCard(I18n.t("admin.dash.disbursed"), "₹0", "", "loans", Theme.EMERALD);
    private final KpiCard collectedCard = new KpiCard(I18n.t("admin.dash.collected"), "₹0", "", "payments", Theme.EMERALD_LIGHT);
    private final KpiCard activeCard = new KpiCard(I18n.t("admin.dash.active_loans"), "0", "", "dashboard", new Color(0x07, 0x59, 0x85));
    private final KpiCard overdueCard = new KpiCard(I18n.t("admin.dash.overdue_amt"), "₹0", "", "overdue", new Color(0xB9, 0x1C, 0x1C));
    private final DonutChartPanel statusChart = new DonutChartPanel(I18n.t("admin.dash.status_chart"));
    private final BarChartPanel collectionChart = new BarChartPanel(I18n.t("admin.dash.collection_chart"));

    public AdminDashboardPanel(Consumer<String> navigate) {
        this.navigate = navigate;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("admin.dash.title")), BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        StyledButton reviewBtn = new StyledButton("Review Pending Queue", StyledButton.Variant.PRIMARY);
        reviewBtn.addActionListener(e -> navigate.accept("APPLICATIONS"));
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.SECONDARY);
        refreshBtn.addActionListener(e -> refresh());
        btns.add(refreshBtn);
        btns.add(reviewBtn);
        head.add(btns, BorderLayout.EAST);

        JPanel kpis = new JPanel(new GridLayout(2, 3, 14, 14));
        kpis.setOpaque(false);
        kpis.add(farmersCard);
        kpis.add(pendingCard);
        kpis.add(activeCard);
        kpis.add(disbursedCard);
        kpis.add(collectedCard);
        kpis.add(overdueCard);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);
        top.add(Box.createVerticalStrut(10));
        top.add(kpis);

        JPanel charts = new JPanel(new GridLayout(1, 2, 14, 0));
        charts.setOpaque(false);
        charts.add(statusChart);
        charts.add(collectionChart);

        add(top, BorderLayout.NORTH);
        add(charts, BorderLayout.CENTER);
        refresh();
    }

    public void refresh() {
        banner.clear();
        new SwingWorker<AdminDashboardStats, Void>() {
            @Override protected AdminDashboardStats doInBackground() {
                return ApiClient.getAdminDashboard();
            }
            @Override protected void done() {
                try {
                    AdminDashboardStats s = get();
                    farmersCard.setValue(String.valueOf(s.totalFarmers()), "Verified farmer profiles");
                    pendingCard.setValue(String.valueOf(s.pendingApplications()), s.approvedApplications() + " approved • " + s.rejectedApplications() + " rejected");
                    activeCard.setValue(String.valueOf(s.activeLoans()), s.closedLoans() + " closed • " + s.overdueLoans() + " overdue");
                    disbursedCard.setValue(FormatUtil.inrCompact(s.totalDisbursed()), "Outstanding: " + FormatUtil.inrCompact(s.totalOutstanding()));
                    collectedCard.setValue(FormatUtil.inrCompact(s.totalCollected()), "Verified EMI payments");
                    overdueCard.setValue(FormatUtil.inrCompact(s.overdueAmount()), s.overdueEmis() + " overdue installments");
                    statusChart.setData(s.applicationsByStatus());
                    collectionChart.setData(s.monthlyCollections());
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }
}
