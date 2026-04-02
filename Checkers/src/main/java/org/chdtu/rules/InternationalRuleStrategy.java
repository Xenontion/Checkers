package org.chdtu.rules;

import java.util.ArrayList;
import org.chdtu.model.CheckersData;
import org.chdtu.model.CheckersMove;

public class InternationalRuleStrategy extends AbstractRuleStrategy {
    public InternationalRuleStrategy() {
        // International draughts (simplified): mandatory capture, flying kings, men can capture backward
        this.mandatoryCapture = true;
        this.flyingKings = true;
        this.menCanCaptureBackward = true;
        this.boardSize = 10; // international uses 10x10; CheckersData currently uses 8x8 but architecture supports size
    }

    @Override
    public void setUpGame(CheckersData data) {
        if (data.getBoard().length != boardSize) {
            this.boardSize = data.getBoard().length;
        }
        super.setUpGame(data);
    }

    @Override
    public CheckersMove[] getLegalMoves(CheckersData data, int player) {
        int globalMax = 0;
        int size = data.getBoard().length;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                int piece = data.pieceAt(r, c);
                if (piece == player || piece == (player == CheckersData.RED ? CheckersData.RED_KING : CheckersData.BLACK_KING)) {
                    int max = maxCapturesFrom(data.getBoard(), player, r, c, piece == CheckersData.RED_KING || piece == CheckersData.BLACK_KING);
                    if (max > globalMax)
                        globalMax = max;
                }
            }
        }
        System.out.println("International.getLegalMoves: globalMax="+globalMax+" player="+player);

        ArrayList<CheckersMove> moves = new ArrayList<>();
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                int piece = data.pieceAt(r, c);
                if (piece == player || piece == (player == CheckersData.RED ? CheckersData.RED_KING : CheckersData.BLACK_KING)) {
                    if (globalMax > 0) {
                        ArrayList<CheckersMove> initials = initialJumpsLeadingToMax(data.getBoard(), player, r, c, piece, globalMax);
                        moves.addAll(initials);
                    } else {
                        CheckersMove[] normal = super.getLegalMovesForPiece(data, player, r, c);
                        if (normal != null) {
                            for (CheckersMove m : normal)
                                moves.add(m);
                        }
                    }
                }
            }
        }

        if (moves.size() == 0)
            return null;
        CheckersMove[] arr = new CheckersMove[moves.size()];
        moves.toArray(arr);
        return arr;
    }

    @Override
    public CheckersMove[] getLegalMovesForPiece(CheckersData data, int player, int row, int col) {
        int globalMax = 0;
        int size = data.getBoard().length;
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                int piece = data.pieceAt(r, c);
                if (piece == player || piece == (player == CheckersData.RED ? CheckersData.RED_KING : CheckersData.BLACK_KING)) {
                    int max = maxCapturesFrom(data.getBoard(), player, r, c, piece == CheckersData.RED_KING || piece == CheckersData.BLACK_KING);
                    if (max > globalMax)
                        globalMax = max;
                }
            }
        }
        System.out.println("International.getLegalMovesForPiece: globalMax="+globalMax+" at("+row+","+col+") player="+player);

        ArrayList<CheckersMove> moves = new ArrayList<>();
        int piece = data.pieceAt(row, col);
        if (piece != player && piece != (player == CheckersData.RED ? CheckersData.RED_KING : CheckersData.BLACK_KING))
            return null;

        if (globalMax > 0) {
            moves.addAll(initialJumpsLeadingToMax(data.getBoard(), player, row, col, piece, globalMax));
        } else {
            CheckersMove[] normal = super.getLegalMovesForPiece(data, player, row, col);
            if (normal != null) {
                for (CheckersMove m : normal)
                    moves.add(m);
            }
        }

        if (moves.size() == 0)
            return null;
        CheckersMove[] arr = new CheckersMove[moves.size()];
        moves.toArray(arr);
        return arr;
    }

    @Override
    public CheckersMove[] getLegalJumpsFrom(CheckersData data, int player, int row, int col) {
        ArrayList<CheckersMove> moves = new ArrayList<>();
        int piece = data.pieceAt(row, col);
        boolean isKing = piece == CheckersData.RED_KING || piece == CheckersData.BLACK_KING;
        if (isKing && flyingKings) {
            int size = data.getBoard().length;
            int[][] board = data.getBoard();
            int[] dr = {1,1,-1,-1};
            int[] dc = {1,-1,1,-1};
            for (int d=0; d<4; d++){
                int r = row + dr[d], c = col + dc[d];
                while (r >=0 && r < size && c>=0 && c<size && board[r][c] == CheckersData.EMPTY){ r += dr[d]; c += dc[d]; }
                if (r >=0 && r < size && c>=0 && c<size){
                    int midR = r, midC = c;
                    int val = board[midR][midC];
                    if ((player==CheckersData.RED && (val==CheckersData.BLACK || val==CheckersData.BLACK_KING)) ||
                            (player==CheckersData.BLACK && (val==CheckersData.RED || val==CheckersData.RED_KING))) {
                        int lr = midR + dr[d], lc = midC + dc[d];
                        while (lr>=0 && lr<size && lc>=0 && lc<size){
                            if (board[lr][lc] == CheckersData.EMPTY){
                                moves.add(new CheckersMove(row,col,lr,lc));
                            } else break;
                            lr += dr[d]; lc += dc[d];
                        }
                    }
                }
            }
        } else {
            if (canJump(data, player, row, col, row + 1, col + 1, row + 2, col + 2))
                moves.add(new CheckersMove(row, col, row + 2, col + 2));
            if (canJump(data, player, row, col, row - 1, col + 1, row - 2, col + 2))
                moves.add(new CheckersMove(row, col, row - 2, col + 2));
            if (canJump(data, player, row, col, row + 1, col - 1, row + 2, col - 2))
                moves.add(new CheckersMove(row, col, row + 2, col - 2));
            if (canJump(data, player, row, col, row - 1, col - 1, row - 2, col - 2))
                moves.add(new CheckersMove(row, col, row - 2, col - 2));
        }

        if (moves.size() == 0)
            return null;
        CheckersMove[] arr = new CheckersMove[moves.size()];
        moves.toArray(arr);
        return arr;
    }

    @Override
    public void makeMove(CheckersData data, CheckersMove move) {
        int fromRow = move.fromRow, fromCol = move.fromCol, toRow = move.toRow, toCol = move.toCol;
        int[][] board = data.getBoard();
        int moving = board[fromRow][fromCol];
        board[toRow][toCol] = moving;
        board[fromRow][fromCol] = CheckersData.EMPTY;
        if (Math.abs(fromRow - toRow) >= 2) {
            int capR = (fromRow + toRow)/2;
            int capC = (fromCol + toCol)/2;
            if (flyingKings && (moving == CheckersData.RED_KING || moving == CheckersData.BLACK_KING) && Math.abs(fromRow-toRow) > 2) {
                int dr = Integer.signum(toRow - fromRow);
                int dc = Integer.signum(toCol - fromCol);
                int r = fromRow + dr, c = fromCol + dc;
                while (r != toRow && c != toCol) {
                    if (board[r][c] != CheckersData.EMPTY && board[r][c] != moving) {
                        board[r][c] = CheckersData.EMPTY;
                        break;
                    }
                    r += dr; c += dc;
                }
            } else {
                board[capR][capC] = CheckersData.EMPTY;
            }
        }

        boolean becameKing = false;
        if (toRow == 0 && board[toRow][toCol] == CheckersData.RED)
            becameKing = true;
        if (toRow == board.length-1 && board[toRow][toCol] == CheckersData.BLACK)
            becameKing = true;

        if (becameKing) {
            CheckersMove[] cont = getLegalJumpsFrom(data, moving==CheckersData.RED?CheckersData.RED:CheckersData.BLACK, toRow, toCol);
            if (cont == null) {
                if (board[toRow][toCol] == CheckersData.RED)
                    board[toRow][toCol] = CheckersData.RED_KING;
                if (board[toRow][toCol] == CheckersData.BLACK)
                    board[toRow][toCol] = CheckersData.BLACK_KING;
            }
        }
    }

    private int maxCapturesFrom(int[][] boardState, int player, int r, int c, boolean isKing) {
        int size = boardState.length;
        int piece = boardState[r][c];
        int best = 0;
        if (piece == CheckersData.EMPTY) return 0;

        if (isKing && flyingKings) {
            int[] dr = {1,1,-1,-1};
            int[] dc = {1,-1,1,-1};
            for (int d=0; d<4; d++){
                int rr = r + dr[d], cc = c + dc[d];
                while (rr>=0 && rr<size && cc>=0 && cc<size && boardState[rr][cc]==CheckersData.EMPTY){ rr+=dr[d]; cc+=dc[d]; }
                if (rr>=0 && rr<size && cc>=0 && cc<size){
                    int val = boardState[rr][cc];
                    if ((player==CheckersData.RED && (val==CheckersData.BLACK || val==CheckersData.BLACK_KING)) || (player==CheckersData.BLACK && (val==CheckersData.RED || val==CheckersData.RED_KING))){
                        int lr = rr + dr[d], lc = cc + dc[d];
                        while (lr>=0 && lr<size && lc>=0 && lc<size){
                            if (boardState[lr][lc]==CheckersData.EMPTY){
                                int[][] copy = copyBoard(boardState);
                                copy[lr][lc] = copy[r][c];
                                copy[r][c] = CheckersData.EMPTY;
                                copy[rr][cc] = CheckersData.EMPTY;
                                int resc = 1 + maxCapturesFrom(copy, player, lr, lc, true);
                                if (resc > best) best = resc;
                            } else break;
                            lr += dr[d]; lc += dc[d];
                        }
                    }
                }
            }
        } else {
            int[][] deltas = {{1,1},{-1,1},{1,-1},{-1,-1}};
            for (int[] d : deltas) {
                int r2 = r + d[0], c2 = c + d[1], r3 = r + 2*d[0], c3 = c + 2*d[1];
                if (r3<0 || r3>=size || c3<0 || c3>=size) continue;
                int mid = boardState[r2][c2];
                if (boardState[r3][c3] != CheckersData.EMPTY) continue;
                if (player==CheckersData.RED) {
                    if ((boardState[r][c]==CheckersData.RED && r3>r && !menCanCaptureBackward)) continue;
                    if (!(mid==CheckersData.BLACK || mid==CheckersData.BLACK_KING)) continue;
                } else {
                    if ((boardState[r][c]==CheckersData.BLACK && r3<r && !menCanCaptureBackward)) continue;
                    if (!(mid==CheckersData.RED || mid==CheckersData.RED_KING)) continue;
                }
                int[][] copy = copyBoard(boardState);
                copy[r3][c3] = copy[r][c];
                copy[r][c] = CheckersData.EMPTY;
                copy[r2][c2] = CheckersData.EMPTY;
                boolean promoted = false;
                if (copy[r3][c3]==CheckersData.RED && r3==0) promoted = true;
                if (copy[r3][c3]==CheckersData.BLACK && r3==size-1) promoted = true;
                boolean nextIsKing = isKing || promoted;
                if (promoted) nextIsKing = isKing;
                int resc = 1 + maxCapturesFrom(copy, player, r3, c3, nextIsKing);
                if (resc > best) best = resc;
            }
        }
        return best;
    }

    private ArrayList<CheckersMove> initialJumpsLeadingToMax(int[][] boardState, int player, int r, int c, int piece, int targetMax) {
        ArrayList<CheckersMove> res = new ArrayList<>();
        int size = boardState.length;
        boolean isKing = piece==CheckersData.RED_KING || piece==CheckersData.BLACK_KING;
        if (isKing && flyingKings) {
            int[] dr = {1,1,-1,-1};
            int[] dc = {1,-1,1,-1};
            for (int d=0; d<4; d++){
                int rr = r + dr[d], cc = c + dc[d];
                while (rr>=0 && rr<size && cc>=0 && cc<size && boardState[rr][cc]==CheckersData.EMPTY){ rr+=dr[d]; cc+=dc[d]; }
                if (rr>=0 && rr<size && cc>=0 && cc<size){
                    int val = boardState[rr][cc];
                    if ((player==CheckersData.RED && (val==CheckersData.BLACK || val==CheckersData.BLACK_KING)) ||
                            (player==CheckersData.BLACK && (val==CheckersData.RED || val==CheckersData.RED_KING))){
                        int lr = rr + dr[d], lc = cc + dc[d];
                        while (lr>=0 && lr<size && lc>=0 && lc<size){
                            if (boardState[lr][lc] == CheckersData.EMPTY){
                                int[][] copy = copyBoard(boardState);
                                copy[lr][lc] = copy[r][c];
                                copy[r][c] = CheckersData.EMPTY;
                                copy[rr][cc] = CheckersData.EMPTY;
                                int got = 1 + maxCapturesFrom(copy, player, lr, lc, true);
                                if (got == targetMax) res.add(new CheckersMove(r,c,lr,lc));
                            } else break;
                            lr += dr[d]; lc += dc[d];
                        }
                    }
                }
            }
        } else {
            int[][] deltas = {{1,1},{-1,1},{1,-1},{-1,-1}};
            for (int[] d : deltas) {
                int r2 = r + d[0], c2 = c + d[1], r3 = r + 2*d[0], c3 = c + 2*d[1];
                if (r3<0 || r3>=size || c3<0 || c3>=size) continue;
                int mid = boardState[r2][c2];
                if (boardState[r3][c3] != CheckersData.EMPTY) continue;
                if (player==CheckersData.RED) {
                    if ((boardState[r][c]==CheckersData.RED && r3>r && !menCanCaptureBackward)) continue;
                    if (!(mid==CheckersData.BLACK || mid==CheckersData.BLACK_KING)) continue;
                } else {
                    if ((boardState[r][c]==CheckersData.BLACK && r3<r && !menCanCaptureBackward)) continue;
                    if (!(mid==CheckersData.RED || mid==CheckersData.RED_KING)) continue;
                }
                int[][] copy = copyBoard(boardState);
                copy[r3][c3] = copy[r][c];
                copy[r][c] = CheckersData.EMPTY;
                copy[r2][c2] = CheckersData.EMPTY;
                boolean promoted = false;
                if (copy[r3][c3]==CheckersData.RED && r3==0) promoted = true;
                if (copy[r3][c3]==CheckersData.BLACK && r3==size-1) promoted = true;
                boolean nextIsKing = isKing || promoted;
                if (promoted) nextIsKing = isKing;
                int got = 1 + maxCapturesFrom(copy, player, r3, c3, nextIsKing);
                if (got == targetMax) res.add(new CheckersMove(r,c,r3,c3));
            }
        }
        return res;
    }

    private int[][] copyBoard(int[][] src){
        int n = src.length;
        int[][] dst = new int[n][n];
        for (int i=0;i<n;i++) System.arraycopy(src[i],0,dst[i],0,n);
        return dst;
    }
}
