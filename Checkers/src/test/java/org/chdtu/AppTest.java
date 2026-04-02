package org.chdtu;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Тест для перевірки завантаження контексту Spring Boot.
 */
@SpringBootTest
public class AppTest {

    @Test
    public void contextLoads() {
        // Перевірка, що додаток запускається без помилок
        assertTrue(true);
    }
}