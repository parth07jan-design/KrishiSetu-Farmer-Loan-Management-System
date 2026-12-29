package com.krishisetu.desktop.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class FormatUtil {
    private static final Locale INDIA = Locale.of("en", "IN");
    private static final NumberFormat INR = NumberFormat.getCurrencyInstance(INDIA);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private FormatUtil() {}

    public static String inr(BigDecimal amount) {
        if (amount == null) return "₹0.00";
        return INR.format(amount);
    }

    public static String inrCompact(BigDecimal amount) {
        if (amount == null) return "₹0";
        double val = amount.doubleValue();
        if (Math.abs(val) >= 1_00_00_000) return String.format("₹%.2f Cr", val / 1_00_00_000.0);
        if (Math.abs(val) >= 1_00_000) return String.format("₹%.2f L", val / 1_00_000.0);
        return inr(amount);
    }

    public static String date(LocalDate d) {
        return d == null ? "—" : d.format(DATE_FMT);
    }

    public static String dateTime(LocalDateTime dt) {
        return dt == null ? "—" : dt.format(DT_FMT);
    }

    public static String safe(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }

    public static String fileSize(Long bytes) {
        if (bytes == null) return "—";
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0));
    }

    public static String loanTypeLabel(String type) {
        if (type == null) return "—";
        return switch (type) {
            case "CROP_LOAN" -> "Crop Loan";
            case "EQUIPMENT_LOAN" -> "Equipment Loan";
            case "IRRIGATION_LOAN" -> "Irrigation Loan";
            case "DAIRY_LIVESTOCK" -> "Dairy & Livestock";
            case "LAND_DEVELOPMENT" -> "Land Development";
            case "SEED_FERTILIZER" -> "Seed & Fertilizer";
            default -> type.replace('_', ' ');
        };
    }
}
