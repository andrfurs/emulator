package org.diploma;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/**
 * Емулятор телефону, на якому симулюється отримання даних від апаратного вузла та безперервне відправлення показників
 * задимленості, загазованості, радіації на сервер.
 */
public class Emulator implements Runnable {
    private static final Logger log = LoggerFactory.getLogger(Emulator.class);

    private int smoke = 1500;
    private int gas = 1500;
    private float rad = 0.2f;
    private final String username;
    private final String password;
    private final String serverUrl;
    private String jwtToken;
    private final Random random = new Random();

    /**
     * Конструктор емулятора.
     *
     * @param username  логін пристрою/користувача для авторизації
     * @param password  пароль
     * @param serverUrl базова URL-адреса сервера
     */
    public Emulator(String username, String password, String serverUrl) {
        this.username = username;
        this.password = password;
        this.serverUrl = serverUrl;
    }

    /**
     * Метод для створення HTTP-з'єднання.
     *
     * @param endpoint шлях кінцевої точки.
     * @return налаштоване HttpURLConnection.
     * @throws IOException у разі помилки мережі.
     */
    protected HttpURLConnection createConnection(String endpoint) throws IOException {
        URL url = new URL(serverUrl + endpoint);
        return (HttpURLConnection) url.openConnection();
    }

    /**
     * Виконує запит на авторизацію та зберігає отриманий JWT токен.
     */
    void login() {
        try {
            HttpURLConnection conn = createConnection("/auth/login");
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            String json = String.format("{\"username\":\"%s\", \"password\":\"%s\"}", username, password);
            conn.getOutputStream().write(json.getBytes(StandardCharsets.UTF_8));

            if (conn.getResponseCode() == 200) {
                String response = new String(conn.getInputStream().readAllBytes());
                this.jwtToken = response.split("\"token\":\"")[1].split("\"")[0];
                log.info("{} авторизовано.", username);
            } else {
                log.warn("Неуспішна авторизація {}", username);
            }
        } catch (Exception e) {
            log.error("Помилка логіну {}: {}", username, e.getMessage());
        }
    }

    /**
     * Генерує випадкові відхилення для показників датчиків та відправляє їх на сервер.
     */
    void sendData() {
        if (jwtToken == null) login();

        try {
            HttpURLConnection conn = createConnection("/server/measurements-values");
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Authorization", "Bearer " + jwtToken);
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);

            smoke += random.nextInt(400) - 200;
            smoke = Math.clamp(smoke, 0, 4095);
            gas += random.nextInt(400) - 200;
            gas = Math.clamp(gas, 0, 4095);
            rad += (random.nextInt(200) - 100) / 10000.0f;
            rad = Math.clamp(rad, 0, 1200);

            long currentTime = System.currentTimeMillis();
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault());
            String timestamp = sdf.format(new Date(currentTime));

            String json = String.format(java.util.Locale.US,
                    "{\"smokeLevel\":%d, \"gasLevel\":%d, \"radiationLevel\":%.3f, \"timestamp\":\"%s\"}",
                    smoke, gas, rad, timestamp);

            conn.getOutputStream().write(json.getBytes(java.nio.charset.StandardCharsets.UTF_8));

            int code = conn.getResponseCode();
            if (code == 200 || code == 201) {
                log.info("{} відправив: {}", username, json);
            } else {
                log.warn("Помилка, статус код: {}", code);
            }

            conn.disconnect();
        } catch (Exception e) {
            log.error("Помилка відправки: {}", e.getMessage());
        }
    }

    @Override
    public void run() {
        log.info("Запуск емулятора для пристрою: {}", username);
        login();
        while (true) {
            sendData();
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                log.error("Роботу емулятора {} зупинено.", username);
                break;
            }
        }
    }

    /**
     * Повертає JWT токен.
     *
     * @return JWT токен
     */
    public String getJwtToken() {
        return jwtToken;
    }
}