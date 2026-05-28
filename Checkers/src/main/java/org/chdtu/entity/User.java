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

    private int rating = 1200;

    private int wins = 0;
    private int losses = 0;
    private int draws = 0;

    @Column(name = "avatar_path")
    private String avatarPath;

    @Column(name = "favorite_theme")
    private String favoriteTheme = "classic";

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