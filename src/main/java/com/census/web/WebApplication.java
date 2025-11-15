package com.census.web;

import com.census.dao.DictionaryDAO;
import com.census.dao.StatisticsDAO;
import com.census.model.DictItem;
import com.census.model.Population;
import com.census.service.PopulationService;
import com.census.web.dto.PopulationRequest;
import com.census.web.util.JsonUtil;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;

public class WebApplication {

    private static final Logger logger = LoggerFactory.getLogger(WebApplication.class);
    private static final String STATIC_ROOT = "/web/public";

    public static void main(String[] args) throws IOException {
        PopulationService populationService = new PopulationService();
        DictionaryDAO dictionaryDAO = new DictionaryDAO();
        StatisticsDAO statisticsDAO = new StatisticsDAO();

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/health", exchange -> handleGet(exchange, () -> Map.of("status", "ok")));
        server.createContext("/api/dictionaries", exchange -> handleGet(exchange, () -> buildDictionaryPayload(dictionaryDAO)));
        server.createContext("/api/total", exchange -> handleGet(exchange, () -> Map.of("total", populationService.getTotalPopulation())));
        server.createContext("/api/population", new PopulationHandler(populationService));
        server.createContext("/api/statistics/basic", exchange -> handleGet(exchange, statisticsDAO::getBasicStatistics));
        server.createContext("/api/statistics/age", exchange -> handleGet(exchange, statisticsDAO::getAgeGroupStatistics));
        server.createContext("/api/statistics/education", exchange -> handleGet(exchange, statisticsDAO::getEducationStatistics));
        server.createContext("/api/statistics/province", exchange -> handleGet(exchange, statisticsDAO::getProvinceStatistics));
        server.createContext("/api/statistics/collector", exchange -> handleGet(exchange, statisticsDAO::getCollectorRanking));
        server.createContext("/", new StaticHandler());

        server.setExecutor(Executors.newCachedThreadPool());
        server.start();
        logger.info("Web UI started at http://localhost:{}", port);
    }

    private static Map<String, List<DictItem>> buildDictionaryPayload(DictionaryDAO dao) throws Exception {
        Map<String, List<DictItem>> dicts = new HashMap<>();
        dicts.put("ethnicities", dao.getEthnicityList());
        dicts.put("educations", dao.getEducationList());
        dicts.put("maritals", dao.getMaritalStatusList());
        dicts.put("householdTypes", dao.getHouseholdTypeList());
        dicts.put("provinces", dao.getProvinceList());
        return dicts;
    }

    private static class PopulationHandler implements HttpHandler {
        private final PopulationService populationService;

        private PopulationHandler(PopulationService populationService) {
            this.populationService = populationService;
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleQuery(exchange);
            } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                handleInsert(exchange);
            } else {
                sendError(exchange, 405, "Method Not Allowed");
            }
        }

        private void handleQuery(HttpExchange exchange) throws IOException {
            Map<String, String> params = parseQuery(exchange.getRequestURI());
            String idCard = blankToNull(params.get("idCard"));
            String name = blankToNull(params.get("name"));
            String gender = blankToNull(params.get("gender"));
            String provinceName = blankToNull(params.get("provinceName"));
            Integer minAge = parseInteger(params.get("minAge"));
            Integer maxAge = parseInteger(params.get("maxAge"));
            Integer limitParam = parseInteger(params.get("limit"));
            int limit = limitParam == null ? 200 : limitParam;

            try {
                List<Population> result = populationService.findByConditions(
                        idCard, name, gender, provinceName, minAge, maxAge, limit);
                sendJson(exchange, 200, result);
            } catch (Exception ex) {
                logger.error("Failed to execute query", ex);
                sendError(exchange, 500, "查询失败: " + ex.getMessage());
            }
        }

        private void handleInsert(HttpExchange exchange) throws IOException {
            try (InputStream is = exchange.getRequestBody()) {
                String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
                Map<String, String> form = parseFormBody(body);
                PopulationRequest request = PopulationRequest.fromForm(form);
                Population population = request.toPopulation();
                Long id = populationService.addPopulation(population);
                sendJson(exchange, 200, Map.of("id", id));
            } catch (IllegalArgumentException ex) {
                sendError(exchange, 400, ex.getMessage());
            } catch (Exception ex) {
                logger.error("Insert population failed", ex);
                sendError(exchange, 500, "录入失败: " + ex.getMessage());
            }
        }
    }

    private static class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod()) &&
                !"HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendStaticError(exchange, 405, "Method Not Allowed");
                return;
            }

            String path = exchange.getRequestURI().getPath();
            if (path == null || "/".equals(path)) {
                path = "/index.html";
            }

            String resourcePath = STATIC_ROOT + path;
            try (InputStream is = WebApplication.class.getResourceAsStream(resourcePath)) {
                if (is == null) {
                    sendStaticError(exchange, 404, "Not Found");
                    return;
                }
                byte[] data = is.readAllBytes();
                Headers headers = exchange.getResponseHeaders();
                headers.set("Content-Type", guessContentType(path));
                exchange.sendResponseHeaders(200, data.length);
                if (!"HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(data);
                    }
                } else {
                    exchange.close();
                }
            }
        }

        private String guessContentType(String path) {
            if (path.endsWith(".css")) {
                return "text/css; charset=UTF-8";
            } else if (path.endsWith(".js")) {
                return "application/javascript; charset=UTF-8";
            } else if (path.endsWith(".html")) {
                return "text/html; charset=UTF-8";
            }
            return "application/octet-stream";
        }
    }

    private static void handleGet(HttpExchange exchange, CheckedSupplier<?> supplier) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendError(exchange, 405, "Method Not Allowed");
            return;
        }
        try {
            Object body = supplier.get();
            sendJson(exchange, 200, body);
        } catch (IllegalArgumentException ex) {
            sendError(exchange, 400, ex.getMessage());
        } catch (Exception ex) {
            logger.error("Request processing failed", ex);
            sendError(exchange, 500, "服务器内部错误");
        }
    }

    private static void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] data = JsonUtil.toJson(body).getBytes(StandardCharsets.UTF_8);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, data.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(data);
        }
    }

    private static void sendError(HttpExchange exchange, int status, String message) throws IOException {
        sendJson(exchange, status, Map.of("error", Objects.requireNonNullElse(message, "未知错误")));
    }

    private static void sendStaticError(HttpExchange exchange, int status, String message) throws IOException {
        byte[] data = Objects.requireNonNullElse(message, "Error").getBytes(StandardCharsets.UTF_8);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, data.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(data);
        }
    }

    private static Map<String, String> parseQuery(URI uri) {
        Map<String, String> params = new HashMap<>();
        if (uri == null || uri.getRawQuery() == null) {
            return params;
        }
        String[] pairs = uri.getRawQuery().split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = decode(pair.substring(0, idx));
                String value = decode(pair.substring(idx + 1));
                params.put(key, value);
            }
        }
        return params;
    }

    private static Map<String, String> parseFormBody(String body) {
        Map<String, String> params = new HashMap<>();
        if (body == null || body.isEmpty()) {
            return params;
        }
        String[] pairs = body.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx >= 0) {
                String key = decode(pair.substring(0, idx));
                String value = decode(pair.substring(idx + 1));
                params.put(key, value);
            }
        }
        return params;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String v = value.trim();
        return v.isEmpty() ? null : v;
    }

    private static Integer parseInteger(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    @FunctionalInterface
    private interface CheckedSupplier<T> {
        T get() throws Exception;
    }
}
