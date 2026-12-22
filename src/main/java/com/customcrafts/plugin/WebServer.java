package com.customcrafts.plugin;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import org.bukkit.Material;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WebServer {

    private final CustomCraftsPlugin plugin;
    private HttpServer server;
    private final Gson gson = new Gson();

    public WebServer(CustomCraftsPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        try {
            String host = plugin.getConfigManager().getWebHost();
            int port = plugin.getConfigManager().getWebPort();
            server = HttpServer.create(new InetSocketAddress(host, port), 0);
            server.createContext("/", new StaticHandler());
            server.createContext("/api/recipes", new RecipesHandler());
            server.createContext("/api/materials", new MaterialsHandler());
            server.setExecutor(java.util.concurrent.Executors.newFixedThreadPool(4));
            server.start();
            plugin.getLogger().info("Web server started at " + getUrl());
        } catch (Exception e) {
            plugin.getLogger().warning("Failed to start web server: " + e.getMessage());
            server = null;
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    public void restart() {
        stop();
        if (plugin.getConfigManager().isWebEnabled()) start();
    }

    public String getUrl() {
        String host = plugin.getConfigManager().getWebHost();
        if (host.equals("0.0.0.0")) host = "localhost";
        return "http://" + host + ":" + plugin.getConfigManager().getWebPort() + "/";
    }

    private void addCors(HttpExchange ex) {
        ex.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().add("Access-Control-Allow-Methods", "GET,POST,DELETE,OPTIONS");
        ex.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");
    }

    private void send(HttpExchange ex, int code, String body, String contentType) throws IOException {
        addCors(ex);
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", contentType);
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
            return baos.toString(StandardCharsets.UTF_8);
        }
    }

    private class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                ex.sendResponseHeaders(204, -1);
                return;
            }
            String path = ex.getRequestURI().getPath();
            if (path.equals("/") || path.equals("/index.html")) {
                try (InputStream is = plugin.getResource("web/index.html")) {
                    if (is == null) { send(ex, 404, "Not found", "text/plain"); return; }
                    ByteArrayOutputStream baos = new ByteArrayOutputStream();
                    byte[] buf = new byte[4096];
                    int n;
                    while ((n = is.read(buf)) != -1) baos.write(buf, 0, n);
                    byte[] data = baos.toByteArray();
                    ex.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
                    ex.sendResponseHeaders(200, data.length);
                    try (OutputStream os = ex.getResponseBody()) { os.write(data); }
                }
            } else {
                send(ex, 404, "Not found", "text/plain");
            }
        }
    }

    private class MaterialsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { ex.sendResponseHeaders(204, -1); return; }
            List<String> mats = new ArrayList<>();
            for (Material m : Material.values()) {
                if (m.isItem()) mats.add(m.name());
            }
            send(ex, 200, gson.toJson(mats), "application/json");
        }
    }

    private class RecipesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            addCors(ex);
            if (ex.getRequestMethod().equalsIgnoreCase("OPTIONS")) { ex.sendResponseHeaders(204, -1); return; }
            String method = ex.getRequestMethod().toUpperCase();
            if (method.equals("GET")) {
                List<Map<String, Object>> out = new ArrayList<>();
                for (String k : plugin.getRecipeManager().listCustomRecipeKeys()) {
                    Map<String, Object> m = new HashMap<>();
                    m.put("key", k);
                    org.bukkit.inventory.Recipe r = plugin.getRecipeManager().getRecipe(k);
                    m.put("type", r == null ? "unknown" : r.getClass().getSimpleName());
                    out.add(m);
                }
                send(ex, 200, gson.toJson(out), "application/json");
                return;
            }
            if (method.equals("POST")) {
                String body = readBody(ex);
                try {
                    Map<String, Object> map = gson.fromJson(body, new TypeToken<Map<String, Object>>(){}.getType());
                    if (map == null) throw new IllegalArgumentException("empty body");
                    RecipeDefinition def = RecipeDefinition.fromMap(map);
                    if (def.key == null || def.key.isEmpty()) throw new IllegalArgumentException("key required");
                    boolean ok = plugin.getRecipeManager().register(def);
                    Map<String, Object> res = new HashMap<>();
                    res.put("ok", ok);
                    res.put("key", def.key);
                    send(ex, ok ? 200 : 400, gson.toJson(res), "application/json");
                } catch (Exception e) {
                    Map<String, Object> res = new HashMap<>();
                    res.put("ok", false);
                    res.put("error", e.getMessage());
                    send(ex, 400, gson.toJson(res), "application/json");
                }
                return;
            }
            if (method.equals("DELETE")) {
                String query = ex.getRequestURI().getQuery();
                String key = null;
                if (query != null) {
                    for (String part : query.split("&")) {
                        String[] kv = part.split("=", 2);
                        if (kv.length == 2 && kv[0].equals("key")) key = java.net.URLDecoder.decode(kv[1], StandardCharsets.UTF_8);
                    }
                }
                if (key == null) { send(ex, 400, "{\"ok\":false,\"error\":\"key required\"}", "application/json"); return; }
                boolean ok = plugin.getRecipeManager().removeRecipe(key);
                Map<String, Object> res = new HashMap<>();
                res.put("ok", ok);
                send(ex, ok ? 200 : 404, gson.toJson(res), "application/json");
                return;
            }
            send(ex, 405, "{\"ok\":false,\"error\":\"method not allowed\"}", "application/json");
        }
    }
}
