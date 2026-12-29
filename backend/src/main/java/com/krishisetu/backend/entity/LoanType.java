package com.krishisetu.backend.entity;

import java.math.BigDecimal;

public enum LoanType {
    CROP_LOAN("Crop Loan", "फसल ऋण", new BigDecimal("7.00")),
    EQUIPMENT_LOAN("Equipment Loan", "कृषि उपकरण ऋण", new BigDecimal("9.50")),
    IRRIGATION_LOAN("Irrigation Loan", "सिंचाई ऋण", new BigDecimal("8.25")),
    DAIRY_LIVESTOCK("Dairy & Livestock Loan", "डेयरी और पशुपालन ऋण", new BigDecimal("8.75")),
    LAND_DEVELOPMENT("Land Development Loan", "भूमि विकास ऋण", new BigDecimal("9.00")),
    SEED_FERTILIZER("Seed & Fertilizer Loan", "बीज एवं उर्वरक ऋण", new BigDecimal("7.50"));

    private final String labelEn;
    private final String labelHi;
    private final BigDecimal defaultInterestRate;

    LoanType(String labelEn, String labelHi, BigDecimal defaultInterestRate) {
        this.labelEn = labelEn;
        this.labelHi = labelHi;
        this.defaultInterestRate = defaultInterestRate;
    }

    public String getLabelEn() { return labelEn; }
    public String getLabelHi() { return labelHi; }
    public BigDecimal getDefaultInterestRate() { return defaultInterestRate; }
}
