package org.chdtu.model;

import org.chdtu.rules.RuleStrategy;
import java.io.Serializable;

public class CheckersData implements Serializable {

    public static final int EMPTY = 0;
    public static final int RED = 1;
    public static final int RED_KING = 2;
    public static final int BLACK = 3;
    public static final int BLACK_KING = 4;

    private int[][] board;
    private RuleStrategy ruleStrategy;

    public CheckersData() {
        // За замовчуванням 8х8, але розмір може змінитися залежно від правил
        board = new int[8][8];
        setUpGame();
    }

    public void setRuleStrategy(RuleStrategy strategy) {
        this.ruleStrategy = strategy;
    }

    public void setPieceAt(int row, int col, int piece) {
        if (row >= 0 && row < board.length && col >= 0 && col < board[0].length) {
            board[row][col] = piece;
        }
    }

    public int pieceAt(int row, int col) {
        return board[row][col];
    }

    // --- НОВІ МЕТОДИ ДЛЯ МУЛЬТИПЛЕЄРА ---

    /**
     * Перетворює двовимірний масив у рядок для збереження в GameSession (Entity).
     * Формат: "row:col|1,0,3,2,..."
     */
    public String getBoardAsDataString() {
        StringBuilder sb = new StringBuilder();
        int rows = board.length;
        int cols = board[0].length;

        // Зберігаємо розмір дошки на початку, щоб знати як її читати
        sb.append(rows).append(":").append(cols).append("|");

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                sb.append(board[r][c]).append(",");
            }
        }
        return sb.toString();
    }

    /**
     * Відновлює стан дошки з рядка, отриманого з бази даних.
     */
    public void loadFromDataString(String data) {
        if (data == null || !data.contains("|")) return;

        String[] mainParts = data.split("\\|");
        String[] dimensions = mainParts[0].split(":");
        int rows = Integer.parseInt(dimensions[0]);
        int cols = Integer.parseInt(dimensions[1]);

        // Ініціалізуємо масив потрібного розміру (якщо він змінився, напр. 10х10)
        this.board = new int[rows][cols];

        String[] cells = mainParts[1].split(",");
        int k = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (k < cells.length) {
                    board[r][c] = Integer.parseInt(cells[k++]);
                }
            }
        }
    }

    // --- РЕШТА МЕТОДІВ ---

    public void setUpGame() {
        int rows = board.length;
        int cols = board[0].length;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                if (row % 2 != col % 2) {
                    if (row < (rows / 2) - 1) board[row][col] = BLACK;
                    else if (row > (rows / 2)) board[row][col] = RED;
                    else board[row][col] = EMPTY;
                } else {
                    board[row][col] = EMPTY;
                }
            }
        }
    }

    public int[][] getBoard() {
        return board;
    }

    public void makeMove(CheckersMove move) {
        int piece = board[move.fromRow][move.fromCol];
        board[move.toRow][move.toCol] = piece;
        board[move.fromRow][move.fromCol] = EMPTY;

        // Видалення шашки при стрибку (підтримує "довгі" стрибки дамки)
        if (Math.abs(move.fromRow - move.toRow) >= 2) {
            int stepR = (move.toRow > move.fromRow) ? 1 : -1;
            int stepC = (move.toCol > move.fromCol) ? 1 : -1;
            int r = move.fromRow + stepR;
            int c = move.fromCol + stepC;
            while (r != move.toRow) {
                board[r][c] = EMPTY;
                r += stepR;
                c += stepC;
            }
        }

        // Класична коронація (для 10х10 та 8х8)
        if (piece == RED && move.toRow == 0) board[move.toRow][move.toCol] = RED_KING;
        if (piece == BLACK && move.toRow == board.length - 1) board[move.toRow][move.toCol] = BLACK_KING;
    }

    public CheckersMove[] getLegalMoves(int player) {
        if (ruleStrategy == null) return null;
        return ruleStrategy.getLegalMoves(this, player);
    }

    public CheckersMove[] getLegalMovesForPiece(int player, int row, int col) {
        if (ruleStrategy == null) return null;
        return ruleStrategy.getLegalMovesForPiece(this, player, row, col);
    }

    public CheckersMove[] getLegalJumpsFrom(int player, int row, int col) {
        if (ruleStrategy == null) return null;
        return ruleStrategy.getLegalJumpsFrom(this, player, row, col);
    }
}