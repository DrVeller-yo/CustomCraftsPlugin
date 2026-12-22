package com.customcrafts.plugin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CommandHandler implements CommandExecutor, TabCompleter {

    private final CustomCraftsPlugin plugin;

    private static final List<String> SUBS = Arrays.asList(
            "help", "reload", "list", "info", "remove", "disable", "result", "input", "web");

    public CommandHandler(CustomCraftsPlugin plugin) {
        this.plugin = plugin;
    }

    private String p(String key, String... rep) {
        return plugin.getConfigManager().prefix() + plugin.getConfigManager().msg(key, rep);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        ConfigManager cfg = plugin.getConfigManager();
        if (args.length == 0) {
            sender.sendMessage(p("invalid-usage", "usage", "/" + label + " help"));
            return true;
        }
        String sub = args[0].toLowerCase();
        switch (sub) {
            case "help":
                sender.sendMessage(cfg.prefix() + "&6CustomCraftsPlugin &7commands:");
                sender.sendMessage(cfg.prefix() + "&e/" + label + " reload &7- перезагрузить конфиг");
                sender.sendMessage(cfg.prefix() + "&e/" + label + " list &7- список рецептов плагина");
                sender.sendMessage(cfg.prefix() + "&e/" + label + " info <key> &7- информация о рецепте");
                sender.sendMessage(cfg.prefix() + "&e/" + label + " remove <key> &7- удалить рецепт");
                sender.sendMessage(cfg.prefix() + "&e/" + label + " result <key> <material> [amount] &7- изменить результат");
                sender.sendMessage(cfg.prefix() + "&e/" + label + " input <key> <material> &7- изменить вход (для печей/камнерезки)");
                sender.sendMessage(cfg.prefix() + "&e/" + label + " web &7- показать адрес веб-интерфейса");
                return true;
            case "reload":
                if (!sender.hasPermission("customcrafts.admin")) {
                    sender.sendMessage(p("no-permission"));
                    return true;
                }
                cfg.reload();
                plugin.getRecipeManager().loadFromConfig();
                if (plugin.getWebServer() != null) {
                    plugin.getWebServer().restart();
                }
                sender.sendMessage(p("reloaded"));
                return true;
            case "list": {
                List<String> keys = plugin.getRecipeManager().listCustomRecipeKeys();
                sender.sendMessage(cfg.prefix() + "&6Рецепты плагина (&e" + keys.size() + "&6):");
                for (String k : keys) sender.sendMessage(cfg.prefix() + "&7- &e" + k);
                // Also count all recipes
                int total = 0;
                java.util.Iterator<org.bukkit.inventory.Recipe> it = org.bukkit.Bukkit.recipeIterator();
                while (it.hasNext()) { it.next(); total++; }
                sender.sendMessage(cfg.prefix() + "&7Всего рецептов на сервере: &f" + total);
                return true;
            }
            case "info": {
                if (args.length < 2) { sender.sendMessage(p("invalid-usage", "usage", "/" + label + " info <key>")); return true; }
                String key = args[1];
                org.bukkit.inventory.Recipe r = plugin.getRecipeManager().getRecipe(key);
                if (r == null) { sender.sendMessage(p("recipe-not-found", "key", key)); return true; }
                sender.sendMessage(cfg.prefix() + cfg.msg("recipe-info-header", "key", key));
                sender.sendMessage(cfg.prefix() + cfg.msg("recipe-info-type", "type", r.getClass().getSimpleName()));
                String resultStr = "unknown";
                int amount = 1;
                if (r instanceof org.bukkit.inventory.CookingRecipe) {
                    org.bukkit.inventory.CookingRecipe cr = (org.bukkit.inventory.CookingRecipe) r;
                    resultStr = cr.getResult().getType().name();
                    amount = cr.getResult().getAmount();
                } else if (r instanceof org.bukkit.inventory.TransmuteRecipe) {
                    resultStr = ((org.bukkit.inventory.TransmuteRecipe) r).getResult().getType().name();
                } else {
                    try {
                        java.lang.reflect.Method m = r.getClass().getMethod("getResult");
                        Object res = m.invoke(r);
                        if (res instanceof org.bukkit.inventory.ItemStack) {
                            resultStr = ((org.bukkit.inventory.ItemStack) res).getType().name();
                            amount = ((org.bukkit.inventory.ItemStack) res).getAmount();
                        }
                    } catch (Exception ignored) { }
                }
                sender.sendMessage(cfg.prefix() + cfg.msg("recipe-info-result", "result", resultStr, "amount", String.valueOf(amount)));
                // input info
                if (r instanceof org.bukkit.inventory.CookingRecipe) {
                    sender.sendMessage(cfg.prefix() + cfg.msg("recipe-info-input", "input", ((org.bukkit.inventory.CookingRecipe) r).getInputChoice().toString()));
                } else if (r instanceof org.bukkit.inventory.StonecuttingRecipe) {
                    sender.sendMessage(cfg.prefix() + cfg.msg("recipe-info-input", "input", ((org.bukkit.inventory.StonecuttingRecipe) r).getInputChoice().toString()));
                }
                return true;
            }
            case "remove":
            case "disable": {
                if (!sender.hasPermission("customcrafts.admin")) { sender.sendMessage(p("no-permission")); return true; }
                if (args.length < 2) { sender.sendMessage(p("invalid-usage", "usage", "/" + label + " remove <key>")); return true; }
                String key = args[1];
                boolean ok = plugin.getRecipeManager().removeRecipe(key);
                if (ok) sender.sendMessage(p("recipe-removed", "key", key));
                else sender.sendMessage(p("recipe-not-found", "key", key));
                return true;
            }
            case "result": {
                if (!sender.hasPermission("customcrafts.admin")) { sender.sendMessage(p("no-permission")); return true; }
                if (args.length < 3) { sender.sendMessage(p("invalid-usage", "usage", "/" + label + " result <key> <material> [amount]")); return true; }
                String key = args[1];
                String mat = args[2];
                int amt = 1;
                if (args.length >= 4) {
                    try { amt = Integer.parseInt(args[3]); } catch (NumberFormatException ignored) {}
                }
                org.bukkit.Material m = plugin.getRecipeManager().parseMaterial(mat);
                if (m == null) { sender.sendMessage(p("invalid-material", "material", mat)); return true; }
                boolean ok = plugin.getRecipeManager().editResult(key, mat, amt);
                if (ok) sender.sendMessage(p("recipe-registered", "key", key));
                else sender.sendMessage(p("recipe-not-found", "key", key));
                return true;
            }
            case "input": {
                if (!sender.hasPermission("customcrafts.admin")) { sender.sendMessage(p("no-permission")); return true; }
                if (args.length < 3) { sender.sendMessage(p("invalid-usage", "usage", "/" + label + " input <key> <material>")); return true; }
                String key = args[1];
                String mat = args[2];
                org.bukkit.Material m = plugin.getRecipeManager().parseMaterial(mat);
                if (m == null) { sender.sendMessage(p("invalid-material", "material", mat)); return true; }
                boolean ok = plugin.getRecipeManager().editCookingInput(key, mat);
                if (ok) sender.sendMessage(p("recipe-registered", "key", key));
                else sender.sendMessage(p("recipe-not-found", "key", key));
                return true;
            }
            case "web": {
                WebServer ws = plugin.getWebServer();
                if (ws == null) { sender.sendMessage(p("web-stopped")); return true; }
                sender.sendMessage(cfg.prefix() + cfg.msg("web-started", "url", ws.getUrl()));
                return true;
            }
            default:
                sender.sendMessage(p("invalid-usage", "usage", "/" + label + " help"));
                return true;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : SUBS) if (s.startsWith(args[0].toLowerCase())) out.add(s);
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("disable") || args[0].equalsIgnoreCase("result") || args[0].equalsIgnoreCase("input"))) {
            for (String k : plugin.getRecipeManager().listCustomRecipeKeys()) if (k.toLowerCase().startsWith(args[1].toLowerCase())) out.add(k);
        }
        return out;
    }
}
