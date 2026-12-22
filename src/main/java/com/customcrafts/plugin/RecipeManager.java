package com.customcrafts.plugin;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.CampfireRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.SmithingTransformRecipe;
import org.bukkit.inventory.StonecuttingRecipe;
import org.bukkit.inventory.TransmuteRecipe;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.SmokingRecipe;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class RecipeManager {

    private final CustomCraftsPlugin plugin;
    private final Set<NamespacedKey> customKeys = new HashSet<>();

    public RecipeManager(CustomCraftsPlugin plugin) {
        this.plugin = plugin;
    }

    public void loadFromConfig() {
        if (plugin.getConfigManager().isRemoveMissingOnReload()) {
            removeAllCustomRecipes();
        }
        List<Map<?, ?>> list = plugin.getConfig().getMapList("recipes");
        for (Map<?, ?> raw : list) {
            Map<String, Object> map = new java.util.HashMap<>();
            for (Map.Entry<?, ?> e : raw.entrySet()) {
                map.put(String.valueOf(e.getKey()), e.getValue());
            }
            RecipeDefinition def = RecipeDefinition.fromMap(map);
            if (def.key == null || def.key.isEmpty()) continue;
            register(def);
        }
    }

    public boolean register(RecipeDefinition def) {
        if (def.key == null || def.key.isEmpty()) return false;
        String prefix = plugin.getConfigManager().getRecipeKeyPrefix();
        String fullKey = def.key.contains(":") ? def.key : prefix + ":" + def.key;
        // NamespacedKey format: namespace:key, namespace must be valid.
        String namespace = fullKey.contains(":") ? fullKey.split(":", 2)[0] : plugin.getName().toLowerCase();
        String path = fullKey.contains(":") ? fullKey.split(":", 2)[1] : fullKey;
        namespace = sanitizeNamespace(namespace);
        path = sanitizePath(path);
        NamespacedKey key = new NamespacedKey(plugin, path);
        // If namespace not plugin, create with plugin still? NamespacedKey constructor with plugin uses plugin name. Use manual reflection? Bukkit supports new NamespacedKey(plugin, key). Namespace becomes plugin name. To allow custom namespace, use NamespacedKey.fromString? 
        // We'll just use plugin namespace for all; path can include prefix.
        key = new NamespacedKey(plugin, path);

        Material resultMat = parseMaterial(def.result);
        if (resultMat == null) {
            plugin.getLogger().warning("Unknown result material: " + def.result);
            return false;
        }
        ItemStack resultStack = new ItemStack(resultMat, Math.max(1, def.amount));

        // Remove existing
        Bukkit.removeRecipe(key);

        String type = def.type == null ? "shaped" : def.type.toLowerCase();
        boolean ok = false;
        try {
            switch (type) {
                case "shaped": {
                    ShapedRecipe r = new ShapedRecipe(key, resultStack);
                    if (!def.shape.isEmpty()) r.shape(def.shape.toArray(new String[0]));
                    for (Map.Entry<String, String> e : def.ingredients.entrySet()) {
                        char c = e.getKey().isEmpty() ? ' ' : e.getKey().charAt(0);
                        Material m = parseMaterial(e.getValue());
                        if (m != null) r.setIngredient(c, m);
                    }
                    if (!def.group.isEmpty()) r.setGroup(def.group);
                    ok = Bukkit.addRecipe(r);
                    break;
                }
                case "shapeless": {
                    ShapelessRecipe r = new ShapelessRecipe(key, resultStack);
                    for (String mname : def.ingredientList) {
                        Material m = parseMaterial(mname);
                        if (m != null) r.addIngredient(m);
                    }
                    if (!def.group.isEmpty()) r.setGroup(def.group);
                    // ShapelessRecipe has setGroup? yes via CraftingRecipe? check. If not, ignore.
                    ok = Bukkit.addRecipe(r);
                    break;
                }
                case "furnace": {
                    Material in = parseMaterial(def.input);
                    if (in == null) { plugin.getLogger().warning("Unknown input: " + def.input); return false; }
                    FurnaceRecipe r = new FurnaceRecipe(key, resultStack, in, def.experience, def.cookingTime);
                    if (!def.group.isEmpty()) r.setGroup(def.group);
                    ok = Bukkit.addRecipe(r);
                    break;
                }
                case "blasting": {
                    Material in = parseMaterial(def.input);
                    if (in == null) return false;
                    BlastingRecipe r = new BlastingRecipe(key, resultStack, in, def.experience, def.cookingTime);
                    if (!def.group.isEmpty()) r.setGroup(def.group);
                    ok = Bukkit.addRecipe(r);
                    break;
                }
                case "smoking": {
                    Material in = parseMaterial(def.input);
                    if (in == null) return false;
                    SmokingRecipe r = new SmokingRecipe(key, resultStack, in, def.experience, def.cookingTime);
                    if (!def.group.isEmpty()) r.setGroup(def.group);
                    ok = Bukkit.addRecipe(r);
                    break;
                }
                case "campfire": {
                    Material in = parseMaterial(def.input);
                    if (in == null) return false;
                    CampfireRecipe r = new CampfireRecipe(key, resultStack, in, def.experience, def.cookingTime);
                    if (!def.group.isEmpty()) r.setGroup(def.group);
                    ok = Bukkit.addRecipe(r);
                    break;
                }
                case "stonecutting": {
                    Material in = parseMaterial(def.input);
                    if (in == null) return false;
                    StonecuttingRecipe r = new StonecuttingRecipe(key, resultStack, in);
                    if (!def.group.isEmpty()) r.setGroup(def.group);
                    ok = Bukkit.addRecipe(r);
                    break;
                }
                case "smithing_transform": {
                    RecipeChoice template = materialChoice(def.template);
                    RecipeChoice base = materialChoice(def.base);
                    RecipeChoice addition = materialChoice(def.addition);
                    if (template == null || base == null || addition == null) return false;
                    SmithingTransformRecipe r = new SmithingTransformRecipe(key, resultStack, template, base, addition);
                    ok = Bukkit.addRecipe(r);
                    break;
                }
                case "transmute": {
                    Material inputMat = parseMaterial(def.transmuteInput);
                    Material materialMat = parseMaterial(def.transmuteMaterial);
                    if (inputMat == null) return false; // input choice needs material
                    RecipeChoice inputChoice = materialChoice(def.transmuteInput);
                    RecipeChoice materialChoice = materialChoice(def.transmuteMaterial);
                    if (inputChoice == null || materialChoice == null) return false;
                    TransmuteRecipe r = new TransmuteRecipe(key, resultMat, inputChoice, materialChoice);
                    ok = Bukkit.addRecipe(r);
                    break;
                }
                default:
                    plugin.getLogger().warning("Unknown recipe type: " + type);
                    return false;
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to register recipe " + def.key + ": " + e.getMessage());
            return false;
        }

        if (ok) {
            customKeys.add(key);
            plugin.getLogger().info("Registered recipe: " + key);
        } else {
            plugin.getLogger().warning("Bukkit.addRecipe returned false for " + key);
        }
        return ok;
    }

    private RecipeChoice materialChoice(String name) {
        Material m = parseMaterial(name);
        if (m == null) return null;
        return new RecipeChoice.MaterialChoice(m);
    }

    public Material parseMaterial(String name) {
        if (name == null) return null;
        String n = name.trim().toUpperCase().replace(" ", "_");
        try {
            return Material.valueOf(n);
        } catch (IllegalArgumentException e) {
            return Material.matchMaterial(n);
        }
    }

    public boolean removeRecipe(String keyStr) {
        NamespacedKey key = keyFromString(keyStr);
        boolean removed = Bukkit.removeRecipe(key);
        if (removed) customKeys.remove(key);
        return removed;
    }

    public void removeAllCustomRecipes() {
        for (NamespacedKey k : new HashSet<>(customKeys)) {
            Bukkit.removeRecipe(k);
        }
        customKeys.clear();
    }

    public Set<NamespacedKey> getCustomKeys() {
        return new HashSet<>(customKeys);
    }

    public Recipe getRecipe(String keyStr) {
        return Bukkit.getRecipe(keyFromString(keyStr));
    }

    public NamespacedKey keyFromString(String keyStr) {
        if (keyStr.contains(":")) {
            String[] parts = keyStr.split(":", 2);
            // NamespacedKey constructor with plugin ignores namespace, but fromString can use any? Use plugin namespace fallback.
            return new NamespacedKey(plugin, parts[1]);
        }
        return new NamespacedKey(plugin, keyStr);
    }

    public List<String> listCustomRecipeKeys() {
        List<String> out = new ArrayList<>();
        for (NamespacedKey k : customKeys) out.add(k.toString());
        return out;
    }

    // Editing helpers
    public boolean editResult(String keyStr, String materialName, int amount) {
        Recipe old = getRecipe(keyStr);
        if (old == null) return false;
        Material mat = parseMaterial(materialName);
        if (mat == null) return false;
        ItemStack newResult = new ItemStack(mat, Math.max(1, amount));
        NamespacedKey key = keyFromString(keyStr);
        // Reconstruct based on type
        Recipe replacement = reconstructWithResult(old, key, newResult);
        if (replacement == null) return false;
        Bukkit.removeRecipe(key);
        boolean ok = Bukkit.addRecipe(replacement);
        if (ok) customKeys.add(key);
        return ok;
    }

    private Recipe reconstructWithResult(Recipe old, NamespacedKey key, ItemStack newResult) {
        if (old instanceof ShapedRecipe) {
            ShapedRecipe r = (ShapedRecipe) old;
            ShapedRecipe nr = new ShapedRecipe(key, newResult);
            nr.shape(r.getShape());
            for (Map.Entry<Character, RecipeChoice> e : r.getChoiceMap().entrySet()) {
                nr.setIngredient(e.getKey(), e.getValue());
            }
            try { nr.setGroup(r.getGroup()); } catch (Exception ignored) {}
            return nr;
        }
        if (old instanceof ShapelessRecipe) {
            ShapelessRecipe r = (ShapelessRecipe) old;
            ShapelessRecipe nr = new ShapelessRecipe(key, newResult);
            for (RecipeChoice c : r.getChoiceList()) nr.addIngredient(c);
            try { nr.setGroup(r.getGroup()); } catch (Exception ignored) {}
            return nr;
        }
        if (old instanceof FurnaceRecipe) {
            FurnaceRecipe r = (FurnaceRecipe) old;
            return new FurnaceRecipe(key, newResult, r.getInputChoice(), r.getExperience(), r.getCookingTime());
        }
        if (old instanceof BlastingRecipe) {
            BlastingRecipe r = (BlastingRecipe) old;
            return new BlastingRecipe(key, newResult, r.getInputChoice(), r.getExperience(), r.getCookingTime());
        }
        if (old instanceof SmokingRecipe) {
            SmokingRecipe r = (SmokingRecipe) old;
            return new SmokingRecipe(key, newResult, r.getInputChoice(), r.getExperience(), r.getCookingTime());
        }
        if (old instanceof CampfireRecipe) {
            CampfireRecipe r = (CampfireRecipe) old;
            return new CampfireRecipe(key, newResult, r.getInputChoice(), r.getExperience(), r.getCookingTime());
        }
        if (old instanceof StonecuttingRecipe) {
            StonecuttingRecipe r = (StonecuttingRecipe) old;
            StonecuttingRecipe nr = new StonecuttingRecipe(key, newResult, r.getInputChoice());
            try { nr.setGroup(r.getGroup()); } catch (Exception ignored) {}
            return nr;
        }
        if (old instanceof SmithingTransformRecipe) {
            SmithingTransformRecipe r = (SmithingTransformRecipe) old;
            return new SmithingTransformRecipe(key, newResult, r.getTemplate(), r.getBase(), r.getAddition());
        }
        // Transmute result type is Material; handle amount? ignore amount (result material only)
        if (old instanceof TransmuteRecipe) {
            TransmuteRecipe r = (TransmuteRecipe) old;
            return new TransmuteRecipe(key, newResult.getType(), r.getInput(), r.getMaterial());
        }
        return null;
    }

    public boolean editCookingInput(String keyStr, String materialName) {
        Recipe old = getRecipe(keyStr);
        if (!(old instanceof FurnaceRecipe) && !(old instanceof BlastingRecipe) && !(old instanceof SmokingRecipe) && !(old instanceof CampfireRecipe) && !(old instanceof StonecuttingRecipe)) return false;
        Material mat = parseMaterial(materialName);
        if (mat == null) return false;
        NamespacedKey key = keyFromString(keyStr);
        Recipe replacement = null;
        if (old instanceof FurnaceRecipe) {
            FurnaceRecipe r = (FurnaceRecipe) old;
            replacement = new FurnaceRecipe(key, r.getResult(), mat, r.getExperience(), r.getCookingTime());
        } else if (old instanceof BlastingRecipe) {
            BlastingRecipe r = (BlastingRecipe) old;
            replacement = new BlastingRecipe(key, r.getResult(), mat, r.getExperience(), r.getCookingTime());
        } else if (old instanceof SmokingRecipe) {
            SmokingRecipe r = (SmokingRecipe) old;
            replacement = new SmokingRecipe(key, r.getResult(), mat, r.getExperience(), r.getCookingTime());
        } else if (old instanceof CampfireRecipe) {
            CampfireRecipe r = (CampfireRecipe) old;
            replacement = new CampfireRecipe(key, r.getResult(), mat, r.getExperience(), r.getCookingTime());
        } else if (old instanceof StonecuttingRecipe) {
            StonecuttingRecipe r = (StonecuttingRecipe) old;
            replacement = new StonecuttingRecipe(key, r.getResult(), mat);
        }
        if (replacement == null) return false;
        Bukkit.removeRecipe(key);
        boolean ok = Bukkit.addRecipe(replacement);
        if (ok) customKeys.add(key);
        return ok;
    }

    private String sanitizeNamespace(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toLowerCase().toCharArray()) {
            if (Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == '.') sb.append(c);
        }
        if (sb.length() == 0) sb.append("customcrafts");
        return sb.toString();
    }

    private String sanitizePath(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toLowerCase().toCharArray()) {
            if (Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == '/') sb.append(c);
        }
        if (sb.length() == 0) sb.append("recipe");
        return sb.toString();
    }

    private static void unused() {}
}
