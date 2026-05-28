package org.chdtu;

import org.chdtu.model.CheckersData;
import org.chdtu.model.CheckersMove;
import org.chdtu.rules.InternationalRuleStrategy;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class AppTest {

    private final InternationalRuleStrategy strategy = new InternationalRuleStrategy();

    @Test
    void testKingTransformation() {
        // Тест T-01: Перетворення дамки
        CheckersData data = new CheckersData();
        data.clearBoard();
        // Ставимо червону шашку на передостанню лінію[cite: 2]
        data.setPieceAt(1, 1, CheckersData.RED);

        CheckersMove move = new CheckersMove(1, 1, 0, 0);
        strategy.makeMove(data, move);

        // Перевіряємо, що тип змінився на KING[cite: 2]
        assertEquals(CheckersData.RED_KING, data.pieceAt(0, 0));
    }

    @Test
    void testMandatoryCapture() {
        // Тест T-02: Обов’язкове взяття[cite: 2]
        CheckersData data = new CheckersData();
        data.clearBoard();

        data.setPieceAt(3, 3, CheckersData.RED);
        data.setPieceAt(2, 2, CheckersData.BLACK); // Фігура під боєм[cite: 2]

        CheckersMove[] moves = strategy.getLegalMoves(data, CheckersData.RED);

        // Перевіряємо, що getLegalMoves повертає лише биття (довжина ходу >= 2)[cite: 2]
        for (CheckersMove m : moves) {
            assertTrue(Math.abs(m.fromRow - m.toRow) >= 2);
        }
    }

    @Test
    void testFlyingKingMove() {
        // Тест T-03: Летюча дамка[cite: 2]
        CheckersData data = new CheckersData();
        data.clearBoard();

        // Дамка на довгій діагоналі[cite: 2]
        data.setPieceAt(0, 0, CheckersData.RED_KING);

        CheckersMove[] moves = strategy.getLegalMovesForPiece(data, CheckersData.RED, 0, 0);

        // Перевіряємо можливість ходу через декілька клітинок (наприклад, на 5,5)[cite: 2]
        boolean canMoveFar = false;
        for (CheckersMove m : moves) {
            if (m.toRow == 5 && m.toCol == 5) {
                canMoveFar = true;
                break;
            }
        }
        assertTrue(canMoveFar);
    }
}