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

    private int bottomPiece = RED_PIECE;

    public DamaGame() {
        board = new int[boardSize][boardSize];
        resetBoard(RED_PIECE);
    }

    private final List<CapturedPieceListener> capturedPieceListeners = new ArrayList<>();
    private final List<GameOverListener> gameOverListeners = new ArrayList<>();

    public interface CapturedPieceListener {
        void onPieceCaptured(int row, int col, int piece);
    }

    public interface GameOverListener {
        void onGameOver(int winner);
    }

    public void addCapturedPieceListener(CapturedPieceListener listener) {
        this.capturedPieceListeners.add(listener);
    }

    public void setCapturedPieceListener(CapturedPieceListener listener) {
        this.capturedPieceListeners.clear();
        this.capturedPieceListeners.add(listener);
    }

    public void addGameOverListener(GameOverListener listener) {
        this.gameOverListeners.add(listener);
    }

    public void setGameOverListener(GameOverListener listener) {
        this.gameOverListeners.clear();
        this.gameOverListeners.add(listener);
    }

    public void resetBoard() {
        resetBoard(bottomPiece);
    }

    public void resetBoard(int playerPiece) {
        this.bottomPiece = playerPiece;
        int topPiece = (bottomPiece == RED_PIECE) ? BLUE_PIECE : RED_PIECE;
        
        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                board[r][c] = EMPTY;
                if ((r + c) % 2 != 0) {
                    if (r < 3) board[r][c] = topPiece;
                    else if (r > 4) board[r][c] = bottomPiece;
                }
            }
        }
        currentPlayer = RED_PIECE; // Red always starts in Dama
        forcedPieceRow = -1;
        forcedPieceCol = -1;
        checkIfMustCapture();
    }

    /**
     * Creates a deep copy of the current game state for AI simulation.
     */
    public DamaGame copy() {
        DamaGame newGame = new DamaGame();
        newGame.boardSize = this.boardSize;
        newGame.currentPlayer = this.currentPlayer;
        newGame.mustCapture = this.mustCapture;
        newGame.forcedPieceRow = this.forcedPieceRow;
        newGame.forcedPieceCol = this.forcedPieceCol;
        newGame.bottomPiece = this.bottomPiece;
        for (int r = 0; r < boardSize; r++) {
            System.arraycopy(this.board[r], 0, newGame.board[r], 0, boardSize);
        }
        return newGame;
    }

    private boolean isBottomPiece(int piece) {
        return isPlayerPiece(piece, bottomPiece);
    }

    private boolean isTopPiece(int piece) {
        int topPiece = (bottomPiece == RED_PIECE) ? BLUE_PIECE : RED_PIECE;
        return isPlayerPiece(piece, topPiece);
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
                if (isBottomPiece(piece) && rowDiff > 0) return false; // Bottom moves up (negative rowDiff)
                if (isTopPiece(piece) && rowDiff < 0) return false;    // Top moves down (positive rowDiff)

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
        int piece = board[fromRow][fromCol];
        for (MoveListener listener : moveListeners) {
            listener.onMove(fromRow, fromCol, toRow, toCol, piece);
        }
        board[toRow][toCol] = piece;
        board[fromRow][fromCol] = EMPTY;
        promoteIfNecessary(toRow, toCol);
        forcedPieceRow = -1;
        forcedPieceCol = -1;
        switchTurn();
    }

    private void executeCapture(int fromRow, int fromCol, int toRow, int toCol, int capRow, int capCol) {
        int piece = board[fromRow][fromCol];
        for (MoveListener listener : moveListeners) {
            listener.onMove(fromRow, fromCol, toRow, toCol, piece);
        }
        int capturedPiece = board[capRow][capCol];
        board[toRow][toCol] = piece;
        board[fromRow][fromCol] = EMPTY;
        board[capRow][capCol] = EMPTY;
        
        for (CapturedPieceListener listener : capturedPieceListeners) {
            listener.onPieceCaptured(capRow, capCol, capturedPiece);
        }

        boolean promoted = promoteIfNecessary(toRow, toCol);

        // Check for multi-capture
        if (!promoted && canCaptureMore(toRow, toCol)) {
            mustCapture = true;
            forcedPieceRow = toRow;
            forcedPieceCol = toCol;
            // Notify that it's still the same player's turn but a move happened
            for (TurnChangeListener listener : turnChangeListeners) {
                listener.onTurnChanged(currentPlayer);
            }
        } else {
            forcedPieceRow = -1;
            forcedPieceCol = -1;
            switchTurn();
        }
    }

    private boolean promoteIfNecessary(int row, int col) {
        int piece = board[row][col];
        if (isBottomPiece(piece) && row == 0) {
            board[row][col] = (bottomPiece == RED_PIECE) ? RED_DAMA : BLUE_DAMA;
            return true;
        }
        if (isTopPiece(piece) && row == boardSize - 1) {
            int topPiece = (bottomPiece == RED_PIECE) ? BLUE_PIECE : RED_PIECE;
            board[row][col] = (topPiece == RED_PIECE) ? RED_DAMA : BLUE_DAMA;
            return true;
        }
        return false;
    }

    public interface TurnChangeListener {
        void onTurnChanged(int currentPlayer);
    }

    public interface MoveListener {
        void onMove(int fromRow, int fromCol, int toRow, int toCol, int piece);
    }

    private final List<TurnChangeListener> turnChangeListeners = new ArrayList<>();
    private final List<MoveListener> moveListeners = new ArrayList<>();

    public void addTurnChangeListener(TurnChangeListener listener) {
        this.turnChangeListeners.add(listener);
    }

    public void setTurnChangeListener(TurnChangeListener listener) {
        this.turnChangeListeners.clear();
        this.turnChangeListeners.add(listener);
    }

    public void addMoveListener(MoveListener listener) {
        this.moveListeners.add(listener);
    }

    public void setMoveListener(MoveListener listener) {
        this.moveListeners.clear();
        this.moveListeners.add(listener);
    }

    private void switchTurn() {
        currentPlayer = (currentPlayer == RED_PIECE) ? BLUE_PIECE : RED_PIECE;
        checkIfMustCapture();
        checkGameOver();
        for (TurnChangeListener listener : turnChangeListeners) {
            listener.onTurnChanged(currentPlayer);
        }
    }

    public List<Move> getAllValidMoves(int player) {
        List<Move> moves = new ArrayList<>();

        // If a specific piece is forced to move (multi-capture)
        if (forcedPieceRow != -1 && forcedPieceCol != -1) {
            if (isPlayerPiece(board[forcedPieceRow][forcedPieceCol], player)) {
                moves.addAll(getCapturesForPiece(forcedPieceRow, forcedPieceCol));
            }
            return moves;
        }

        boolean playerMustCapture = false;

        // First check if any piece MUST capture
        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                if (isPlayerPiece(board[r][c], player) && canCaptureMore(r, c)) {
                    playerMustCapture = true;
                    break;
                }
            }
            if (playerMustCapture) break;
        }

        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                if (isPlayerPiece(board[r][c], player)) {
                    if (playerMustCapture) {
                        moves.addAll(getCapturesForPiece(r, c));
                    } else {
                        moves.addAll(getNormalMovesForPiece(r, c));
                    }
                }
            }
        }
        return moves;
    }

    private List<Move> getNormalMovesForPiece(int r, int c) {
        List<Move> moves = new ArrayList<>();
        int piece = board[r][c];
        int[][] dirs;
        if (isBottomPiece(piece) && piece != RED_DAMA && piece != BLUE_DAMA) dirs = new int[][]{{-1, -1}, {-1, 1}};
        else if (isTopPiece(piece) && piece != RED_DAMA && piece != BLUE_DAMA) dirs = new int[][]{{1, -1}, {1, 1}};
        else dirs = new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

        for (int[] d : dirs) {
            if (piece == RED_DAMA || piece == BLUE_DAMA) {
                for (int i = 1; i < boardSize; i++) {
                    int nr = r + d[0] * i;
                    int nc = c + d[1] * i;
                    if (isValidCoord(nr, nc) && board[nr][nc] == EMPTY) {
                        moves.add(new Move(r, c, nr, nc));
                    } else {
                        break;
                    }
                }
            } else {
                int nr = r + d[0];
                int nc = c + d[1];
                if (isValidCoord(nr, nc) && board[nr][nc] == EMPTY) {
                    moves.add(new Move(r, c, nr, nc));
                }
            }
        }
        return moves;
    }

    private List<Move> getCapturesForPiece(int r, int c) {
        List<Move> moves = new ArrayList<>();
        int piece = board[r][c];
        int[][] dirs = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

        for (int[] d : dirs) {
            if (piece == RED_DAMA || piece == BLUE_DAMA) {
                for (int dist = 1; dist < boardSize - 1; dist++) {
                    int midR = r + dist * d[0];
                    int midC = c + dist * d[1];
                    if (!isValidCoord(midR, midC)) break;

                    if (board[midR][midC] != EMPTY) {
                        if (!isPlayerPiece(board[midR][midC], currentPlayer)) {
                            // Found an enemy piece, check all subsequent empty squares
                            for (int nextDist = dist + 1; nextDist < boardSize; nextDist++) {
                                int endR = r + nextDist * d[0];
                                int endC = c + nextDist * d[1];
                                if (isValidCoord(endR, endC) && board[endR][endC] == EMPTY) {
                                    moves.add(new Move(r, c, endR, endC));
                                } else {
                                    break;
                                }
                            }
                        }
                        break; // Blocked by own piece or end of capture search on this diagonal
                    }
                }
            } else {
                int midR = r + d[0];
                int midC = c + d[1];
                int endR = r + 2 * d[0];
                int endC = c + 2 * d[1];
                if (isValidCoord(endR, endC)) {
                    int midPiece = board[midR][midC];
                    if (midPiece != EMPTY && !isPlayerPiece(midPiece, currentPlayer) && board[endR][endC] == EMPTY) {
                        moves.add(new Move(r, c, endR, endC));
                    }
                }
            }
        }
        return moves;
    }

    public static class Move {
        public int fromRow, fromCol, toRow, toCol;
        public Move(int fr, int fc, int tr, int tc) {
            fromRow = fr; fromCol = fc; toRow = tr; toCol = tc;
        }
    }

    private void checkGameOver() {
        boolean canMove = false;
        for (int r = 0; r < boardSize; r++) {
            for (int c = 0; c < boardSize; c++) {
                if (isPlayerPiece(board[r][c], currentPlayer)) {
                    if (canPieceMoveOrCapture(r, c)) {
                        canMove = true;
                        break;
                    }
                }
            }
            if (canMove) break;
        }

        if (!canMove) {
            int winner = (currentPlayer == RED_PIECE) ? BLUE_PIECE : RED_PIECE;
            for (GameOverListener listener : gameOverListeners) {
                listener.onGameOver(winner);
            }
        }
    }

    private boolean canPieceMoveOrCapture(int r, int c) {
        if (canCaptureMore(r, c)) return true;
        
        int piece = board[r][c];
        int[][] dirs;
        if (isBottomPiece(piece) && piece != RED_DAMA && piece != BLUE_DAMA) dirs = new int[][]{{-1, -1}, {-1, 1}};
        else if (isTopPiece(piece) && piece != RED_DAMA && piece != BLUE_DAMA) dirs = new int[][]{{1, -1}, {1, 1}};
        else dirs = new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

        for (int[] d : dirs) {
            int nr = r + d[0];
            int nc = c + d[1];
            if (isValidCoord(nr, nc) && board[nr][nc] == EMPTY) return true;
        }
        return false;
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
                     
                     if (!isValidCoord(midR, midC)) break;
                     
                     if (board[midR][midC] != EMPTY) {
                         if (!isPlayerPiece(board[midR][midC], currentPlayer)) {
                             int endR = row + (dist + 1) * d[0];
                             int endC = col + (dist + 1) * d[1];
                             if (isValidCoord(endR, endC) && board[endR][endC] == EMPTY) {
                                 return true;
                             }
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
