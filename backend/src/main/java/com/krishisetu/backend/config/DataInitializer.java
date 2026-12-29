package com.krishisetu.backend.config;

import com.krishisetu.backend.entity.*;
import com.krishisetu.backend.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AppProperties properties;
    private final UserRepository userRepository;
    private final FarmerProfileRepository profileRepository;
    private final AppSettingRepository settingRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(AppProperties properties,
                           UserRepository userRepository,
                           FarmerProfileRepository profileRepository,
                           AppSettingRepository settingRepository,
                           PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.settingRepository = settingRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedDefaultSettings();
        if (!properties.getDemoSeed().isEnabled()) {
            return;
        }
        seedAdmin();
        seedFarmer();
    }

    private void seedDefaultSettings() {
        ensureSetting("reminders.enabled", "true", "Enable automated upcoming and overdue EMI reminders");
        ensureSetting("reminders.days_before_due", "3", "Days before due date to send upcoming EMI reminder");
        ensureSetting("reminders.email_enabled", "true", "Send email reminders via SMTP when configured");
        ensureSetting("reminders.cron", "0 0 8 * * *", "Default daily reminder schedule");
        ensureSetting("loans.late_fee_percent_monthly", "1.0", "Indicative monthly late fee percentage");
    }

    private void ensureSetting(String key, String value, String desc) {
        if (!settingRepository.existsById(key)) {
            settingRepository.save(new AppSetting(key, value, desc));
        }
    }

    private void seedAdmin() {
        String email = properties.getDemoSeed().getAdminEmail();
        String pass = properties.getDemoSeed().getAdminPassword();
        if (email == null || email.isBlank() || pass == null || pass.isBlank()) return;
        if (userRepository.existsByEmailIgnoreCase(email)) return;

        User admin = new User();
        admin.setFullName("System Administrator");
        admin.setEmail(email.trim().toLowerCase());
        admin.setPhone("9000000001");
        admin.setPasswordHash(passwordEncoder.encode(pass));
        admin.setRole(Role.ADMIN);
        admin.setLanguagePref("en");
        admin.setActive(true);
        userRepository.save(admin);
        log.info("Seeded demo ADMIN account: {} (set DEMO_SEED_ENABLED=false in production)", email);
    }

    private void seedFarmer() {
        String email = properties.getDemoSeed().getFarmerEmail();
        String pass = properties.getDemoSeed().getFarmerPassword();
        if (email == null || email.isBlank() || pass == null || pass.isBlank()) return;
        if (userRepository.existsByEmailIgnoreCase(email)) return;

        User farmer = new User();
        farmer.setFullName("Ramesh Kumar");
        farmer.setEmail(email.trim().toLowerCase());
        farmer.setPhone("9876543210");
        farmer.setPasswordHash(passwordEncoder.encode(pass));
        farmer.setRole(Role.FARMER);
        farmer.setLanguagePref("en");
        farmer.setActive(true);
        farmer = userRepository.save(farmer);

        FarmerProfile profile = new FarmerProfile();
        profile.setUser(farmer);
        profile.setFatherName("Suresh Kumar");
        profile.setVillage("Ramgarh");
        profile.setDistrict("Nashik");
        profile.setState("Maharashtra");
        profile.setPincode("422001");
        profile.setAddress("Plot 14, Near Gram Panchayat, Ramgarh");
        profile.setLandAreaAcres(new BigDecimal("4.50"));
        profile.setPrimaryCrop("Wheat & Onion");
        profile.setSoilType("Black Cotton");
        profile.setAnnualIncome(new BigDecimal("280000.00"));
        profile.setIdType("AADHAAR");
        profile.setIdNumberMasked("XXXX-XXXX-4321");
        profile.setBankName("State Bank of India");
        profile.setAccountHolder("Ramesh Kumar");
        profile.setBankAccountMasked("XXXX-XXXX-7890");
        profile.setIfscCode("SBIN0001234");
        profile.setKccNumber("KCC-MH-2026-001");
        profileRepository.save(profile);

        log.info("Seeded demo FARMER account: {} (set DEMO_SEED_ENABLED=false in production)", email);
    }
}
