package org.chdtu.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "game_records")
@Data
public class GameRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "player_red_id")
    private User playerRed;

    @ManyToOne
    @JoinColumn(name = "player_black_id")
    private User playerBlack;

    private String rulesType; // International, Brazilian, British

    @Column(columnDefinition = "TEXT")
    private String moveHistory; // Зберігаємо ходи як JSON-рядок або текст для аналізу

    private LocalDateTime playedAt = LocalDateTime.now();

    private String result; // "RED_WON", "BLACK_WON", "DRAW"
}