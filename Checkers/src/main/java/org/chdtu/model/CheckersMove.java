package org.chdtu.model;

public class CheckersMove {
    public int fromRow, fromCol;
    public int toRow, toCol;

    public CheckersMove(int fromRow, int fromCol, int toRow, int toCol) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
    }

    public boolean isJump() {
        return Math.abs(fromRow - toRow) == 2;
    }
}
