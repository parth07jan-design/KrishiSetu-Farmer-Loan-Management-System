package com.krishisetu.desktop.ui.farmer;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.LoanApplication;
import com.krishisetu.desktop.model.ApiModels.LoanTypeInfo;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.File;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ApplyLoanPanel extends JPanel {

    private final Runnable onSubmitted;
    private final ToastBanner banner = new ToastBanner();
    private final JComboBox<LoanTypeInfo> typeCombo = new JComboBox<>();
    private final JTextField amountField = new JTextField("100000");
    private final JTextField tenureField = new JTextField("12");
    private final JTextField rateDisplay = new JTextField("7.00%");
    private final JComboBox<String> seasonCombo = new JComboBox<>(new String[]{"Kharif", "Rabi", "Zaid", "Year-Round"});
    private final JTextField collateralField = new JTextField();
    private final JTextArea purposeArea = new JTextArea(4, 30);
    private final JLabel emiPreview = new JLabel("—");
    private final DefaultListModel<File> selectedFilesModel = new DefaultListModel<>();
    private final List<File> selectedFiles = new ArrayList<>();

    public ApplyLoanPanel(Runnable onSubmitted) {
        this.onSubmitted = onSubmitted;
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("loan.apply.title")), BorderLayout.WEST);

        rateDisplay.setEditable(false);
        rateDisplay.setBackground(Theme.CREAM_DARK);

        RoundedPanel formCard = new RoundedPanel();
        formCard.setLayout(new BorderLayout(0, 14));
        formCard.setBorder(new EmptyBorder(22, 24, 22, 24));

        JPanel grid = new JPanel(new GridLayout(3, 2, 16, 12));
        grid.setOpaque(false);
        grid.add(FormFieldBuilder.field(I18n.t("loan.type"), typeCombo));
        grid.add(FormFieldBuilder.field(I18n.t("loan.rate"), rateDisplay));
        grid.add(FormFieldBuilder.field(I18n.t("loan.amount"), amountField));
        grid.add(FormFieldBuilder.field(I18n.t("loan.tenure"), tenureField));
        grid.add(FormFieldBuilder.field(I18n.t("loan.season"), seasonCombo));
        grid.add(FormFieldBuilder.field(I18n.t("loan.collateral"), collateralField));

        purposeArea.setLineWrap(true);
        purposeArea.setWrapStyleWord(true);
        purposeArea.setBorder(new EmptyBorder(8, 10, 8, 10));

        // Live preview card
        RoundedPanel previewCard = new RoundedPanel(12, Theme.SAGE, Theme.EMERALD);
        previewCard.setLayout(new BorderLayout(10, 0));
        previewCard.setBorder(new EmptyBorder(12, 18, 12, 18));
        JLabel prevTitle = new JLabel(I18n.t("loan.emi_preview") + ":");
        prevTitle.setFont(Theme.bodyBold());
        prevTitle.setForeground(Theme.FOREST);
        emiPreview.setFont(Theme.font(Font.BOLD, 22));
        emiPreview.setForeground(Theme.FOREST);
        previewCard.add(prevTitle, BorderLayout.WEST);
        previewCard.add(emiPreview, BorderLayout.EAST);

        // Supporting documents chooser
        RoundedPanel docsCard = new RoundedPanel(12, Theme.CREAM, Theme.BORDER);
        docsCard.setLayout(new BorderLayout(10, 8));
        docsCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        JLabel docTitle = new JLabel(I18n.t("loan.doc.title"));
        docTitle.setFont(Theme.smallBold());
        docTitle.setForeground(Theme.FOREST);
        JList<File> fileList = new JList<>(selectedFilesModel);
        fileList.setVisibleRowCount(3);
        StyledButton addDocBtn = new StyledButton(I18n.t("loan.doc.pick"), StyledButton.Variant.SECONDARY);
        addDocBtn.addActionListener(e -> {
            JFileChooser fc = new JFileChooser();
            fc.setMultiSelectionEnabled(true);
            if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                for (File f : fc.getSelectedFiles()) {
                    selectedFiles.add(f);
                    selectedFilesModel.addElement(f);
                }
            }
        });
        StyledButton clearDocs = new StyledButton("Clear", StyledButton.Variant.GHOST);
        clearDocs.addActionListener(e -> { selectedFiles.clear(); selectedFilesModel.clear(); });
        JPanel docBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        docBtns.setOpaque(false);
        docBtns.add(addDocBtn);
        docBtns.add(clearDocs);
        docsCard.add(docTitle, BorderLayout.NORTH);
        docsCard.add(new JScrollPane(fileList), BorderLayout.CENTER);
        docsCard.add(docBtns, BorderLayout.SOUTH);

        JPanel mid = new JPanel();
        mid.setOpaque(false);
        mid.setLayout(new BoxLayout(mid, BoxLayout.Y_AXIS));
        mid.add(grid);
        mid.add(Box.createVerticalStrut(12));
        mid.add(FormFieldBuilder.field(I18n.t("loan.purpose") + " *", new JScrollPane(purposeArea)));
        mid.add(Box.createVerticalStrut(12));
        mid.add(previewCard);
        mid.add(Box.createVerticalStrut(12));
        mid.add(docsCard);

        StyledButton submitBtn = new StyledButton(I18n.t("loan.submit_btn"), StyledButton.Variant.PRIMARY);
        submitBtn.addActionListener(e -> submitApplication(submitBtn));
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        south.add(submitBtn);

        formCard.add(mid, BorderLayout.CENTER);
        formCard.add(south, BorderLayout.SOUTH);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(formCard), BorderLayout.CENTER);

        typeCombo.addActionListener(e -> {
            LoanTypeInfo sel = (LoanTypeInfo) typeCombo.getSelectedItem();
            if (sel != null) {
                rateDisplay.setText(sel.defaultInterestRate().toPlainString() + "%");
                updatePreview();
            }
        });
        javax.swing.event.DocumentListener dl = new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { updatePreview(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { updatePreview(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { updatePreview(); }
        };
        amountField.getDocument().addDocumentListener(dl);
        tenureField.getDocument().addDocumentListener(dl);

        loadLoanTypes();
    }

    private void loadLoanTypes() {
        new SwingWorker<List<LoanTypeInfo>, Void>() {
            @Override protected List<LoanTypeInfo> doInBackground() {
                return ApiClient.getLoanTypes();
            }
            @Override protected void done() {
                try {
                    typeCombo.removeAllItems();
                    for (LoanTypeInfo info : get()) typeCombo.addItem(info);
                    updatePreview();
                } catch (Exception ex) {
                    banner.showError(ex.getMessage());
                }
            }
        }.execute();
    }

    private void updatePreview() {
        try {
            LoanTypeInfo sel = (LoanTypeInfo) typeCombo.getSelectedItem();
            if (sel == null) return;
            BigDecimal p = new BigDecimal(amountField.getText().trim());
            int n = Integer.parseInt(tenureField.getText().trim());
            if (p.compareTo(BigDecimal.ZERO) <= 0 || n <= 0) { emiPreview.setText("—"); return; }
            MathContext mc = new MathContext(16, RoundingMode.HALF_UP);
            BigDecimal r = sel.defaultInterestRate().divide(new BigDecimal("1200"), mc);
            BigDecimal factor = BigDecimal.ONE.add(r, mc).pow(n, mc);
            BigDecimal emi = p.multiply(r, mc).multiply(factor, mc)
                    .divide(factor.subtract(BigDecimal.ONE, mc), 2, RoundingMode.HALF_UP);
            emiPreview.setText(FormatUtil.inr(emi) + " / month");
        } catch (Exception ignored) {
            emiPreview.setText("—");
        }
    }

    private void submitApplication(StyledButton btn) {
        banner.clear();
        LoanTypeInfo sel = (LoanTypeInfo) typeCombo.getSelectedItem();
        if (sel == null) { banner.showWarning("Please select a loan type."); return; }
        String purpose = purposeArea.getText().trim();
        if (purpose.length() < 10) { banner.showWarning("Please describe the loan purpose (at least 10 characters)."); return; }

        BigDecimal amt;
        int tenure;
        try {
            amt = new BigDecimal(amountField.getText().trim());
            tenure = Integer.parseInt(tenureField.getText().trim());
        } catch (Exception ex) {
            banner.showError("Amount and tenure must be valid numbers.");
            return;
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("loanType", sel.code());
        body.put("requestedAmount", amt);
        body.put("tenureMonths", tenure);
        body.put("purpose", purpose);
        body.put("harvestSeason", String.valueOf(seasonCombo.getSelectedItem()));
        body.put("collateralDetails", collateralField.getText().trim());

        List<File> filesCopy = new ArrayList<>(selectedFiles);
        btn.setEnabled(false);

        new SwingWorker<String, Void>() {
            @Override protected String doInBackground() {
                LoanApplication app = ApiClient.applyForLoan(body);
                int uploaded = 0;
                for (File f : filesCopy) {
                    ApiClient.uploadDocument(app.id(), "SUPPORTING_DOCUMENT", f);
                    uploaded++;
                }
                return app.applicationNo() + (uploaded > 0 ? " (" + uploaded + " document(s) uploaded)" : "");
            }
            @Override protected void done() {
                btn.setEnabled(true);
                try {
                    String ref = get();
                    purposeArea.setText("");
                    collateralField.setText("");
                    selectedFiles.clear();
                    selectedFilesModel.clear();
                    banner.showSuccess("Application submitted successfully! Ref: " + ref);
                    if (onSubmitted != null) onSubmitted.run();
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }
}
