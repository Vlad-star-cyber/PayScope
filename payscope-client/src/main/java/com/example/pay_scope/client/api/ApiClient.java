package com.example.pay_scope.client.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/** Транспортный слой: запросы к REST API сервера в формате JSON с токеном доступа в заголовке Authorization. */
public final class ApiClient {

    public record Response(int status, JsonNode body) {}

    private final HttpClient http;
    private final ObjectMapper mapper = new ObjectMapper();
    private final String base;
    private volatile Runnable onUnauthorized = () -> {};

    public ApiClient(String base) {
        this.base = base;
        HttpClient.Builder b = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5));
        SSLContext ssl = sslContext();
        if (ssl != null) b.sslContext(ssl);
        this.http = b.build();
    }

    public void setOnUnauthorized(Runnable r) { this.onUnauthorized = r; }

    public ObjectNode obj() { return mapper.createObjectNode(); }

    /** Параметры запроса: пары «имя, значение»; пустые значения пропускаются. */
    public static Map<String, Object> q(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) if (kv[i + 1] != null && !kv[i + 1].toString().isBlank()) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    public JsonNode get(String path, Map<String, Object> query) { return call("GET", path, query, null, false).body(); }
    public JsonNode post(String path, JsonNode body) { return call("POST", path, null, body, false).body(); }
    public JsonNode put(String path, JsonNode body) { return call("PUT", path, null, body, false).body(); }
    public JsonNode patch(String path) { return call("PATCH", path, null, null, false).body(); }
    public JsonNode delete(String path) { return call("DELETE", path, null, null, false).body(); }

    /** Запрос, для которого 422 – штатный ответ с телом (отклонённый платёж), а не ошибка. */
    public Response postAllow422(String path, JsonNode body) { return call("POST", path, null, body, true); }

    private Response call(String method, String path, Map<String, Object> query, JsonNode body, boolean allow422) {
        StringBuilder url = new StringBuilder(base).append(path);
        if (query != null && !query.isEmpty()) {
            char sep = '?';
            for (var e : query.entrySet()) {
                url.append(sep).append(e.getKey()).append('=')
                        .append(URLEncoder.encode(e.getValue().toString(), StandardCharsets.UTF_8));
                sep = '&';
            }
        }
        HttpRequest.BodyPublisher pub = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8);
        HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(url.toString()))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .method(method, pub);
        if (body != null) rb.header("Content-Type", "application/json; charset=UTF-8");
        String token = Session.token();
        if (token != null) rb.header("Authorization", "Bearer " + token);

        HttpResponse<byte[]> resp;
        try {
            resp = http.send(rb.build(), HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException e) {
            throw new ApiException(0, "Не удалось связаться с сервером (" + base
                    + "). Проверьте подключение к сети и адрес сервера в настройках.", null);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException(0, "Операция прервана.", null);
        }

        JsonNode node = parse(resp.body());
        int st = resp.statusCode();
        if (st < 400 || (allow422 && st == 422)) return new Response(st, node);

        String msg = node.path("message").asText("");
        if (msg.isBlank()) msg = "Сервер вернул ошибку " + st + ". Повторите операцию позже.";
        Map<String, String> fields = new LinkedHashMap<>();
        node.path("fieldErrors").fields().forEachRemaining(e -> fields.put(e.getKey(), e.getValue().asText()));
        if (st == 401 && !path.equals("/api/auth/login")) onUnauthorized.run();
        throw new ApiException(st, msg, fields);
    }

    private JsonNode parse(byte[] bytes) {
        if (bytes == null || bytes.length == 0) return mapper.nullNode();
        try {
            return mapper.readTree(bytes);
        } catch (IOException e) {
            return mapper.nullNode();
        }
    }

    private static SSLContext sslContext() {
        String ts = Config.trustStore();
        if (ts == null || ts.isBlank()) return null;
        try (InputStream in = Files.newInputStream(Path.of(ts))) {
            char[] pwd = Config.trustStorePassword().toCharArray();
            KeyStore ks = KeyStore.getInstance(ts.toLowerCase().endsWith(".jks") ? "JKS" : "PKCS12");
            ks.load(in, pwd);
            TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            tmf.init(ks);
            SSLContext ctx = SSLContext.getInstance("TLS");
            ctx.init(null, tmf.getTrustManagers(), null);
            return ctx;
        } catch (Exception e) {
            System.err.println("Не удалось загрузить хранилище сертификатов: " + e.getMessage());
            return null;
        }
    }
}
