package com.customcrafts.plugin;

import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class ConfigManager {

    private final CustomCraftsPlugin plugin;
    private FileConfiguration config;

    public ConfigManager(CustomCraftsPlugin plugin) {
        this.plugin = plugin;
        this.config = plugin.getConfig();
    }

    public void reload() {
        plugin.reloadConfig();
        this.config = plugin.getConfig();
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public boolean isDebug() {
        return config.getBoolean("settings.debug", false);
    }

    public String getLanguage() {
        return config.getString("settings.language", "ru");
    }

    public boolean isWebEnabled() {
        return config.getBoolean("settings.web-enabled", true);
    }

    public String getWebHost() {
        return config.getString("settings.web-host", "0.0.0.0");
    }

    public int getWebPort() {
        return config.getInt("settings.web-port", 8080);
    }

    public boolean isAutoRegister() {
        return config.getBoolean("settings.auto-register-recipes", true);
    }

    public boolean isRemoveMissingOnReload() {
        return config.getBoolean("settings.remove-missing-on-reload", false);
    }

    public String getRecipeKeyPrefix() {
        return config.getString("settings.recipe-key-prefix", "customcrafts");
    }

    public ConfigurationSection getMessagesSection() {
        return config.getConfigurationSection("messages");
    }

    public String msg(String key, String... replacements) {
        String value = config.getString("messages." + key, key);
        if (key.equals("prefix")) {
            value = config.getString("messages.prefix", "");
        }
        String result = ChatColor.translateAlternateColorCodes('&', value);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            result = result.replace("{" + replacements[i] + "}", replacements[i + 1]);
        }
        return result;
    }

    public String rawMsg(String key, String... replacements) {
        String value = config.getString("messages." + key, key);
        String result = ChatColor.translateAlternateColorCodes('&', value);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            result = result.replace("{" + replacements[i] + "}", replacements[i + 1]);
        }
        return result;
    }

    public String prefix() {
        return ChatColor.translateAlternateColorCodes('&', config.getString("messages.prefix", ""));
    }

    public ConfigurationSection getRecipesSection() {
        return config.getConfigurationSection("recipes") == null ? null : config.getConfigurationSection("recipes");
    }
}
