/*
 * Serves the browser UI on localhost and maps HTTP calls onto the GameSession.
 * Uses only the JDK's built-in HTTP server, so no extra dependencies are needed.
 *
 * UI code in this file: written by Claude Fable 5.1, for UI purposes only.
 */
package catan.written_by_claude.web;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import catan.cards.DevelopmentCardType;
import catan.resources.ResourceType;

public class WebServer {
    private static final String STATIC_ROOT = "/catan/written_by_claude/web/";

    private final GameSession session;
    private final HttpServer server;

    public WebServer(GameSession session, int port) throws IOException {
        this.session = session;
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/", this::handleApi);
        server.createContext("/", this::handleStatic);
        // One worker keeps every game mutation in order.
        server.setExecutor(Executors.newSingleThreadExecutor());
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    // ----- API -----

    private void handleApi(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath().substring("/api".length());
        Map<String, List<String>> params = queryParams(exchange.getRequestURI());
        try {
            if (exchange.getRequestMethod().equals("GET")) {
                handleGet(exchange, path, params);
                return;
            }
            if (!exchange.getRequestMethod().equals("POST")) {
                sendJson(exchange, 405, "{\"error\":\"Use GET or POST\"}");
                return;
            }
            dispatch(path, params);
            sendJson(exchange, 200, session.toJson());
        } catch (IllegalArgumentException | IllegalStateException | NullPointerException problem) {
            String message = problem.getMessage() == null ? "That move is not allowed" : problem.getMessage();
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("error", message);
            sendJson(exchange, 400, Json.write(body));
        } catch (RuntimeException unexpected) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("error", "Server error: " + unexpected);
            sendJson(exchange, 500, Json.write(body));
        }
    }

    private void handleGet(HttpExchange exchange, String path, Map<String, List<String>> params) throws IOException {
        if (path.equals("/state")) {
            sendJson(exchange, 200, session.toJson());
        } else if (path.equals("/victims")) {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("victims", session.victimCandidates(intParam(params, "hex")));
            sendJson(exchange, 200, Json.write(body));
        } else {
            sendJson(exchange, 404, "{\"error\":\"Unknown endpoint\"}");
        }
    }

    private void dispatch(String path, Map<String, List<String>> params) {
        switch (path) {
            case "/game" -> session.newGame(params.getOrDefault("name", List.of()),
                    params.containsKey("points") ? intParam(params, "points") : session.getPointsToWin());
            case "/target" -> session.setPointsToWin(intParam(params, "points"));
            case "/reset" -> session.reset();
            case "/setup/settlement" -> session.placeSetupSettlement(intParam(params, "id"));
            case "/setup/road" -> session.placeSetupRoad(intParam(params, "from"), intParam(params, "to"));
            case "/roll" -> session.roll();
            case "/discard" -> session.discard(stringParam(params, "player"), resourceCounts(params));
            case "/robber" -> session.moveRobber(intParam(params, "hex"), optionalString(params, "victim"));
            case "/build/road" -> session.buildRoad(intParam(params, "from"), intParam(params, "to"));
            case "/build/settlement" -> session.buildSettlement(intParam(params, "id"));
            case "/build/city" -> session.buildCity(intParam(params, "id"));
            case "/buy-card" -> session.buyDevelopmentCard();
            case "/play-card" -> playCard(params);
            case "/end-turn" -> session.endTurn();
            default -> throw new IllegalArgumentException("Unknown endpoint: " + path);
        }
    }

    private void playCard(Map<String, List<String>> params) {
        DevelopmentCardType type = DevelopmentCardType.valueOf(stringParam(params, "type").toUpperCase());
        Integer hex = params.containsKey("hex") ? intParam(params, "hex") : null;
        List<ResourceType> resources = new ArrayList<>();
        for (String name : params.getOrDefault("resource", List.of())) {
            resources.add(ResourceType.valueOf(name.toUpperCase()));
        }
        List<int[]> roads = new ArrayList<>();
        for (String road : params.getOrDefault("road", List.of())) {
            String[] ends = road.split("-");
            if (ends.length != 2) {
                throw new IllegalArgumentException("A road is written as from-to, for example 3-4");
            }
            roads.add(new int[]{parseInt(ends[0], "road"), parseInt(ends[1], "road")});
        }
        session.playDevelopmentCard(type, hex, optionalString(params, "victim"), resources, roads);
    }

    private Map<ResourceType, Integer> resourceCounts(Map<String, List<String>> params) {
        Map<ResourceType, Integer> counts = new EnumMap<>(ResourceType.class);
        for (ResourceType type : ResourceType.values()) {
            if (params.containsKey(type.name())) {
                int amount = intParam(params, type.name());
                if (amount > 0) {
                    counts.put(type, amount);
                }
            }
        }
        return counts;
    }

    // ----- static files -----

    private void handleStatic(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/")) {
            path = "/index.html";
        }
        if (path.contains("..")) {
            send(exchange, 404, "text/plain", "Not found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        try (InputStream in = WebServer.class.getResourceAsStream(STATIC_ROOT + path.substring(1))) {
            if (in == null) {
                send(exchange, 404, "text/plain", "Not found".getBytes(StandardCharsets.UTF_8));
                return;
            }
            send(exchange, 200, contentType(path), in.readAllBytes());
        }
    }

    private static String contentType(String path) {
        if (path.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (path.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (path.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        if (path.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (path.endsWith(".png")) {
            return "image/png";
        }
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        return "application/octet-stream";
    }

    // ----- plumbing -----

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        send(exchange, status, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String type, byte[] body) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", type);
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    static Map<String, List<String>> queryParams(URI uri) {
        Map<String, List<String>> params = new LinkedHashMap<>();
        String query = uri.getRawQuery();
        if (query == null || query.isEmpty()) {
            return params;
        }
        for (String pair : query.split("&")) {
            if (pair.isEmpty()) {
                continue;
            }
            int split = pair.indexOf('=');
            String key = decode(split < 0 ? pair : pair.substring(0, split));
            String value = split < 0 ? "" : decode(pair.substring(split + 1));
            params.computeIfAbsent(key, unused -> new ArrayList<>()).add(value);
        }
        return params;
    }

    private static String decode(String text) {
        return URLDecoder.decode(text, StandardCharsets.UTF_8);
    }

    private static String stringParam(Map<String, List<String>> params, String key) {
        String value = optionalString(params, key);
        if (value == null) {
            throw new IllegalArgumentException("Missing parameter: " + key);
        }
        return value;
    }

    private static String optionalString(Map<String, List<String>> params, String key) {
        List<String> values = params.get(key);
        if (values == null || values.isEmpty() || values.get(0).isBlank()) {
            return null;
        }
        return values.get(0);
    }

    private static int intParam(Map<String, List<String>> params, String key) {
        return parseInt(stringParam(params, key), key);
    }

    private static int parseInt(String text, String key) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException bad) {
            throw new IllegalArgumentException("Parameter " + key + " must be a whole number");
        }
    }
}
