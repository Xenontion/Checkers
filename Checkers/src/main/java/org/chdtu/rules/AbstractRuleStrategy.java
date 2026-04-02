package org.chdtu.rules;

import java.util.ArrayList;
import org.chdtu.model.CheckersData;
import org.chdtu.model.CheckersMove;

public abstract class AbstractRuleStrategy implements RuleStrategy {
    protected boolean mandatoryCapture = true;
    protected boolean flyingKings = false;
    protected boolean menCanCaptureBackward = false;
    protected int boardSize = 8;

    @Override
    public int getBoardSize() {
        return boardSize;
    }

    public void setUpGame(CheckersData data) {
        int[][] board = data.getBoard();
        for (int row = 0; row < boardSize; row++) {
            for (int col = 0; col < boardSize; col++) {
                if (row % 2 == col % 2) {
                    if (row < boardSize/2 - 1)
                        board[row][col] = CheckersData.BLACK;
                    else if (row > boardSize/2)
                        board[row][col] = CheckersData.RED;
                    else
                        board[row][col] = CheckersData.EMPTY;
                } else {
                    board[row][col] = CheckersData.EMPTY;
                }
            }
        }
    }

    public void makeMove(CheckersData data, CheckersMove move) {
        int[][] board = data.getBoard();
        int fromRow = move.fromRow, fromCol = move.fromCol, toRow = move.toRow, toCol = move.toCol;
        board[toRow][toCol] = board[fromRow][fromCol];
        board[fromRow][fromCol] = CheckersData.EMPTY;

        if (Math.abs(fromRow - toRow) >= 2) {
            int jumpRow = (fromRow + toRow) / 2;
            int jumpCol = (fromCol + toCol) / 2;
            board[jumpRow][jumpCol] = CheckersData.EMPTY;
        }

        if (toRow == 0 && board[toRow][toCol] == CheckersData.RED)
            board[toRow][toCol] = CheckersData.RED_KING;
        if (toRow == boardSize - 1 && board[toRow][toCol] == CheckersData.BLACK)
            board[toRow][toCol] = CheckersData.BLACK_KING;
    }

    public CheckersMove[] getLegalMoves(CheckersData data, int player) {
        if (player != CheckersData.RED && player != CheckersData.BLACK)
            return null;

        int playerKing = (player == CheckersData.RED) ? CheckersData.RED_KING : CheckersData.BLACK_KING;
        ArrayList<CheckersMove> moves = new ArrayList<>();
        for (int row = 0; row < boardSize; row++) {
            for (int col = 0; col < boardSize; col++) {
                int piece = data.pieceAt(row, col);
                if (piece == player || piece == playerKing) {
                    CheckersMove[] newMoves = getLegalMovesForPiece(data, player, row, col);
                    if (newMoves != null) {
                        for (CheckersMove m : newMoves)
                            moves.add(m);
                    }
                }
            }
        }

        if (moves.size() == 0)
            return null;

        if (mandatoryCapture) {
            boolean hasJump = false;
            for (CheckersMove m : moves) {
                if (m.isJump()) { hasJump = true; break; }
            }
            if (hasJump) {
                ArrayList<CheckersMove> filtered = new ArrayList<>();
                for (CheckersMove m : moves) if (m.isJump()) filtered.add(m);
                moves = filtered;
            }
        }

        CheckersMove[] arr = new CheckersMove[moves.size()];
        moves.toArray(arr);
        return arr;
    }

    public CheckersMove[] getLegalMovesForPiece(CheckersData data, int player, int row, int col) {
        ArrayList<CheckersMove> moves = new ArrayList<>();
        int piece = data.pieceAt(row, col);
        int playerKing = (player == CheckersData.RED) ? CheckersData.RED_KING : CheckersData.BLACK_KING;
        if (piece != player && piece != playerKing)
            return null;

        if (canJump(data, player, row, col, row + 1, col + 1, row + 2, col + 2))
            moves.add(new CheckersMove(row, col, row + 2, col + 2));
        if (canJump(data, player, row, col, row - 1, col + 1, row - 2, col + 2))
            moves.add(new CheckersMove(row, col, row - 2, col + 2));
        if (canJump(data, player, row, col, row + 1, col - 1, row + 2, col - 2))
            moves.add(new CheckersMove(row, col, row + 2, col - 2));
        if (canJump(data, player, row, col, row - 1, col - 1, row - 2, col - 2))
            moves.add(new CheckersMove(row, col, row - 2, col - 2));

        if (moves.size() == 0) {
            boolean isKing = (piece == CheckersData.RED_KING || piece == CheckersData.BLACK_KING);
            int[][] board = data.getBoard();
            int size = board.length;
            if (isKing && flyingKings) {
                int[] dr = {1, 1, -1, -1};
                int[] dc = {1, -1, 1, -1};
                for (int d = 0; d < 4; d++) {
                    int r = row + dr[d];
                    int c = col + dc[d];
                    while (r >= 0 && r < size && c >= 0 && c < size && board[r][c] == CheckersData.EMPTY) {
                        moves.add(new CheckersMove(row, col, r, c));
                        r += dr[d];
                        c += dc[d];
                    }
                }
            } else {
                if (canMove(data, player, row, col, row + 1, col + 1))
                    moves.add(new CheckersMove(row, col, row + 1, col + 1));
                if (canMove(data, player, row, col, row - 1, col + 1))
                    moves.add(new CheckersMove(row, col, row - 1, col + 1));
                if (canMove(data, player, row, col, row + 1, col - 1))
                    moves.add(new CheckersMove(row, col, row + 1, col - 1));
                if (canMove(data, player, row, col, row - 1, col - 1))
                    moves.add(new CheckersMove(row, col, row - 1, col - 1));
            }
        }

        if (moves.size() == 0)
            return null;
        CheckersMove[] arr = new CheckersMove[moves.size()];
        moves.toArray(arr);
        return arr;
    }

