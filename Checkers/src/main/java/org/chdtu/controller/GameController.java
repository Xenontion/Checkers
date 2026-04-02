package org.chdtu.controller;

import org.chdtu.model.CheckersData;
import org.chdtu.model.CheckersMove;
import org.chdtu.rules.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/game")
public class GameController {

    private CheckersData board = new CheckersData();
    private int currentPlayer = CheckersData.RED; // 1 - Червоні, 3 - Чорні
    private String currentModifier = "Класика";

    // Список 7 унікальних модифікаторів для диплома
    private final String[] modifiers = {
            "Втомлена дамка", "Мирні шашки", "Тил під захистом",
            "Важкі кроки", "Камікадзе", "Обмежений вибір", "Швидка коронація"
    };

    @GetMapping("/board")
    public int[][] getBoard() {
        return board.getBoard();
    }

    @PostMapping("/new")
    public ResponseEntity<Map<String, Object>> createNewGame(@RequestParam String rules) {
        // Вибір стратегії згідно з типом гри
        RuleStrategy strategy;
        switch (rules) {
            case "International": strategy = new InternationalRuleStrategy(); break;
            case "Brazilian": strategy = new BrazilianRuleStrategy(); break;
            default: strategy = new BritishRuleStrategy(); break;
        }

        board.setRuleStrategy(strategy);
        board.setUpGame();
        currentPlayer = CheckersData.RED;

        // Рандомний вибір модифікатора
        currentModifier = modifiers[new Random().nextInt(modifiers.length)];

        Map<String, Object> response = new HashMap<>();
        response.put("modifier", currentModifier);
        response.put("board", board.getBoard());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/move")
    public ResponseEntity<?> makeMove(@RequestBody CheckersMove move) {
        // 1. Отримуємо всі легальні ходи з урахуванням ОБОВ'ЯЗКОВОГО БИТТЯ
        CheckersMove[] legalMoves = board.getLegalMoves(currentPlayer);

        // 2. Фільтрація для умови "Обмежений вибір"
        if (currentModifier.equals("Обмежений вибір") && legalMoves != null && legalMoves.length > 1) {
            List<CheckersMove> limited = new ArrayList<>(Arrays.asList(legalMoves));
            Collections.shuffle(limited);
            legalMoves = new CheckersMove[]{limited.get(0)}; // Залишаємо лише один випадковий хід
        }

        // 3. Перевірка, чи є запропонований хід у списку дозволених
        boolean isLegal = false;
        if (legalMoves != null) {
            for (CheckersMove lm : legalMoves) {
                if (lm.fromRow == move.fromRow && lm.fromCol == move.fromCol &&
                        lm.toRow == move.toRow && lm.toCol == move.toCol) {
                    isLegal = true;
                    break;
                }
            }
        }

        if (!isLegal) {
            return ResponseEntity.badRequest().body("Цей хід заборонено! (Можливо, ви зобов'язані бити)");
        }

        // 4. Додаткова логіка модифікаторів перед виконанням ходу
        int piece = board.pieceAt(move.fromRow, move.fromCol);

        // Тил під захистом: заборона ходу назад для простих шашок
        if (currentModifier.equals("Тил под захистом") && (piece == 1 || piece == 3)) {
            if (currentPlayer == CheckersData.RED && move.toRow > move.fromRow)
                return ResponseEntity.badRequest().body("Тил під захистом: назад не можна!");
            if (currentPlayer == CheckersData.BLACK && move.toRow < move.fromRow)
                return ResponseEntity.badRequest().body("Тил під захистом: назад не можна!");
        }

        // Важкі кроки: дамка ходить лише на 1 клітинку (якщо не б'є)
        if (currentModifier.equals("Важкі кроки") && (piece == 2 || piece == 4)) {
            if (Math.abs(move.fromRow - move.toRow) > 1 && !move.isJump())
                return ResponseEntity.badRequest().body("Важкі кроки: дамка ходить лише на 1 клітинку!");
        }

        // 5. Виконання ходу
        board.makeMove(move);

        // 6. Спеціальна логіка після ходу

        // Камікадзе: шашка зникає після взяття
        if (currentModifier.equals("Камікадзе") && move.isJump()) {
            board.setPieceAt(move.toRow, move.toCol, 0);
        }

        // Швидка коронація: дамка з'являється раніше
        if (currentModifier.equals("Швидка коронація")) {
            if (currentPlayer == CheckersData.RED && move.toRow == 1) board.setPieceAt(move.toRow, move.toCol, 2);
            if (currentPlayer == CheckersData.BLACK && move.toRow == 6) board.setPieceAt(move.toRow, move.toCol, 4);
        }

        // 7. Перевірка на серію стрибків (крім умови "Втомлена дамка")
        if (move.isJump() && !currentModifier.equals("Втомлена дамка")) {
            CheckersMove[] nextJumps = board.getLegalJumpsFrom(currentPlayer, move.toRow, move.toCol);
            if (nextJumps != null) {
                return ResponseEntity.ok(createResponse(board.getBoard(), "CONTINUE_JUMP"));
            }
        }

        // 8. Передача ходу та перевірка на перемогу
        currentPlayer = (currentPlayer == CheckersData.RED) ? CheckersData.BLACK : CheckersData.RED;

        if (board.getLegalMoves(currentPlayer) == null) {
            String winner = (currentPlayer == CheckersData.RED) ? "BLACK" : "RED";
            return ResponseEntity.ok(createResponse(board.getBoard(), "WINNER_" + winner));
        }

        return ResponseEntity.ok(createResponse(board.getBoard(), "SUCCESS"));
    }

    private Map<String, Object> createResponse(int[][] boardData, String status) {
        Map<String, Object> response = new HashMap<>();
        response.put("board", boardData);
        response.put("status", status);
        response.put("modifier", currentModifier);
        return response;
    }
}