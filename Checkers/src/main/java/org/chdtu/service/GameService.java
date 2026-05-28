package org.chdtu.service;

import org.chdtu.entity.GameSession;
import org.chdtu.model.CheckersData;
import org.chdtu.repository.GameSessionRepository;
import org.chdtu.rules.RuleStrategy;
import org.chdtu.rules.BritishRuleStrategy;
import org.chdtu.rules.InternationalRuleStrategy;
import org.chdtu.rules.BrazilianRuleStrategy; // Додали імпорт бразильської стратегії
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class GameService {

    private final GameSessionRepository gameSessionRepository;
    private final SimpMessagingTemplate messagingTemplate;

    // Впровадження залежностей через конструктор для чистоти архітектури
    public GameService(GameSessionRepository gameSessionRepository,
                       SimpMessagingTemplate messagingTemplate) {
        this.gameSessionRepository = gameSessionRepository;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Створення нової ігрової сесії з динамічним визначенням розміру поля
     */
    @Transactional
    public GameSession createNewGame(String rulesType, Long redPlayerId) {
        GameSession session = new GameSession();
        session.setRuleType(rulesType);
        session.setRedPlayerId(redPlayerId);
        session.setActive(true);

        // 1. Визначаємо стратегію за допомогою розширеної фабричної логіки
        RuleStrategy strategy;
        if (rulesType != null && rulesType.equalsIgnoreCase("International")) {
            strategy = new InternationalRuleStrategy();
        } else if (rulesType != null && rulesType.equalsIgnoreCase("Brazilian")) {
            strategy = new BrazilianRuleStrategy(); // Підтримка бразильських шашок (8х8 з правилами дамок від 10х10)
        } else {
            strategy = new BritishRuleStrategy(); // Дефолтні правила (8х8)
        }

        // 2. Отримуємо коректний розмір дошки безпосередньо зі стратегії (8 або 10)
        int size = strategy.getBoardSize();

        // 3. Ініціалізуємо об'єкт моделі CheckersData під правильний розмір
        CheckersData data = new CheckersData(size);

        // 4. Стратегія розставляє фігури у матриці
        strategy.setUpGame(data);

        // 5. Конвертуємо двовимірний масив у рядок для збереження в базу даних
        String serializedBoard = serializeBoard(data.getBoard());
        session.setBoardState(serializedBoard);

        // Записуємо випадковий модифікатор, якщо система підтримує кастомізацію
        session.setModifier("Класика");

        return gameSessionRepository.save(session);
    }

    /**
     * Обробка підключення другого гравця (чорні фігури) до існуючої гри
     */
    @Transactional
    public GameSession joinGame(Long gameId, Long blackPlayerId) {
        Optional<GameSession> sessionOpt = gameSessionRepository.findById(gameId);
        if (sessionOpt.isPresent()) {
            GameSession session = sessionOpt.get();
            if (session.getBlackPlayerId() == null) {
                session.setBlackPlayerId(blackPlayerId);
                return gameSessionRepository.save(session);
            }
        }
        throw new IllegalStateException("Гра недоступна для підключення або вже заповнена");
    }

    /**
     * Обробка технічної поразки при відключенні одного з користувачів
     */
    @Transactional
    public void processTechnicalLoss(String gameId, String disconnectedUserId) {
        Optional<GameSession> sessionOpt = gameSessionRepository.findById(Long.parseLong(gameId));

        if (sessionOpt.isPresent()) {
            GameSession session = sessionOpt.get();

            if (session.isActive()) {
                Long disconnectedId = Long.parseLong(disconnectedUserId);
                Long winnerId = session.getRedPlayerId().equals(disconnectedId)
                        ? session.getBlackPlayerId()
                        : session.getRedPlayerId();

                session.setActive(false);
                gameSessionRepository.save(session);

                String destination = "/topic/game/" + gameId;
                messagingTemplate.convertAndSend(destination,
                        "SYSTEM: Гравець з ID " + disconnectedUserId + " залишив гру. Технічна поразка.");

                System.out.println("Гру " + gameId + " завершено. Переміг гравець за технічною поразкою: " + winnerId);
            }
        }
    }

    // --- Допоміжні методи для серіалізації/десеріалізації матриці дошки ---

    /**
     * Перетворення двовимірного масиву int[][] у рядок для збереження в текстове поле БД
     */
    private String serializeBoard(int[][] board) {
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

    /**
     * Зворотне відновлення рядка з бази даних у двовимірний масив (матрицю).
     * Захищене від помилок та динамічно визначає розміри стовпців.
     */
    public int[][] deserializeBoard(String boardStr) {
        if (boardStr == null || boardStr.trim().isEmpty()) {
            return new int[8][8]; // Безпечний дефолт
        }

        // Захист на випадок, якщо в базі затесався лівий префікс "8:8|" з логів дебагу
        if (boardStr.contains("|")) {
            boardStr = boardStr.substring(boardStr.indexOf("|") + 1);
        }

        try {
            String[] rows = boardStr.split(";");
            int rowCount = rows.length;

            // Динамічно визначаємо кількість колонок по першому рядку
            String[] firstColTokens = rows[0].split(",");
            int colCount = firstColTokens.length;

            int[][] board = new int[rowCount][colCount];

            for (int i = 0; i < rowCount; i++) {
                String[] cols = rows[i].split(",");
                for (int j = 0; j < colCount; j++) {
                    if (j < cols.length) {
                        // Очищаємо від можливих пробілів чи лівих символів перед парсингом
                        String cellValue = cols[j].replaceAll("[^0-9\\-]", "").trim();
                        if (!cellValue.isEmpty()) {
                            board[i][j] = Integer.parseInt(cellValue);
                        } else {
                            board[i][j] = 0;
                        }
                    }
                }
            }
            return board;

        } catch (Exception e) {
            System.err.println("Помилка десеріалізації дошки! Текст в БД: " + boardStr);
            e.printStackTrace();
            return new int[8][8]; // Гарантує, що гра не впаде з 500, а намалює чисту дошку
        }
    }
}