    public CheckersMove[] getLegalJumpsFrom(CheckersData data, int player, int row, int col) {
        ArrayList<CheckersMove> moves = new ArrayList<>();
        if (canJump(data, player, row, col, row + 1, col + 1, row + 2, col + 2))
            moves.add(new CheckersMove(row, col, row + 2, col + 2));
        if (canJump(data, player, row, col, row - 1, col + 1, row - 2, col + 2))
            moves.add(new CheckersMove(row, col, row - 2, col + 2));
        if (canJump(data, player, row, col, row + 1, col - 1, row + 2, col - 2))
            moves.add(new CheckersMove(row, col, row + 2, col - 2));
        if (canJump(data, player, row, col, row - 1, col - 1, row - 2, col - 2))
            moves.add(new CheckersMove(row, col, row - 2, col - 2));

        if (moves.size() == 0)
            return null;
        CheckersMove[] arr = new CheckersMove[moves.size()];
        moves.toArray(arr);
        return arr;
    }

    protected boolean canJump(CheckersData data, int player, int r1, int c1, int r2, int c2, int r3, int c3) {
        int[][] board = data.getBoard();
        if (r3 < 0 || r3 >= boardSize || c3 < 0 || c3 >= boardSize)
            return false;
        if (board[r3][c3] != CheckersData.EMPTY)
            return false;
        int piece = board[r1][c1];
        int mid = board[r2][c2];
        if (player == CheckersData.RED) {
            if (piece == CheckersData.RED && r3 > r1 && !menCanCaptureBackward) {
                System.out.println("canJump: RED man cannot jump backward from ("+r1+","+c1+") to ("+r3+","+c3+")");
                return false; // red men can't capture backward
            }
            if (mid != CheckersData.BLACK && mid != CheckersData.BLACK_KING) {
                System.out.println("canJump: RED jump mid is not enemy at ("+r2+","+c2+") val="+mid);
                return false;
            }
            System.out.println("canJump: RED jump allowed from ("+r1+","+c1+") to ("+r3+","+c3+")");
            return true;
        } else {
            if (piece == CheckersData.BLACK && r3 < r1 && !menCanCaptureBackward) {
                System.out.println("canJump: BLACK man cannot jump backward from ("+r1+","+c1+") to ("+r3+","+c3+")");
                return false; // black men can't capture backward
            }
            if (mid != CheckersData.RED && mid != CheckersData.RED_KING) {
                System.out.println("canJump: BLACK jump mid is not enemy at ("+r2+","+c2+") val="+mid);
                return false;
            }
            System.out.println("canJump: BLACK jump allowed from ("+r1+","+c1+") to ("+r3+","+c3+")");
            return true;
        }
    }

    protected boolean canMove(CheckersData data, int player, int r1, int c1, int r2, int c2) {
        int[][] board = data.getBoard();
        if (r2 < 0 || r2 >= boardSize || c2 < 0 || c2 >= boardSize)
            return false;
        if (board[r2][c2] != CheckersData.EMPTY)
            return false;
        int piece = board[r1][c1];
        if (piece == CheckersData.RED) {
            if (r2 >= r1) {
                System.out.println("canMove: RED man cannot move from ("+r1+","+c1+") to ("+r2+","+c2+")");
                return false;
            }
            System.out.println("canMove: RED man can move from ("+r1+","+c1+") to ("+r2+","+c2+")");
            return true;
        } else if (piece == CheckersData.BLACK) {
            if (r2 <= r1) {
                System.out.println("canMove: BLACK man cannot move from ("+r1+","+c1+") to ("+r2+","+c2+")");
                return false;
            }
            System.out.println("canMove: BLACK man can move from ("+r1+","+c1+") to ("+r2+","+c2+")");
            return true;
        }
        return true;
    }
}
