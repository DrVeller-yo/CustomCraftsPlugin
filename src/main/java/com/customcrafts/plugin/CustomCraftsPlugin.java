package com.customcrafts.plugin;

import org.bukkit.plugin.java.JavaPlugin;

public final class CustomCraftsPlugin extends JavaPlugin {

    private static CustomCraftsPlugin instance;
    private ConfigManager configManager;
    private RecipeManager recipeManager;
    private WebServer webServer;
    private CommandHandler commandHandler;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        configManager = new ConfigManager(this);
        recipeManager = new RecipeManager(this);
        commandHandler = new CommandHandler(this);
        getCommand("customcrafts").setExecutor(commandHandler);
        getCommand("customcrafts").setTabCompleter(commandHandler);

        if (configManager.isWebEnabled()) {
            webServer = new WebServer(this);
            webServer.start();
        }

        if (configManager.isAutoRegister()) {
            recipeManager.loadFromConfig();
        }

        getLogger().info("CustomCraftsPlugin enabled.");
    }

    @Override
    public void onDisable() {
        if (webServer != null) {
            webServer.stop();
        }
        if (recipeManager != null) {
            recipeManager.removeAllCustomRecipes();
        }
        getLogger().info("CustomCraftsPlugin disabled.");
    }

    public static CustomCraftsPlugin getInstance() {
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public RecipeManager getRecipeManager() {
        return recipeManager;
    }

    public WebServer getWebServer() {
        return webServer;
    }

    public CommandHandler getCommandHandler() {
        return commandHandler;
    }
}
