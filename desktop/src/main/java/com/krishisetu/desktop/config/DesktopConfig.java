package com.krishisetu.desktop.config;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class DesktopConfig {

    private static final Properties PROPS = new Properties();

    static {
        try (InputStream in = DesktopConfig.class.getResourceAsStream("/desktop.properties")) {
            if (in != null) PROPS.load(in);
        } catch (Exception ignored) {}

        Path[] overrides = {
                Path.of("desktop", "config", "desktop.properties"),
                Path.of("config", "desktop.properties"),
                Path.of("desktop.properties")
        };
        for (Path p : overrides) {
            if (Files.isRegularFile(p)) {
                try (InputStream in = Files.newInputStream(p)) {
                    PROPS.load(in);
                    break;
                } catch (Exception ignored) {}
            }
        }
    }

    private DesktopConfig() {}

    public static String getApiBaseUrl() {
        String env = System.getenv("KRISHISETU_API_URL");
        if (env != null && !env.isBlank()) return stripSlash(env.trim());
        return stripSlash(PROPS.getProperty("api.base.url", "http://localhost:8080").trim());
    }

    public static int getTimeoutSeconds() {
        try {
            return Math.max(5, Integer.parseInt(PROPS.getProperty("api.timeout.seconds", "15").trim()));
        } catch (Exception e) {
            return 15;
        }
    }

    public static String getDefaultLanguage() {
        String lang = PROPS.getProperty("ui.default.language", "en").trim();
        return "hi".equalsIgnoreCase(lang) ? "hi" : "en";
    }

    public static String getAppName() {
        return PROPS.getProperty("ui.app.name", "KrishiSetu - Farmer Loan Management System");
    }

    private static String stripSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
