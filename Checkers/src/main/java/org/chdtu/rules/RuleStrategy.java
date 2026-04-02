package org.chdtu.rules;

import org.chdtu.model.CheckersData;
import org.chdtu.model.CheckersMove;

public interface RuleStrategy {
    void setUpGame(CheckersData data);
    void makeMove(CheckersData data, CheckersMove move);
    CheckersMove[] getLegalMoves(CheckersData data, int player);
    CheckersMove[] getLegalMovesForPiece(CheckersData data, int player, int row, int col);
    CheckersMove[] getLegalJumpsFrom(CheckersData data, int player, int row, int col);
    int getBoardSize();
}
