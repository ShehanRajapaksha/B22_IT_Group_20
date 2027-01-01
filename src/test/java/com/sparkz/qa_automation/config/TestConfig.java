package com.sparkz.qa_automation.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Loads test configuration from config/config.properties with support
 * for JVM system property (-Dkey=value) and environment variable overrides.
 */
public final class TestConfig {

    private static final String CONFIG_PATH = "config/config.properties";
    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream is = TestConfig.class.getClassLoader().getResourceAsStream(CONFIG_PATH)) {
            if (is != null) {
                PROPERTIES.load(is);
            } else {
                throw new IllegalStateException("Configuration file not found on classpath: " + CONFIG_PATH);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load configuration from: " + CONFIG_PATH, e);
        }
    }

    private TestConfig() {
    }

    public static String get(String key) {
        String sysProp = System.getProperty(key);
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }
        String envKey = key.toUpperCase().replace('.', '_');
        String envVar = System.getenv(envKey);
        if (envVar != null && !envVar.isBlank()) {
            return envVar.trim();
        }
        return PROPERTIES.getProperty(key, "").trim();
    }

    public static String get(String key, String defaultValue) {
        String value = get(key);
        return value.isBlank() ? defaultValue : value;
    }

    public static int getInt(String key, int defaultValue) {
        String value = get(key);
        return value.isBlank() ? defaultValue : Integer.parseInt(value);
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key);
        return value.isBlank() ? defaultValue : Boolean.parseBoolean(value);
    }

    public static String getBaseUrl() {
        String url = get("base.url", "http://localhost:8080");
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static String getAppBaseUrl() {
        String url = get("app.base.url", getBaseUrl());
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static boolean isWorkbookBaselineEnabled() {
        return getBoolean("workbook.baseline", false);
    }

    public static String getBrowser() {
        return get("browser", "chrome").toLowerCase();
    }

    public static boolean isHeadless() {
        return getBoolean("headless", false);
    }

    public static int getTimeoutSeconds() {
        return getInt("timeout.seconds", 10);
    }

    public static int getPageLoadTimeoutSeconds() {
        return getInt("page.load.timeout.seconds", 20);
    }

    public static String getAdminUsername() {
        return get("admin.username", "admin");
    }

    public static String getAdminPassword() {
        return get("admin.password", "Admin@123");
    }

    public static String getClientUsername() {
        return get("client.username", "user");
    }

    public static String getClientPassword() {
        return get("client.password", "User@123");
    }

    public static String getInactiveClientUsername() {
        return get("inactive.client.username", "m1_inactive");
    }

    public static String getInactiveClientPassword() {
        return get("inactive.client.password", "Inactive@123");
    }

    public static long getInactiveClientIdFallback() {
        return Long.parseLong(get("inactive.client.id", "3"));
    }

    public static long getM1TestPlantId() {
        return Long.parseLong(get("m1.test.plant.id", "2"));
    }

    public static boolean isM1AutoSeedEnabled() {
        return getBoolean("m1.auto.seed", true);
    }
}
