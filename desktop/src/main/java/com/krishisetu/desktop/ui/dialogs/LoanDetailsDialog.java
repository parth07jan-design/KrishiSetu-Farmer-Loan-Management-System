package com.krishisetu.desktop.ui.dialogs;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.model.ApiModels.LoanApplication;
import com.krishisetu.desktop.model.ApiModels.LoanDocument;
import com.krishisetu.desktop.ui.components.RoundedPanel;
import com.krishisetu.desktop.ui.components.StyledButton;
import com.krishisetu.desktop.ui.components.StyledTable;
import com.krishisetu.desktop.ui.theme.Theme;
import com.krishisetu.desktop.util.FormatUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.util.List;

public class LoanDetailsDialog extends JDialog {

    private List<LoanDocument> docs = List.of();
    private final DefaultTableModel docModel = new DefaultTableModel(
            new String[]{"ID", "Type", "Filename", "Size", "Uploaded"}, 0);

    public LoanDetailsDialog(Window owner, Long applicationId, boolean canUpload) {
        super(owner, "Loan Application Details", ModalityType.APPLICATION_MODAL);
        setSize(680, 560);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Theme.CREAM);
        root.setBorder(new EmptyBorder(18, 20, 18, 20));

        RoundedPanel infoCard = new RoundedPanel();
        infoCard.setLayout(new GridLayout(0, 2, 10, 8));
        infoCard.setBorder(new EmptyBorder(16, 18, 16, 18));

        StyledTable docTable = new StyledTable(docModel);

        JPanel docBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        docBtns.setOpaque(false);
        StyledButton downloadBtn = new StyledButton("Download Selected", StyledButton.Variant.SECONDARY);
        downloadBtn.addActionListener(e -> {
            int r = docTable.getSelectedRow();
            if (r < 0) return;
            int mr = docTable.convertRowIndexToModel(r);
            LoanDocument d = docs.get(mr);
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File(d.originalFilename()));
            if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
            try {
                byte[] bytes = ApiClient.downloadDocumentBytes(d.id());
                Files.write(chooser.getSelectedFile().toPath(), bytes);
                JOptionPane.showMessageDialog(this, "Saved document to:\n" + chooser.getSelectedFile().getAbsolutePath());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Download Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        docBtns.add(downloadBtn);

        if (canUpload) {
            StyledButton uploadBtn = new StyledButton("Upload Document", StyledButton.Variant.PRIMARY);
            uploadBtn.addActionListener(e -> {
                String docType = JOptionPane.showInputDialog(this, "Document Type (e.g. AADHAAR, LAND_RECORD, BANK_PASSBOOK):", "LAND_RECORD");
                if (docType == null || docType.isBlank()) return;
                JFileChooser chooser = new JFileChooser();
                if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
                try {
                    ApiClient.uploadDocument(applicationId, docType.trim(), chooser.getSelectedFile());
                    loadDetails(applicationId, infoCard);
                    JOptionPane.showMessageDialog(this, "Document uploaded successfully.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Upload Error", JOptionPane.ERROR_MESSAGE);
                }
            });
            docBtns.add(uploadBtn);
        }

        JPanel docsPanel = new JPanel(new BorderLayout(0, 8));
        docsPanel.setOpaque(false);
        JLabel docTitle = new JLabel("Supporting Documents");
        docTitle.setFont(Theme.heading());
        docTitle.setForeground(Theme.FOREST);
        docsPanel.add(docTitle, BorderLayout.NORTH);
        docsPanel.add(new JScrollPane(docTable), BorderLayout.CENTER);
        docsPanel.add(docBtns, BorderLayout.SOUTH);

        StyledButton closeBtn = new StyledButton("Close", StyledButton.Variant.SECONDARY);
        closeBtn.addActionListener(e -> dispose());
        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.setOpaque(false);
        south.add(closeBtn);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(infoCard, BorderLayout.NORTH);
        center.add(docsPanel, BorderLayout.CENTER);

        root.add(center, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        setContentPane(root);

        loadDetails(applicationId, infoCard);
    }

    private void loadDetails(Long applicationId, JPanel infoCard) {
        try {
            LoanApplication app = ApiClient.getApplication(applicationId);
            setTitle("Application " + app.applicationNo());
            infoCard.removeAll();
            addRow(infoCard, "Application No", app.applicationNo());
            addRow(infoCard, "Status", app.status());
            addRow(infoCard, "Farmer", app.farmerName() + " (" + app.farmerPhone() + ")");
            addRow(infoCard, "Loan Type", FormatUtil.loanTypeLabel(app.loanType()));
            addRow(infoCard, "Requested Amount", FormatUtil.inr(app.requestedAmount()));
            addRow(infoCard, "Sanctioned Amount", app.sanctionedAmount() != null ? FormatUtil.inr(app.sanctionedAmount()) : "—");
            addRow(infoCard, "Interest Rate", app.interestRate() + "% p.a.");
            addRow(infoCard, "Tenure", app.tenureMonths() + " months");
            addRow(infoCard, "Harvest Season", FormatUtil.safe(app.harvestSeason()));
            addRow(infoCard, "Collateral", FormatUtil.safe(app.collateralDetails()));
            addRow(infoCard, "Purpose", app.purpose());
            addRow(infoCard, "Admin Remarks", FormatUtil.safe(app.adminRemarks()));
            addRow(infoCard, "Loan Account No", FormatUtil.safe(app.loanAccountNo()));
            addRow(infoCard, "Applied On", FormatUtil.dateTime(app.createdAt()));
            infoCard.revalidate();
            infoCard.repaint();

            docs = app.documents() != null ? app.documents() : List.of();
            docModel.setRowCount(0);
            for (LoanDocument d : docs) {
                docModel.addRow(new Object[]{
                        d.id(), d.docType(), d.originalFilename(),
                        FormatUtil.fileSize(d.fileSizeBytes()), FormatUtil.dateTime(d.uploadedAt())
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addRow(JPanel grid, String k, String v) {
        JLabel lk = new JLabel(k + ":");
        lk.setFont(Theme.smallBold());
        lk.setForeground(Theme.TEXT_MUTED);
        JLabel lv = new JLabel("<html>" + v + "</html>");
        lv.setFont(Theme.small());
        lv.setForeground(Theme.TEXT_PRIMARY);
        grid.add(lk);
        grid.add(lv);
    }
}
