package com.krishisetu.desktop.ui.common;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.EmiCalculationResponse;
import com.krishisetu.desktop.model.ApiModels.EmiScheduleRow;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.ExportUtil;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class EmiCalculatorPanel extends JPanel {

    private final JTextField principalField = new JTextField("150000");
    private final JTextField rateField = new JTextField("7.00");
    private final JTextField tenureField = new JTextField("24");
    private final ToastBanner banner = new ToastBanner();
    private final KpiCard emiCard = new KpiCard(I18n.t("emi.monthly"), "—", "Reducing balance", "payments", Theme.EMERALD);
    private final KpiCard interestCard = new KpiCard(I18n.t("emi.total_interest"), "—", "Total interest payable", "reports", Theme.GOLD);
    private final KpiCard totalCard = new KpiCard(I18n.t("emi.total_repayment"), "—", "Principal + Interest", "loans", Theme.FOREST);
    private final DonutChartPanel donut = new DonutChartPanel(I18n.t("emi.breakdown"));
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"#", "Due Date", "Opening Balance", "EMI", "Principal", "Interest", "Closing Balance"}, 0);
    private final StyledTable table = new StyledTable(model);

    public EmiCalculatorPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("emi.title")), BorderLayout.WEST);
        JPanel exportBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        exportBtns.setOpaque(false);
        StyledButton csvBtn = new StyledButton(I18n.t("common.export_csv"), StyledButton.Variant.SECONDARY);
        csvBtn.addActionListener(e -> ExportUtil.exportTableToCsv(this, table, "EMI_Schedule.csv"));
        StyledButton htmlBtn = new StyledButton(I18n.t("common.print_html"), StyledButton.Variant.SECONDARY);
        htmlBtn.addActionListener(e -> ExportUtil.saveHtmlAndOpen(this,
                ExportUtil.tableToHtmlReport("KrishiSetu EMI Schedule",
                        "Principal: Rs." + principalField.getText() + " | Rate: " + rateField.getText() + "% | Tenure: " + tenureField.getText() + " months",
                        table),
                "EMI_Schedule.html"));
        exportBtns.add(csvBtn);
        exportBtns.add(htmlBtn);
        head.add(exportBtns, BorderLayout.EAST);

        // Input bar
        RoundedPanel inputCard = new RoundedPanel();
        inputCard.setLayout(new GridLayout(1, 4, 14, 0));
        inputCard.setBorder(new EmptyBorder(16, 18, 16, 18));
        inputCard.add(FormFieldBuilder.field(I18n.t("emi.principal"), principalField));
        inputCard.add(FormFieldBuilder.field(I18n.t("emi.rate"), rateField));
        inputCard.add(FormFieldBuilder.field(I18n.t("emi.tenure"), tenureField));
        StyledButton calcBtn = new StyledButton(I18n.t("emi.calculate"), StyledButton.Variant.PRIMARY);
        calcBtn.addActionListener(e -> calculate());
        JPanel btnWrap = new JPanel(new BorderLayout());
        btnWrap.setOpaque(false);
        btnWrap.add(new JLabel(" "), BorderLayout.NORTH);
        btnWrap.add(calcBtn, BorderLayout.CENTER);
        inputCard.add(btnWrap);

        // KPIs + donut
        JPanel kpiRow = new JPanel(new GridLayout(1, 3, 14, 0));
        kpiRow.setOpaque(false);
        kpiRow.add(emiCard);
        kpiRow.add(interestCard);
        kpiRow.add(totalCard);

        JPanel statsRow = new JPanel(new BorderLayout(14, 0));
        statsRow.setOpaque(false);
        statsRow.add(kpiRow, BorderLayout.CENTER);
        donut.setPreferredSize(new Dimension(320, 180));
        statsRow.add(donut, BorderLayout.EAST);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(10));
        top.add(banner);
        top.add(Box.createVerticalStrut(10));
        top.add(inputCard);
        top.add(Box.createVerticalStrut(12));
        top.add(statsRow);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        calculate();
    }

    private void calculate() {
        banner.clear();
        BigDecimal p;
        BigDecimal r;
        int n;
        try {
            p = new BigDecimal(principalField.getText().trim());
            r = new BigDecimal(rateField.getText().trim());
            n = Integer.parseInt(tenureField.getText().trim());
            if (p.compareTo(BigDecimal.ZERO) <= 0 || r.compareTo(BigDecimal.ZERO) < 0 || n < 1 || n > 360) {
                banner.showWarning("Enter Principal > 0, Rate 0–40%, and Tenure 1–360 months.");
                return;
            }
        } catch (Exception ex) {
            banner.showError("Please enter valid numeric values.");
            return;
        }

        EmiCalculationResponse res;
        try {
            res = ApiClient.calculateEmi(p.toPlainString(), r.toPlainString(), n);
        } catch (Exception offline) {
            // Local exact reducing-balance fallback so calculator works even before backend starts
            res = localCalculate(p, r, n);
            banner.showWarning("Showing local calculation (backend server not reachable).");
        }

        emiCard.updateData(I18n.t("emi.monthly"), FormatUtil.inr(res.monthlyEmi()), res.tenureMonths() + " monthly installments");
        interestCard.updateData(I18n.t("emi.total_interest"), FormatUtil.inr(res.totalInterest()), res.annualInterestRate() + "% p.a. reducing");
        totalCard.updateData(I18n.t("emi.total_repayment"), FormatUtil.inr(res.totalRepayment()), "Principal: " + FormatUtil.inr(res.principal()));

        Map<String, Double> chartData = new LinkedHashMap<>();
        chartData.put("Principal", res.principal().doubleValue());
        chartData.put("Interest", res.totalInterest().doubleValue());
        donut.setData(chartData);

        model.setRowCount(0);
        for (EmiScheduleRow row : res.schedule()) {
            model.addRow(new Object[]{
                    row.installmentNo(),
                    FormatUtil.date(row.dueDate()),
                    FormatUtil.inr(row.openingBalance()),
                    FormatUtil.inr(row.emiAmount()),
                    FormatUtil.inr(row.principalComponent()),
                    FormatUtil.inr(row.interestComponent()),
                    FormatUtil.inr(row.closingBalance())
            });
        }
    }

    private EmiCalculationResponse localCalculate(BigDecimal p, BigDecimal annualRate, int months) {
        MathContext mc = new MathContext(20, RoundingMode.HALF_UP);
        BigDecimal mr = annualRate.divide(new BigDecimal("12"), mc).divide(new BigDecimal("100"), mc);
        BigDecimal emi;
        if (mr.compareTo(BigDecimal.ZERO) == 0) {
            emi = p.divide(BigDecimal.valueOf(months), 2, RoundingMode.HALF_UP);
        } else {
            BigDecimal factor = BigDecimal.ONE.add(mr, mc).pow(months, mc);
            emi = p.multiply(mr, mc).multiply(factor, mc)
                    .divide(factor.subtract(BigDecimal.ONE, mc), 2, RoundingMode.HALF_UP);
        }
        java.util.List<EmiScheduleRow> rows = new java.util.ArrayList<>();
        BigDecimal bal = p.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totInt = BigDecimal.ZERO, totPay = BigDecimal.ZERO;
        LocalDate start = LocalDate.now().plusMonths(1);
        for (int i = 1; i <= months; i++) {
            BigDecimal intr = bal.multiply(mr, mc).setScale(2, RoundingMode.HALF_UP);
            BigDecimal prin = (i == months) ? bal : emi.subtract(intr);
            BigDecimal inst = prin.add(intr);
            BigDecimal close = (i == months) ? BigDecimal.ZERO.setScale(2) : bal.subtract(prin);
            rows.add(new EmiScheduleRow(i, start.plusMonths(i - 1L), bal, inst, prin, intr, close));
            totInt = totInt.add(intr);
            totPay = totPay.add(inst);
            bal = close;
        }
        return new EmiCalculationResponse(p.setScale(2, RoundingMode.HALF_UP), annualRate, months, emi, totInt, totPay, rows);
    }
}
