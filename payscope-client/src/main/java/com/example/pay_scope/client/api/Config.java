package com.example.pay_scope.client.api;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Настройки клиента. Порядок поиска: системное свойство, переменная окружения PAYSCOPE_API,
 * файл payscope-client.properties в рабочем каталоге, значение по умолчанию.
 */
public final class Config {
    private static final Properties FILE = new Properties();

    static {
        Path p = Path.of("payscope-client.properties");
        if (Files.isRegularFile(p)) {
            try (InputStream in = Files.newInputStream(p)) {
                FILE.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            } catch (Exception ignored) {
                // файл настроек необязателен
            }
        }
    }

    private Config() {}

    /** Адрес сервера приложений, например https://server:8443. */
    public static String baseUrl() {
        String v = System.getProperty("payscope.api");
        if (v == null || v.isBlank()) v = System.getenv("PAYSCOPE_API");
        if (v == null || v.isBlank()) v = FILE.getProperty("api.url");
        if (v == null || v.isBlank()) v = "http://localhost:8080";
        return v.endsWith("/") ? v.substring(0, v.length() - 1) : v;
    }

    /** Путь к хранилищу доверенных сертификатов (для самоподписанного сертификата сервера); необязательно. */
    public static String trustStore() { return FILE.getProperty("ssl.truststore"); }

    public static String trustStorePassword() { return FILE.getProperty("ssl.truststore.password", ""); }
}
