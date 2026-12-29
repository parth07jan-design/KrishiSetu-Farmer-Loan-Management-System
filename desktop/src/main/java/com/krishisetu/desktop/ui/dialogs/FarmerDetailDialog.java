package com.krishisetu.desktop.ui.dialogs;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.model.ApiModels.FarmerProfile;
import com.krishisetu.desktop.ui.components.RoundedPanel;
import com.krishisetu.desktop.ui.components.StyledButton;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class FarmerDetailDialog extends JDialog {
    public FarmerDetailDialog(Window owner, Long userId, String name) {
        super(owner, "Farmer Profile - " + name, ModalityType.APPLICATION_MODAL);
        setSize(560, 500);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.CREAM);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        RoundedPanel card = new RoundedPanel();
        card.setLayout(new GridLayout(0, 2, 12, 9));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        try {
            FarmerProfile p = ApiClient.getAdminFarmerProfile(userId);
            addRow(card, "Full Name", p.fullName());
            addRow(card, "Email", p.email());
            addRow(card, "Phone", p.phone());
            addRow(card, "Father's Name", FormatUtil.safe(p.fatherName()));
            addRow(card, "Village / District", FormatUtil.safe(p.village()) + ", " + FormatUtil.safe(p.district()));
            addRow(card, "State / Pincode", FormatUtil.safe(p.state()) + " - " + FormatUtil.safe(p.pincode()));
            addRow(card, "Address", FormatUtil.safe(p.address()));
            addRow(card, "Land Area", p.landAreaAcres() != null ? p.landAreaAcres() + " Acres" : "—");
            addRow(card, "Primary Crop", FormatUtil.safe(p.primaryCrop()));
            addRow(card, "Soil Type", FormatUtil.safe(p.soilType()));
            addRow(card, "Annual Income", p.annualIncome() != null ? FormatUtil.inr(p.annualIncome()) : "—");
            addRow(card, "ID Type / Masked", FormatUtil.safe(p.idType()) + " / " + FormatUtil.safe(p.idNumberMasked()));
            addRow(card, "Bank / IFSC", FormatUtil.safe(p.bankName()) + " (" + FormatUtil.safe(p.ifscCode()) + ")");
            addRow(card, "Account (Masked)", FormatUtil.safe(p.bankAccountMasked()));
            addRow(card, "KCC Number", FormatUtil.safe(p.kccNumber()));
        } catch (Exception ex) {
            card.add(new JLabel("Error: " + ex.getMessage()));
        }

        StyledButton close = new StyledButton("Close", StyledButton.Variant.PRIMARY);
        close.addActionListener(e -> dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        south.add(close);

        root.add(new JScrollPane(card), BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void addRow(JPanel p, String k, String v) {
        JLabel lk = new JLabel(k);
        lk.setFont(Theme.smallBold());
        lk.setForeground(Theme.TEXT_MUTED);
        JLabel lv = new JLabel(v);
        lv.setFont(Theme.small());
        lv.setForeground(Theme.TEXT_PRIMARY);
        p.add(lk);
        p.add(lv);
    }
}
