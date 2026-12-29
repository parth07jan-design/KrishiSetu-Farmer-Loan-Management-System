package com.krishisetu.desktop.util;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public final class ExportUtil {
    private ExportUtil() {}

    public static void exportTableToCsv(Component parent, JTable table, String defaultFileName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(defaultFileName.endsWith(".csv") ? defaultFileName : defaultFileName + ".csv"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        TableModel model = table.getModel();
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // UTF-8 BOM so Excel displays Hindi & Rupee symbol properly

        for (int c = 0; c < model.getColumnCount(); c++) {
            if (c > 0) sb.append(',');
            sb.append(csvCell(model.getColumnName(c)));
        }
        sb.append('\n');

        for (int r = 0; r < model.getRowCount(); r++) {
            for (int c = 0; c < model.getColumnCount(); c++) {
                if (c > 0) sb.append(',');
                Object v = model.getValueAt(r, c);
                sb.append(csvCell(v == null ? "" : v.toString()));
            }
            sb.append('\n');
        }

        try {
            Files.writeString(file.toPath(), sb.toString(), StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(parent, "Exported successfully to:\n" + file.getAbsolutePath(),
                    "CSV Export", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(parent, "Failed to export CSV: " + e.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void saveHtmlAndOpen(Component parent, String html, String defaultFileName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(defaultFileName.endsWith(".html") ? defaultFileName : defaultFileName + ".html"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        try {
            Files.writeString(file.toPath(), html, StandardCharsets.UTF_8);
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(file.toURI());
            } else {
                JOptionPane.showMessageDialog(parent, "Saved report to:\n" + file.getAbsolutePath());
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent, "Failed to save/open report: " + e.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static String tableToHtmlReport(String title, String subtitle, JTable table) {
        TableModel m = table.getModel();
        StringBuilder sb = new StringBuilder();
        sb.append("""
                <!DOCTYPE html><html lang="en"><head><meta charset="UTF-8"/>
                <title>%s</title>
                <style>
                  body { font-family:'Segoe UI',sans-serif; margin:32px; color:#1B4332; background:#FAF8F2; }
                  .header { background:#1B4332; color:#fff; padding:20px 26px; border-radius:10px; margin-bottom:20px; }
                  h1 { margin:0; font-size:22px; } p { margin:4px 0 0; opacity:.85; font-size:13px; }
                  table { width:100%%; border-collapse:collapse; background:#fff; border-radius:8px; overflow:hidden; box-shadow:0 2px 8px rgba(0,0,0,.06); }
                  th { background:#2D6A4F; color:#fff; padding:10px 12px; text-align:left; font-size:12px; }
                  td { padding:9px 12px; border-bottom:1px solid #E6E2D8; font-size:12px; }
                  tr:nth-child(even) td { background:#FAF8F2; }
                  .print { margin-top:16px; }
                  @media print { .print { display:none; } body { background:#fff; margin:10px; } }
                </style></head><body>
                <div class="header"><h1>%s</h1><p>%s</p></div>
                <table><thead><tr>
                """.formatted(esc(title), esc(title), esc(subtitle)));
        for (int c = 0; c < m.getColumnCount(); c++) {
            sb.append("<th>").append(esc(m.getColumnName(c))).append("</th>");
        }
        sb.append("</tr></thead><tbody>");
        for (int r = 0; r < m.getRowCount(); r++) {
            sb.append("<tr>");
            for (int c = 0; c < m.getColumnCount(); c++) {
                Object v = m.getValueAt(r, c);
                sb.append("<td>").append(esc(v == null ? "" : v.toString())).append("</td>");
            }
            sb.append("</tr>");
        }
        sb.append("</tbody></table><div class='print'><button onclick='window.print()'>Print Report</button></div></body></html>");
        return sb.toString();
    }

    private static String csvCell(String s) {
        String cleaned = s.replace("\"", "\"\"");
        if (cleaned.contains(",") || cleaned.contains("\"") || cleaned.contains("\n")) {
            return "\"" + cleaned + "\"";
        }
        return cleaned;
    }

    public static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
