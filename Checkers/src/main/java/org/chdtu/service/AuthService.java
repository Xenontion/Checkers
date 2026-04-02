package org.chdtu.service;

import org.chdtu.entity.User;
import org.chdtu.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public String registerUser(String username, String password) {
        if (userRepository.findByUsername(username).isPresent()) {
            return "Користувач з таким іменем вже існує!";
        }

        User newUser = new User();
        newUser.setUsername(username);
        // Хешуємо пароль перед збереженням у БД H2
        newUser.setPassword(passwordEncoder.encode(password));
        newUser.setRating(1200); // Початковий рейтинг

        userRepository.save(newUser);
        return "Реєстрація успішна!";
    }
}