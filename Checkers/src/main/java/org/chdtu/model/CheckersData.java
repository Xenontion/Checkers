package org.chdtu.model;

import org.chdtu.rules.RuleStrategy;
import java.io.Serializable;

public class CheckersData implements Serializable {

    // Константи для типів шашок
    public static final int EMPTY = 0;
    public static final int RED = 1;
    public static final int RED_KING = 2;
    public static final int BLACK = 3;
    public static final int BLACK_KING = 4;

    private int[][] board;
    private RuleStrategy ruleStrategy;

    public CheckersData() {
        board = new int[8][8];
        setUpGame();
    }

    public void setRuleStrategy(RuleStrategy strategy) {
        this.ruleStrategy = strategy;
    }

    // МЕТОД, ЯКОГО НЕ ВИСТАЧАЛО
    public void setPieceAt(int row, int col, int piece) {
        if (row >= 0 && row < board.length && col >= 0 && col < board[0].length) {
            board[row][col] = piece;
        }
    }

    public int pieceAt(int row, int col) {
        return board[row][col];
    }

    public void setUpGame() {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                if (row % 2 != col % 2) {
                    if (row < 3) board[row][col] = BLACK;
                    else if (row > 4) board[row][col] = RED;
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

        // Переміщення фігури
        board[move.toRow][move.toCol] = piece;
        board[move.fromRow][move.fromCol] = EMPTY;

        // Якщо був стрибок (взяття), видаляємо побиту шашку
        if (Math.abs(move.fromRow - move.toRow) == 2) {
            int jumpRow = (move.fromRow + move.toRow) / 2;
            int jumpCol = (move.fromCol + move.toCol) / 2;
            board[jumpRow][jumpCol] = EMPTY;
        }

        // Коронація дамки (класична)
        if (piece == RED && move.toRow == 0) board[move.toRow][move.toCol] = RED_KING;
        if (piece == BLACK && move.toRow == 7) board[move.toRow][move.toCol] = BLACK_KING;
    }

    // Методи для отримання можливих ходів (використовуються в GameController)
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