package com.krishisetu.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private final Security security = new Security();
    private final Cors cors = new Cors();
    private final DemoSeed demoSeed = new DemoSeed();
    private final Razorpay razorpay = new Razorpay();
    private final Mail mail = new Mail();
    private final Reminders reminders = new Reminders();
    private final Upload upload = new Upload();

    public Security getSecurity() { return security; }
    public Cors getCors() { return cors; }
    public DemoSeed getDemoSeed() { return demoSeed; }
    public Razorpay getRazorpay() { return razorpay; }
    public Mail getMail() { return mail; }
    public Reminders getReminders() { return reminders; }
    public Upload getUpload() { return upload; }

    public static class Security {
        private String tokenSecret = "";
        private long tokenExpiryHours = 12;

        public String getTokenSecret() { return tokenSecret; }
        public void setTokenSecret(String tokenSecret) { this.tokenSecret = tokenSecret; }
        public long getTokenExpiryHours() { return tokenExpiryHours; }
        public void setTokenExpiryHours(long tokenExpiryHours) { this.tokenExpiryHours = tokenExpiryHours; }
    }

    public static class Cors {
        private String allowedOrigins = "http://localhost:8080,http://127.0.0.1:8080";

        public String getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(String allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class DemoSeed {
        private boolean enabled = true;
        private String adminEmail = "admin@krishisetu.in";
        private String adminPassword = "";
        private String farmerEmail = "farmer@krishisetu.in";
        private String farmerPassword = "";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getAdminEmail() { return adminEmail; }
        public void setAdminEmail(String adminEmail) { this.adminEmail = adminEmail; }
        public String getAdminPassword() { return adminPassword; }
        public void setAdminPassword(String adminPassword) { this.adminPassword = adminPassword; }
        public String getFarmerEmail() { return farmerEmail; }
        public void setFarmerEmail(String farmerEmail) { this.farmerEmail = farmerEmail; }
        public String getFarmerPassword() { return farmerPassword; }
        public void setFarmerPassword(String farmerPassword) { this.farmerPassword = farmerPassword; }
    }

    public static class Razorpay {
        private String keyId = "";
        private String keySecret = "";
        private String currency = "INR";
        private String companyName = "KrishiSetu Farmer Finance";
        private String apiBaseUrl = "https://api.razorpay.com/v1";

        public String getKeyId() { return keyId; }
        public void setKeyId(String keyId) { this.keyId = keyId; }
        public String getKeySecret() { return keySecret; }
        public void setKeySecret(String keySecret) { this.keySecret = keySecret; }
        public String getCurrency() { return currency; }
        public void setCurrency(String currency) { this.currency = currency; }
        public String getCompanyName() { return companyName; }
        public void setCompanyName(String companyName) { this.companyName = companyName; }
        public String getApiBaseUrl() { return apiBaseUrl; }
        public void setApiBaseUrl(String apiBaseUrl) { this.apiBaseUrl = apiBaseUrl; }

        public boolean isConfigured() {
            return keyId != null && !keyId.isBlank()
                    && !keyId.contains("YOUR_")
                    && keySecret != null && !keySecret.isBlank()
                    && !keySecret.contains("YOUR_");
        }
    }

    public static class Mail {
        private String from = "";
        private boolean enabled = true;

        public String getFrom() { return from; }
        public void setFrom(String from) { this.from = from; }
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }

    public static class Reminders {
        private boolean enabled = true;
        private int daysBeforeDue = 3;
        private String cron = "0 0 8 * * *";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public int getDaysBeforeDue() { return daysBeforeDue; }
        public void setDaysBeforeDue(int daysBeforeDue) { this.daysBeforeDue = daysBeforeDue; }
        public String getCron() { return cron; }
        public void setCron(String cron) { this.cron = cron; }
    }

    public static class Upload {
        private String dir = "./uploads";

        public String getDir() { return dir; }
        public void setDir(String dir) { this.dir = dir; }
    }
}
