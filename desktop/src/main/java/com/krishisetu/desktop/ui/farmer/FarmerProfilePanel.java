package com.krishisetu.desktop.ui.farmer;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.FarmerProfile;
import com.krishisetu.desktop.ui.components.*;
import com.krishisetu.desktop.ui.theme.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class FarmerProfilePanel extends JPanel {

    private final ToastBanner banner = new ToastBanner();
    private final JTextField fullName = new JTextField();
    private final JTextField phone = new JTextField();
    private final JTextField fatherName = new JTextField();
    private final JTextField village = new JTextField();
    private final JTextField district = new JTextField();
    private final JTextField state = new JTextField();
    private final JTextField pincode = new JTextField();
    private final JTextField address = new JTextField();
    private final JTextField landArea = new JTextField();
    private final JTextField primaryCrop = new JTextField();
    private final JTextField soilType = new JTextField();
    private final JTextField annualIncome = new JTextField();
    private final JComboBox<String> idType = new JComboBox<>(new String[]{"AADHAAR", "PAN", "VOTER_ID", "KISAN_CARD"});
    private final JTextField idNumber = new JTextField();
    private final JTextField bankName = new JTextField();
    private final JTextField accountHolder = new JTextField();
    private final JTextField bankAccount = new JTextField();
    private final JTextField ifsc = new JTextField();
    private final JTextField kcc = new JTextField();

    public FarmerProfilePanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(Theme.CREAM);
        setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("profile.title")), BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        StyledButton refreshBtn = new StyledButton(I18n.t("common.refresh"), StyledButton.Variant.SECONDARY);
        refreshBtn.addActionListener(e -> loadProfile());
        StyledButton saveBtn = new StyledButton(I18n.t("common.save"), StyledButton.Variant.PRIMARY);
        saveBtn.addActionListener(e -> saveProfile(saveBtn));
        btns.add(refreshBtn);
        btns.add(saveBtn);
        head.add(btns, BorderLayout.EAST);

        JPanel sections = new JPanel();
        sections.setOpaque(false);
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));

        RoundedPanel personal = new RoundedPanel();
        personal.setLayout(new BorderLayout(0, 10));
        personal.setBorder(new EmptyBorder(16, 18, 16, 18));
        personal.add(FormFieldBuilder.sectionTitle(I18n.t("profile.personal")), BorderLayout.NORTH);
        JPanel pg = new JPanel(new GridLayout(4, 2, 14, 10));
        pg.setOpaque(false);
        pg.add(FormFieldBuilder.field(I18n.t("auth.full_name"), fullName));
        pg.add(FormFieldBuilder.field(I18n.t("auth.phone"), phone));
        pg.add(FormFieldBuilder.field(I18n.t("profile.father_name"), fatherName));
        pg.add(FormFieldBuilder.field(I18n.t("auth.village"), village));
        pg.add(FormFieldBuilder.field(I18n.t("auth.district"), district));
        pg.add(FormFieldBuilder.field(I18n.t("auth.state"), state));
        pg.add(FormFieldBuilder.field(I18n.t("profile.pincode"), pincode));
        pg.add(FormFieldBuilder.field(I18n.t("profile.address"), address));
        personal.add(pg, BorderLayout.CENTER);

        RoundedPanel farm = new RoundedPanel();
        farm.setLayout(new BorderLayout(0, 10));
        farm.setBorder(new EmptyBorder(16, 18, 16, 18));
        farm.add(FormFieldBuilder.sectionTitle(I18n.t("profile.farm")), BorderLayout.NORTH);
        JPanel fg = new JPanel(new GridLayout(2, 2, 14, 10));
        fg.setOpaque(false);
        fg.add(FormFieldBuilder.field(I18n.t("profile.land_area"), landArea));
        fg.add(FormFieldBuilder.field(I18n.t("profile.primary_crop"), primaryCrop));
        fg.add(FormFieldBuilder.field(I18n.t("profile.soil_type"), soilType));
        fg.add(FormFieldBuilder.field(I18n.t("profile.annual_income"), annualIncome));
        farm.add(fg, BorderLayout.CENTER);

        RoundedPanel bank = new RoundedPanel();
        bank.setLayout(new BorderLayout(0, 10));
        bank.setBorder(new EmptyBorder(16, 18, 16, 18));
        bank.add(FormFieldBuilder.sectionTitle(I18n.t("profile.bank")), BorderLayout.NORTH);
        JPanel bg = new JPanel(new GridLayout(4, 2, 14, 10));
        bg.setOpaque(false);
        bg.add(FormFieldBuilder.field(I18n.t("profile.id_type"), idType));
        bg.add(FormFieldBuilder.field(I18n.t("profile.id_number"), idNumber));
        bg.add(FormFieldBuilder.field(I18n.t("profile.bank_name"), bankName));
        bg.add(FormFieldBuilder.field(I18n.t("profile.account_holder"), accountHolder));
        bg.add(FormFieldBuilder.field(I18n.t("profile.bank_account"), bankAccount));
        bg.add(FormFieldBuilder.field(I18n.t("profile.ifsc"), ifsc));
        bg.add(FormFieldBuilder.field(I18n.t("profile.kcc"), kcc));
        bank.add(bg, BorderLayout.CENTER);

        sections.add(personal);
        sections.add(Box.createVerticalStrut(12));
        sections.add(farm);
        sections.add(Box.createVerticalStrut(12));
        sections.add(bank);

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(head);
        top.add(Box.createVerticalStrut(8));
        top.add(banner);

        JScrollPane scroll = new JScrollPane(sections);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        add(top, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        loadProfile();
    }

    public void loadProfile() {
        banner.clear();
        new SwingWorker<FarmerProfile, Void>() {
            @Override protected FarmerProfile doInBackground() {
                return ApiClient.getFarmerProfile();
            }
            @Override protected void done() {
                try {
                    FarmerProfile p = get();
                    fullName.setText(nn(p.fullName()));
                    phone.setText(nn(p.phone()));
                    fatherName.setText(nn(p.fatherName()));
                    village.setText(nn(p.village()));
                    district.setText(nn(p.district()));
                    state.setText(nn(p.state()));
                    pincode.setText(nn(p.pincode()));
                    address.setText(nn(p.address()));
                    landArea.setText(p.landAreaAcres() != null ? p.landAreaAcres().toPlainString() : "");
                    primaryCrop.setText(nn(p.primaryCrop()));
                    soilType.setText(nn(p.soilType()));
                    annualIncome.setText(p.annualIncome() != null ? p.annualIncome().toPlainString() : "");
                    if (p.idType() != null) idType.setSelectedItem(p.idType());
                    idNumber.setText(nn(p.idNumberMasked()));
                    bankName.setText(nn(p.bankName()));
                    accountHolder.setText(nn(p.accountHolder()));
                    bankAccount.setText(nn(p.bankAccountMasked()));
                    ifsc.setText(nn(p.ifscCode()));
                    kcc.setText(nn(p.kccNumber()));
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private void saveProfile(StyledButton btn) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", fullName.getText().trim());
        body.put("phone", phone.getText().trim());
        body.put("fatherName", fatherName.getText().trim());
        body.put("village", village.getText().trim());
        body.put("district", district.getText().trim());
        body.put("state", state.getText().trim());
        body.put("pincode", pincode.getText().trim());
        body.put("address", address.getText().trim());
        body.put("primaryCrop", primaryCrop.getText().trim());
        body.put("soilType", soilType.getText().trim());
        body.put("idType", String.valueOf(idType.getSelectedItem()));
        body.put("bankName", bankName.getText().trim());
        body.put("accountHolder", accountHolder.getText().trim());
        body.put("ifscCode", ifsc.getText().trim().toUpperCase());
        body.put("kccNumber", kcc.getText().trim());

        try {
            if (!landArea.getText().isBlank()) body.put("landAreaAcres", new BigDecimal(landArea.getText().trim()));
            if (!annualIncome.getText().isBlank()) body.put("annualIncome", new BigDecimal(annualIncome.getText().trim()));
        } catch (Exception ex) {
            banner.showError("Land area and annual income must be valid numbers.");
            return;
        }
        String idVal = idNumber.getText().trim();
        if (!idVal.isEmpty() && !idVal.startsWith("XXXX")) body.put("idNumber", idVal);
        String acctVal = bankAccount.getText().trim();
        if (!acctVal.isEmpty() && !acctVal.startsWith("XXXX")) body.put("bankAccountNumber", acctVal);

        btn.setEnabled(false);
        new SwingWorker<FarmerProfile, Void>() {
            @Override protected FarmerProfile doInBackground() {
                return ApiClient.updateFarmerProfile(body);
            }
            @Override protected void done() {
                btn.setEnabled(true);
                try {
                    FarmerProfile updated = get();
                    idNumber.setText(nn(updated.idNumberMasked()));
                    bankAccount.setText(nn(updated.bankAccountMasked()));
                    banner.showSuccess("Farmer profile saved successfully. Sensitive IDs are securely masked.");
                } catch (Exception ex) {
                    banner.showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                }
            }
        }.execute();
    }

    private String nn(String s) { return s == null ? "" : s; }
}
