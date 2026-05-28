package org.chdtu.model;

import org.chdtu.rules.RuleStrategy;
import org.chdtu.model.CheckersMove;
import java.io.Serializable;
import java.util.Arrays;

public class CheckersData implements Serializable {

    public static final int EMPTY = 0;
    public static final int RED = 1;
    public static final int RED_KING = 2;
    public static final int BLACK = 3;
    public static final int BLACK_KING = 4;

    private int[][] board;
    private RuleStrategy ruleStrategy;

    public CheckersData() {
        this.board = new int[8][8];
        setUpGame();
    }

    public CheckersData(int size) {
        this.board = new int[size][size];
        setUpGame();
    }

    public void clearBoard() {
        for (int[] row : board) {
            Arrays.fill(row, EMPTY);
        }
    }

    public void setBoard(int[][] board) {
        this.board = board;
    }

    public void setRuleStrategy(RuleStrategy strategy) {
        this.ruleStrategy = strategy;
        int size = strategy.getBoardSize();
        if (board.length != size) {
            board = new int[size][size];
            setUpGame();
        }
    }

    public void setPieceAt(int row, int col, int piece) {
        if (row >= 0 && row < board.length && col >= 0 && col < board[0].length) {
            board[row][col] = piece;
        }
    }

    public int pieceAt(int row, int col) {
        if (row >= 0 && row < board.length && col >= 0 && col < board[0].length) {
            return board[row][col];
        }
        return EMPTY;
    }

    public String getBoardAsDataString() {
        StringBuilder sb = new StringBuilder();
        int rows = board.length;
        int cols = board[0].length;
        sb.append(rows).append(":").append(cols).append("|");
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                sb.append(board[r][c]).append(",");
            }
        }
        return sb.toString();
    }

    public void loadFromDataString(String data) {
        if (data == null || !data.contains("|")) return;
        String[] mainParts = data.split("\\|");
        String[] dimensions = mainParts[0].split(":");
        int rows = Integer.parseInt(dimensions[0]);
        int cols = Integer.parseInt(dimensions[1]);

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


    public void setUpGame() {
        clearBoard();
        int rows = board.length;
        int cols = board[0].length;
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                if (row % 2 != col % 2) {
                    if (row < (rows / 2) - 1) board[row][col] = BLACK;
                    else if (row > (rows / 2)) board[row][col] = RED;
                }
            }
        }
    }

    public int[][] getBoard() {
        return board;
    }

    public void makeMove(CheckersMove move) {
        if (ruleStrategy != null) {
            ruleStrategy.makeMove(this, move);
            return;
        }

        int piece = board[move.fromRow][move.fromCol];
        board[move.toRow][move.toCol] = piece;
        board[move.fromRow][move.fromCol] = EMPTY;

        if (Math.abs(move.fromRow - move.toRow) >= 2) {
            int stepR = (move.toRow > move.fromRow) ? 1 : -1;
            int stepC = (move.toCol > move.fromCol) ? 1 : -1;
            int r = move.fromRow + stepR;
            int c = move.fromCol + stepC;
            while (r != move.toRow) {
                board[r][c] = EMPTY;
                r += stepR; c += stepC;
            }
        }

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