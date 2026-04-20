package com.reygieceliz.damaboardgame;

import java.util.ArrayList;
import java.util.List;

public class DamaGame {
    public static final int EMPTY = 0;
    public static final int BLUE_PIECE = 1;
    public static final int RED_PIECE = 2;
    public static final int BLUE_DAMA = 3;
    public static final int RED_DAMA = 4;

    private int[][] board;
    private int boardSize = 8;
    private int currentPlayer = RED_PIECE;
    private boolean mustCapture = false;
    private int forcedPieceRow = -1;
    private int forcedPieceCol = -1;

    public DamaGame() {
        board = new int[boardSize][boardSize];
        resetBoard();
    }

    public void resetBoard() {
        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                board[r][c] = EMPTY;
                if ((r + c) % 2 != 0) {
                    if (r < 3) board[r][c] = BLUE_PIECE;
                    else if (r > 4) board[r][c] = RED_PIECE;
                }
            }
        }
        currentPlayer = RED_PIECE;
        forcedPieceRow = -1;
        forcedPieceCol = -1;
        checkIfMustCapture();
    }

    public int getPiece(int row, int col) {
        if (row < 0 || row >= boardSize || col < 0 || col >= boardSize) return EMPTY;
        return board[row][col];
    }

    public boolean movePiece(int fromRow, int fromCol, int toRow, int toCol) {
        int piece = board[fromRow][fromCol];
        
        // 1. Must be current player's piece
        if (!isPlayerPiece(piece, currentPlayer)) return false;

        // If a specific piece is forced (multi-capture), only that piece can move
        if (forcedPieceRow != -1 && (fromRow != forcedPieceRow || fromCol != forcedPieceCol)) {
            return false;
        }

        // 2. Target must be empty and a dark square
        if (getPiece(toRow, toCol) != EMPTY || (toRow + toCol) % 2 == 0) return false;

        int rowDiff = toRow - fromRow;
        int colDiff = toCol - fromCol;
        int absRowDiff = Math.abs(rowDiff);
        int absColDiff = Math.abs(colDiff);

        // 3. Movement logic
        if (piece == RED_PIECE || piece == BLUE_PIECE) {
            // Normal piece: diagonal 1 step or capture jump 2 steps
            if (absRowDiff == 1 && absColDiff == 1) {
                if (mustCapture) return false; // If there's a capture available, you must take it
                
                // Normal pieces move forward
                if (piece == RED_PIECE && rowDiff > 0) return false; // Red moves up (negative rowDiff)
                if (piece == BLUE_PIECE && rowDiff < 0) return false; // Blue moves down (positive rowDiff)

                executeMove(fromRow, fromCol, toRow, toCol);
                return true;
            } else if (absRowDiff == 2 && absColDiff == 2) {
                // Potential capture
                int midRow = (fromRow + toRow) / 2;
                int midCol = (fromCol + toCol) / 2;
                int midPiece = board[midRow][midCol];

                if (midPiece != EMPTY && !isPlayerPiece(midPiece, currentPlayer)) {
                    executeCapture(fromRow, fromCol, toRow, toCol, midRow, midCol);
                    return true;
                }
            }
        } else {
            // Dama (King): moves any number of squares diagonally
            if (absRowDiff == absColDiff) {
                int stepRow = rowDiff / absRowDiff;
                int stepCol = colDiff / absColDiff;
                
                int piecesBetween = 0;
                int captureRow = -1, captureCol = -1;

                for (int i = 1; i < absRowDiff; i++) {
                    int r = fromRow + i * stepRow;
                    int c = fromCol + i * stepCol;
                    if (board[r][c] != EMPTY) {
                        if (isPlayerPiece(board[r][c], currentPlayer)) return false; // Blocked by own
                        piecesBetween++;
                        captureRow = r;
                        captureCol = c;
                    }
                }

                if (piecesBetween == 0) {
                    if (mustCapture) return false;
                    executeMove(fromRow, fromCol, toRow, toCol);
                    return true;
                } else if (piecesBetween == 1) {
                    executeCapture(fromRow, fromCol, toRow, toCol, captureRow, captureCol);
                    return true;
                }
            }
        }

        return false;
    }

    private void executeMove(int fromRow, int fromCol, int toRow, int toCol) {
        board[toRow][toCol] = board[fromRow][fromCol];
        board[fromRow][fromCol] = EMPTY;
        promoteIfNecessary(toRow, toCol);
        forcedPieceRow = -1;
        forcedPieceCol = -1;
        switchTurn();
    }

    private void executeCapture(int fromRow, int fromCol, int toRow, int toCol, int capRow, int capCol) {
        board[toRow][toCol] = board[fromRow][fromCol];
        board[fromRow][fromCol] = EMPTY;
        board[capRow][capCol] = EMPTY;
        promoteIfNecessary(toRow, toCol);

        // Check for multi-capture
        if (canCaptureMore(toRow, toCol)) {
            mustCapture = true;
            forcedPieceRow = toRow;
            forcedPieceCol = toCol;
        } else {
            forcedPieceRow = -1;
            forcedPieceCol = -1;
            switchTurn();
        }
    }

    private void promoteIfNecessary(int row, int col) {
        if (board[row][col] == RED_PIECE && row == 0) board[row][col] = RED_DAMA;
        if (board[row][col] == BLUE_PIECE && row == boardSize - 1) board[row][col] = BLUE_DAMA;
    }

    private void switchTurn() {
        currentPlayer = (currentPlayer == RED_PIECE) ? BLUE_PIECE : RED_PIECE;
        checkIfMustCapture();
    }

    private boolean isPlayerPiece(int piece, int player) {
        if (player == RED_PIECE) return piece == RED_PIECE || piece == RED_DAMA;
        if (player == BLUE_PIECE) return piece == BLUE_PIECE || piece == BLUE_DAMA;
        return false;
    }

    private void checkIfMustCapture() {
        mustCapture = false;
        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                if (isPlayerPiece(board[r][c], currentPlayer) && canCaptureMore(r, c)) {
                    mustCapture = true;
                    return;
                }
            }
        }
    }

    private boolean canCaptureMore(int row, int col) {
        int piece = board[row][col];
        int[][] dirs = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

        if (piece == RED_PIECE || piece == BLUE_PIECE) {
            for (int[] d : dirs) {
                int midR = row + d[0];
                int midC = col + d[1];
                int endR = row + 2 * d[0];
                int endC = col + 2 * d[1];
                if (isValidCoord(endR, endC)) {
                    int midPiece = board[midR][midC];
                    if (midPiece != EMPTY && !isPlayerPiece(midPiece, currentPlayer) && board[endR][endC] == EMPTY) {
                        return true;
                    }
                }
            }
        } else if (piece == RED_DAMA || piece == BLUE_DAMA) {
             for (int[] d : dirs) {
                 for (int dist = 1; dist < boardSize - 1; dist++) {
                     int midR = row + dist * d[0];
                     int midC = col + dist * d[1];
                     int endR = row + (dist + 1) * d[0];
                     int endC = col + (dist + 1) * d[1];
                     
                     if (!isValidCoord(endR, endC)) break;
                     
                     if (board[midR][midC] != EMPTY) {
                         if (!isPlayerPiece(board[midR][midC], currentPlayer) && board[endR][endC] == EMPTY) {
                             return true;
                         }
                         break; // Blocked by own piece or already found one enemy
                     }
                 }
             }
        }
        return false;
    }

    private boolean isValidCoord(int r, int c) {
        return r >= 0 && r < boardSize && c >= 0 && c < boardSize;
    }

    public boolean isMustCapture() {
        return mustCapture;
    }

    public int getCurrentPlayer() {
        return currentPlayer;
    }

    public boolean canPieceCapture(int row, int col) {
        if (!isPlayerPiece(board[row][col], currentPlayer)) return false;
        if (forcedPieceRow != -1) return row == forcedPieceRow && col == forcedPieceCol;
        return canCaptureMore(row, col);
    }
}
