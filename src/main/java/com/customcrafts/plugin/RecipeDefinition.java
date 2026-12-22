package com.customcrafts.plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RecipeDefinition {

    public String key;
    public String type = "shaped";
    public String result;
    public int amount = 1;

    public List<String> shape = new ArrayList<>();
    public Map<String, String> ingredients = new HashMap<>();

    public List<String> ingredientList = new ArrayList<>();

    public String input;
    public float experience = 0.0f;
    public int cookingTime = 200;
    public String group = "";

    public String template;
    public String base;
    public String addition;

    public String transmuteInput;
    public String transmuteMaterial;

    public static RecipeDefinition fromMap(Map<String, Object> map) {
        RecipeDefinition d = new RecipeDefinition();
        if (map.containsKey("key")) d.key = String.valueOf(map.get("key"));
        if (map.containsKey("type")) d.type = String.valueOf(map.get("type"));
        if (map.containsKey("result")) d.result = String.valueOf(map.get("result"));
        if (map.containsKey("amount")) d.amount = toInt(map.get("amount"), 1);
        if (map.containsKey("shape")) {
            Object s = map.get("shape");
            if (s instanceof List) {
                for (Object o : (List<?>) s) d.shape.add(String.valueOf(o));
            }
        }
        if (map.containsKey("ingredients")) {
            Object ing = map.get("ingredients");
            if (ing instanceof Map) {
                for (Map.Entry<?, ?> e : ((Map<?, ?>) ing).entrySet()) {
                    d.ingredients.put(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
                }
            }
        }
        if (map.containsKey("ingredient-list")) {
            Object l = map.get("ingredient-list");
            if (l instanceof List) for (Object o : (List<?>) l) d.ingredientList.add(String.valueOf(o));
        }
        if (map.containsKey("ingredients-list")) {
            Object l = map.get("ingredients-list");
            if (l instanceof List) for (Object o : (List<?>) l) d.ingredientList.add(String.valueOf(o));
        }
        if (map.containsKey("input")) d.input = String.valueOf(map.get("input"));
        if (map.containsKey("experience")) d.experience = toFloat(map.get("experience"), 0.0f);
        if (map.containsKey("cooking-time")) d.cookingTime = toInt(map.get("cooking-time"), 200);
        if (map.containsKey("cookingTime")) d.cookingTime = toInt(map.get("cookingTime"), 200);
        if (map.containsKey("cook-time")) d.cookingTime = toInt(map.get("cook-time"), 200);
        if (map.containsKey("group")) d.group = String.valueOf(map.get("group"));

        if (map.containsKey("template")) d.template = String.valueOf(map.get("template"));
        if (map.containsKey("base")) d.base = String.valueOf(map.get("base"));
        if (map.containsKey("addition")) d.addition = String.valueOf(map.get("addition"));

        if (map.containsKey("transmute-input")) d.transmuteInput = String.valueOf(map.get("transmute-input"));
        if (map.containsKey("transmute-material")) d.transmuteMaterial = String.valueOf(map.get("transmute-material"));
        if (map.containsKey("transmuteInput")) d.transmuteInput = String.valueOf(map.get("transmuteInput"));
        if (map.containsKey("transmuteMaterial")) d.transmuteMaterial = String.valueOf(map.get("transmuteMaterial"));

        return d;
    }

    private static int toInt(Object o, int def) {
        if (o == null) return def;
        if (o instanceof Number) return ((Number) o).intValue();
        try { return Integer.parseInt(String.valueOf(o)); } catch (Exception e) { return def; }
    }

    private static float toFloat(Object o, float def) {
        if (o == null) return def;
        if (o instanceof Number) return ((Number) o).floatValue();
        try { return Float.parseFloat(String.valueOf(o)); } catch (Exception e) { return def; }
    }
}
