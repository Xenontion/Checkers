package org.chdtu.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    private int rating = 1200; // Початковий рейтинг Ело

    private int wins = 0;
    private int losses = 0;
    private int draws = 0;

    // --- НОВІ ПОЛЯ (додані для аватара та теми) ---

    @Column(name = "avatar_path")
    private String avatarPath; // Шлях до фото профілю

    @Column(name = "favorite_theme")
    private String favoriteTheme = "classic"; // Улюблена тема (за замовчуванням classic)

    // --- МЕТОДИ СТАТИСТИКИ ---

    public void addWin() {
        this.wins++;
        this.rating += 25;
    }

    public void addLoss() {
        this.losses++;
        // Рейтинг не може бути менше 0
        this.rating = Math.max(0, this.rating - 20);
    }

    public void addDraw() {
        this.draws++;
        this.rating += 5;
    }
}