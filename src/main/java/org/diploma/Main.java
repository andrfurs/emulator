package org.diploma;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Головний клас для запуску програми.
 * Відповідає за ініціалізацію та запуск паралельних потоків, кожен з яких симулює роботу окремого емулятора.
 */
public class Main {
    private static final Logger log = LoggerFactory.getLogger(Main.class);

    /**
     * Точка входу в програму. Ініціалізує список користувачів та запускає для кожного з них окремий потік.
     *
     * @param args аргументи командного рядка
     */
    public static void main(String[] args) {
        log.info("Запуск емуляторів...");
        String[] users = {"user1", "user2", "user3", "user4"};
        for (String user : users) {
            new Thread(new Emulator(user, user + "123", "http://localhost:8080")).start();
            log.info("Емулятор для користувача {} запущено.", user);
        }
    }
}
