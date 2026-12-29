package com.krishisetu.desktop.i18n;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public final class I18n {

    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();
    private static String currentLang = "en";
    private static final Properties EN = loadProps("/i18n/messages_en.properties");
    private static final Properties HI = loadProps("/i18n/messages_hi.properties");

    private I18n() {}

    private static Properties loadProps(String resourcePath) {
        Properties p = new Properties();
        try (var in = I18n.class.getResourceAsStream(resourcePath)) {
            if (in != null) {
                p.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            System.err.println("Failed to load i18n resource " + resourcePath + ": " + e.getMessage());
        }
        return p;
    }

    public static String getLanguage() {
        return currentLang;
    }

    public static boolean isHindi() {
        return "hi".equalsIgnoreCase(currentLang);
    }

    public static void setLanguage(String lang) {
        String normalized = "hi".equalsIgnoreCase(lang) ? "hi" : "en";
        if (!normalized.equals(currentLang)) {
            currentLang = normalized;
            for (Runnable r : LISTENERS) {
                try { r.run(); } catch (Exception ignored) {}
            }
        }
    }

    public static void toggleLanguage() {
        setLanguage(isHindi() ? "en" : "hi");
    }

    public static void addListener(Runnable listener) {
        LISTENERS.add(listener);
    }

    public static void removeListener(Runnable listener) {
        LISTENERS.remove(listener);
    }

    public static String t(String key) {
        Properties active = isHindi() ? HI : EN;
        String val = active.getProperty(key);
        if (val != null) return val;
        return EN.getProperty(key, key);
    }

    public static String t(String key, String fallback) {
        Properties active = isHindi() ? HI : EN;
        String val = active.getProperty(key);
        if (val != null) return val;
        return EN.getProperty(key, fallback);
    }

    public static Set<String> getEnglishKeys() {
        return EN.stringPropertyNames();
    }

    public static Set<String> getHindiKeys() {
        return HI.stringPropertyNames();
    }
}
