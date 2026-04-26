package org.chdtu.controller;

import org.chdtu.entity.User;
import org.chdtu.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    // Отримання даних за ID
    @GetMapping("/{id}")
    public ResponseEntity<User> getUserInfo(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Пошук за іменем для авторизації/реєстрації
    @GetMapping("/search")
    public ResponseEntity<User> findByName(@RequestParam String name) {
        return userRepository.findByUsername(name)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ВИПРАВЛЕНО: Ендпоїнт тепер називається /leaderboard, як у game.js
    @GetMapping("/leaderboard")
    public List<User> getLeaderboard() {
        return userRepository.findTop10ByOrderByRatingDesc();
    }

    // НОВИЙ МЕТОД: Завантаження аватара
    @PostMapping("/{id}/upload-avatar")
    public ResponseEntity<?> uploadAvatar(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return userRepository.findById(id).map(user -> {
            try {
                // Шлях до папки (відносно кореня проекту)
                String uploadDir = "src/main/resources/static/uploads/avatars/";
                File dir = new File(uploadDir);
                if (!dir.exists()) dir.mkdirs();

                // Ім'я файлу: ID_avatar.jpg (завжди переписуємо старий для економії місця)
                String fileName = id + "_avatar.jpg";
                Path path = Paths.get(uploadDir + fileName);
                Files.write(path, file.getBytes());

                // Шлях для фронтенду
                user.setAvatarPath("/uploads/avatars/" + fileName);
                userRepository.save(user);

                Map<String, String> response = new HashMap<>();
                response.put("avatarUrl", user.getAvatarPath());
                return ResponseEntity.ok(response);
            } catch (IOException e) {
                return ResponseEntity.status(500).body("Помилка завантаження: " + e.getMessage());
            }
        }).orElse(ResponseEntity.notFound().build());
    }

    // НОВИЙ МЕТОД: Збереження улюбленої теми
    @PostMapping("/{id}/theme")
    public ResponseEntity<?> saveTheme(@PathVariable Long id, @RequestParam String theme) {
        return userRepository.findById(id).map(user -> {
            user.setFavoriteTheme(theme);
            userRepository.save(user);
            return ResponseEntity.ok("Тему збережено");
        }).orElse(ResponseEntity.notFound().build());
    }
}