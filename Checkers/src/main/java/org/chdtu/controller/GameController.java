package org.chdtu.controller;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.chdtu.entity.GameSession;
import org.chdtu.model.CheckersData;
import org.chdtu.model.CheckersMove;
import org.chdtu.repository.GameSessionRepository;
import org.chdtu.rules.*;
import org.chdtu.service.UserService;
import org.chdtu.service.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/game")
public class GameController {

    @Autowired
    private UserService userService;

    @Autowired
    private GameSessionRepository gameSessionRepository;

    @Autowired
    private GameService gameService; // Інжектуємо наш сервіс із динамічною логікою розміру поля

    @PersistenceContext
    private EntityManager entityManager;

    private final String[] modifiers = {
            "Втомлена дамка", "Мирні шашки", "Тил під захистом",
            "Важкі кроки", "Камікадзе", "Обмежений вибір", "Швидка коронація"
    };

    /**
     * Створення нової гри з урахуванням обраної стратегії правил (8х8 або 10х10)
     */
    @PostMapping("/new")
    @Transactional
    public ResponseEntity<?> createNewGame(@RequestParam String rules, @RequestParam Long redId) {
        // 1. Делегуємо створення сесії сервісу, який правильно розраховує boardSize
        GameSession session = gameService.createNewGame(rules, redId);

        // 2. Додаємо випадковий ігровий модифікатор
        session.setCurrentPlayer(CheckersData.RED);
        session.setModifier(modifiers[new Random().nextInt(modifiers.length)]);

        // Візуально синхронізуємо зміни та зберігаємо в базу H2
        GameSession saved = gameSessionRepository.saveAndFlush(session);

        // 3. Відновлюємо правильну матрицю (8х8 або 10х10) з рядка бази для відповіді клієнту
        int[][] boardMatrix = gameService.deserializeBoard(saved.getBoardState());

        Map<String, Object> response = new HashMap<>();
        response.put("gameId", saved.getId());
        response.put("modifier", saved.getModifier());
        response.put("board", boardMatrix); // Фронтенд отримає правильну довжину масиву
        return ResponseEntity.ok(response);
    }

    /**
     * Оновлено: приєднання другого гравця тепер повністю проходить через GameService,
     * що гарантує цілісність даних та коректний стан дошки для Чорних.
     */
    @PostMapping("/join")
    @Transactional
    public ResponseEntity<?> joinGame(@RequestParam Long blackId) {
        // Шукаємо першу активну сесію, де ще немає другого гравця
        Optional<GameSession> sessionOpt = gameSessionRepository.findFirstByActiveTrueAndBlackPlayerIdIsNull();

        if (sessionOpt.isPresent()) {
            GameSession session = sessionOpt.get();

            // Викликаємо оновлений бізнес-метод сервісу
            GameSession updatedSession = gameService.joinGame(session.getId(), blackId);

            Map<String, Object> response = new HashMap<>();
            response.put("gameId", updatedSession.getId());
            response.put("status", "JOINED");
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body("Немає доступних ігор для приєднання");
        }
    }

    @GetMapping("/moves")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getAvailableMoves(@RequestParam Long gameId, @RequestParam int row, @RequestParam int col) {
        entityManager.clear(); // Очищуємо кеш перед читанням для мультиплеєра
        Optional<GameSession> sessionOpt = gameSessionRepository.findById(gameId);
        if (sessionOpt.isEmpty()) return ResponseEntity.notFound().build();

        GameSession session = sessionOpt.get();

        // Створюємо динамічний об'єкт CheckersData на основі розміру збереженої плати
        int[][] currentBoard = gameService.deserializeBoard(session.getBoardState());
        CheckersData board = new CheckersData(currentBoard.length);
        board.setBoard(currentBoard);
        board.setRuleStrategy(getStrategy(session.getRuleType()));

        int piece = board.pieceAt(row, col);
        int currentPlayer = session.getCurrentPlayer();

        if (piece == CheckersData.EMPTY ||
                (currentPlayer == CheckersData.RED && piece > 2) ||
                (currentPlayer == CheckersData.BLACK && piece <= 2)) {
            return ResponseEntity.ok(Collections.emptyList());
        }

        CheckersMove[] allLegalMoves = board.getLegalMoves(currentPlayer);
        List<CheckersMove> filteredMoves = new ArrayList<>();
        if (allLegalMoves != null) {
            for (CheckersMove m : allLegalMoves) {
                if (m.fromRow == row && m.fromCol == col) filteredMoves.add(m);
            }
        }
        return ResponseEntity.ok(filteredMoves);
    }

