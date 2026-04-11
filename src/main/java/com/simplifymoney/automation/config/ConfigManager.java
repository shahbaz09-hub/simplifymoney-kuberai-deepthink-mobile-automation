package com.simplifymoney.automation.config;

import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * ConfigManager — Singleton utility to load and expose
 * all configuration properties from config.properties.
 *
 * Usage: ConfigManager.get("device.name")
 */
@Slf4j
public class ConfigManager {

    private static volatile ConfigManager instance;
    private final Properties properties = new Properties();

    private ConfigManager() {
        loadProperties();
    }

    public static ConfigManager getInstance() {
        if (instance == null) {
            synchronized (ConfigManager.class) {
                if (instance == null) {
                    instance = new ConfigManager();
                }
            }
        }
        return instance;
    }

    private void loadProperties() {
        try (InputStream input = getClass()
                .getClassLoader()
                .getResourceAsStream("config.properties")) {

            if (input == null) {
                throw new RuntimeException(
                    "config.properties not found in resources. " +
                    "Ensure it exists at src/main/resources/config.properties"
                );
            }
            properties.load(input);
            log.info("Configuration loaded successfully.");

        } catch (IOException e) {
            log.error("Failed to load config.properties: {}", e.getMessage());
            throw new RuntimeException("Configuration load failed.", e);
        }
    }

    /**
     * Retrieve a property value by key.
     *
     * @param key property key from config.properties
     * @return trimmed string value
     * @throws RuntimeException if key is missing
     */
    public String get(String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new RuntimeException(
                "Missing required config property: [" + key + "]. " +
                "Please update src/main/resources/config.properties."
            );
        }
        return value.trim();
    }

    /**
     * Retrieve a property value or fallback when key is absent/blank.
     */
    public String getOrDefault(String key, String defaultValue) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim();
    }

    public int getInt(String key) {
        return Integer.parseInt(get(key));
    }

    public int getIntOrDefault(String key, int defaultValue) {
        return Integer.parseInt(getOrDefault(key, String.valueOf(defaultValue)));
    }

    public boolean getBoolean(String key) {
        return Boolean.parseBoolean(get(key));
    }

    public boolean getBooleanOrDefault(String key, boolean defaultValue) {
        return Boolean.parseBoolean(getOrDefault(key, String.valueOf(defaultValue)));
    }
}
