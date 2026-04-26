package org.chdtu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;

// Додаємо exclude, щоб Spring Security не блокував вхід в акаунт
@SpringBootApplication(exclude = { SecurityAutoConfiguration.class })
public class CheckersWebApplication {

    public static void main(String[] args) {
        // Запуск Spring-контейнера
        SpringApplication.run(CheckersWebApplication.class, args);

        System.out.println("========================================");
        System.out.println("Сервер Шашок запущено!");
        System.out.println("Адреса: http://localhost:8080");
        System.out.println("База даних H2: http://localhost:8080/h2-console");
        System.out.println("БЛОКУВАННЯ SECURITY ВИМКНЕНО ДЛЯ ТЕСТІВ");
        System.out.println("========================================");
    }
}