    /**
     * Повернення поточного статусу та актуальної матриці поля без кешування браузером
     */
    @GetMapping("/status/{gameId}")
    @Transactional(readOnly = true)
    public ResponseEntity<?> getGameStatus(@PathVariable Long gameId) {
        entityManager.clear(); // Ключовий момент для синхронізації ходів двох гравців
        Optional<GameSession> sessionOpt = gameSessionRepository.findById(gameId);
        if (sessionOpt.isEmpty()) return ResponseEntity.notFound().build();

        GameSession session = sessionOpt.get();

        // Замість нью-хардкоду дістаємо чисту матрицю безпосередньо з десеріалізатора сервісу
        int[][] boardMatrix = gameService.deserializeBoard(session.getBoardState());

        Map<String, Object> response = new HashMap<>();
        response.put("board", boardMatrix); // Поле віддасться як 10х10 або 8х8
        response.put("currentPlayer", session.getCurrentPlayer());
        response.put("modifier", session.getModifier());
        response.put("blackPlayerId", session.getBlackPlayerId());
        response.put("active", session.isActive());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache().mustRevalidate())
                .body(response);
    }

    @PostMapping("/move/{gameId}")
    @Transactional
    public ResponseEntity<?> makeMove(@PathVariable Long gameId, @RequestBody CheckersMove move) {
        Optional<GameSession> sessionOpt = gameSessionRepository.findById(gameId);
        if (sessionOpt.isEmpty()) return ResponseEntity.notFound().build();

        GameSession session = sessionOpt.get();
        if (!session.isActive()) return ResponseEntity.badRequest().body("Гра вже завершена");

        // Відновлюємо правильний розмір об'єкта логіки
        int[][] currentBoard = gameService.deserializeBoard(session.getBoardState());
        CheckersData board = new CheckersData(currentBoard.length);
        board.setBoard(currentBoard);
        board.setRuleStrategy(getStrategy(session.getRuleType()));

        int currentPlayer = session.getCurrentPlayer();
        CheckersMove[] legalMoves = board.getLegalMoves(currentPlayer);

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

        if (!isLegal) return ResponseEntity.badRequest().body("Хід заборонено!");

        board.makeMove(move);
        processModifiersAfterMove(board, move, session.getModifier(), currentPlayer);

        // Оновлено серіалізацію: тепер використовуємо уніфікований метод serializeBoard з нашого GameService
        String serializedStr = serializeCustomBoard(board.getBoard());

        if (move.isJump() && !"Втомлена дамка".equals(session.getModifier())) {
            CheckersMove[] nextJumps = board.getLegalJumpsFrom(currentPlayer, move.toRow, move.toCol);
            if (nextJumps != null && nextJumps.length > 0) {
                session.setBoardState(serializedStr);
                gameSessionRepository.saveAndFlush(session);

                Map<String, Object> jumpRes = new HashMap<>();
                jumpRes.put("board", board.getBoard());
                jumpRes.put("status", "CONTINUE_JUMP");
                return ResponseEntity.ok(jumpRes);
            }
        }

        session.setCurrentPlayer(currentPlayer == CheckersData.RED ? CheckersData.BLACK : CheckersData.RED);

        if (board.getLegalMoves(session.getCurrentPlayer()) == null) {
            String winnerColor = (session.getCurrentPlayer() == CheckersData.RED) ? "BLACK" : "RED";
            updateFinalStatistics(session, winnerColor);
            session.setActive(false);
        }

        session.setBoardState(serializedStr);
        gameSessionRepository.saveAndFlush(session);

        return ResponseEntity.ok(Map.of("board", board.getBoard(), "status", "SUCCESS"));
    }

    private void updateFinalStatistics(GameSession session, String winnerColor) {
        if (winnerColor.equals("RED")) {
            userService.updateStats(session.getRedPlayerId(), session.getBlackPlayerId());
        } else {
            userService.updateStats(session.getBlackPlayerId(), session.getRedPlayerId());
        }
    }

    /**
     * Безпечне визначення стратегії правил з ігноруванням регістру рядка (Case-Insensitive)
     */
    private RuleStrategy getStrategy(String type) {
        if (type == null) return new BritishRuleStrategy();
        if (type.equalsIgnoreCase("International")) return new InternationalRuleStrategy();
        if (type.equalsIgnoreCase("Brazilian")) return new BrazilianRuleStrategy();
        return new BritishRuleStrategy();
    }

    private void processModifiersAfterMove(CheckersData board, CheckersMove move, String mod, int player) {
        if ("Камікадзе".equals(mod) && move.isJump()) {
            board.setPieceAt(move.toRow, move.toCol, CheckersData.EMPTY);
        }
    }

    /**
     * Утилітарний метод для поточної серіалізації ходів всередині контролера,
     * який повністю дублює логіку роздільників нашого GameService (";" та ",").
     */
    private String serializeCustomBoard(int[][] board) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < board.length; i++) {
            for (int j = 0; j < board[i].length; j++) {
                sb.append(board[i][j]);
                if (j < board[i].length - 1) sb.append(",");
            }
            if (i < board.length - 1) sb.append(";");
        }
        return sb.toString();
    }
}