package org.chdtu.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "game_sessions")
@Data
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long redPlayerId;   // ID того, хто створив гру
    private Long blackPlayerId; // ID того, хто приєднався

    @Column(length = 2000)
    private String boardState;  // Стан дошки у форматі тексту (JSON або CSV)

    private int currentPlayer;  // 1 (RED) або 3 (BLACK)
    private String modifier;    // Поточна "Умова" гри
    private String ruleType;    // International, British тощо

    private boolean active = true; // Чи гра ще триває
}