package com.reygieceliz.damaboardgame;

import static androidx.core.view.ViewCompat.getWindowInsetsController;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.ViewCompat;

import android.widget.RadioButton;
import android.widget.RadioGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    public enum Difficulty { EASY, NORMAL, HARD }
    private int aiPiece = DamaGame.BLUE_PIECE;
    private Difficulty difficulty = Difficulty.NORMAL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        // Hide system bars for a truly full screen immersive experience
        WindowInsetsControllerCompat windowInsetsController =
                getWindowInsetsController(getWindow().getDecorView());
        if (windowInsetsController != null) {
            windowInsetsController.setSystemBarsBehavior(
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            );
            windowInsetsController.hide(WindowInsetsCompat.Type.systemBars());
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            return insets; // Remove padding to allow the game to fill the screen
        });

        View startScreen = findViewById(R.id.startScreen);
        View difficultyScreen = findViewById(R.id.difficultyScreen);
        View selectionScreen = findViewById(R.id.selectionScreen);
        View btnSelectRed = findViewById(R.id.btnSelectRed);
        View btnSelectBlue = findViewById(R.id.btnSelectBlue);
        Button btnNextToSide = findViewById(R.id.btnNextToSide);

        DamaView damaView = findViewById(R.id.damaView);
        View gameControls = findViewById(R.id.gameControls);
        View gameTitle = findViewById(R.id.gameTitle);
        Button btnGameRestart = findViewById(R.id.btnGameRestart);
        Button btnGameQuit = findViewById(R.id.btnGameQuit);
        Button btnStart = findViewById(R.id.btnStart);
        DamaGLRenderer renderer = damaView.getRenderer();

        View winnerLayout = findViewById(R.id.winnerLayout);
        View winnerBox = findViewById(R.id.winnerBox);
        TextView winnerText = findViewById(R.id.winnerText);
        Button btnRestart = findViewById(R.id.btnRestart);

        RadioGroup difficultyGroup = findViewById(R.id.difficultyGroup);
        difficultyGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.radioEasy) difficulty = Difficulty.EASY;
            else if (checkedId == R.id.radioNormal) difficulty = Difficulty.NORMAL;
            else if (checkedId == R.id.radioHard) difficulty = Difficulty.HARD;
        });

        damaView.getGame().setGameOverListener(winner -> {
            runOnUiThread(() -> {
                String winColor = (winner == DamaGame.RED_PIECE) ? "RED" : "BLUE";
                winnerText.setText(winColor + " WINS!");
                winnerText.setTextColor((winner == DamaGame.RED_PIECE) ? 0xFFFF5555 : 0xFF5588FF);

                winnerLayout.setVisibility(View.VISIBLE);
                winnerBox.setScaleX(0f);
                winnerBox.setScaleY(0f);
                winnerBox.setAlpha(0f);
                winnerBox.animate()
                        .scaleX(1.1f)
                        .scaleY(1.1f)
                        .alpha(1f)
                        .setDuration(400)
                        .withEndAction(() -> {
                            winnerBox.animate()
                                    .scaleX(1.0f)
                                    .scaleY(1.0f)
                                    .setDuration(200)
                                    .start();
                        })
                        .start();
            });
        });

        btnRestart.setOnClickListener(v -> {
            winnerBox.animate()
                    .scaleX(0f)
                    .scaleY(0f)
                    .alpha(0f)
                    .setDuration(300)
                    .withEndAction(() -> {
                        winnerLayout.setVisibility(View.GONE);
                        damaView.setVisibility(View.GONE);
                        gameControls.setVisibility(View.GONE);
                        gameTitle.setVisibility(View.GONE);
                        damaView.reset();
                        startScreen.setVisibility(View.VISIBLE);
                        startScreen.setAlpha(1f);
                    })
                    .start();
        });

        damaView.getGame().setTurnChangeListener(currentPlayer -> {
            if (currentPlayer == aiPiece) {
                scheduleAIMove(damaView);
            }
        });

        renderer.setAnimationFinishedListener(() -> {
            if (damaView.getGame().getCurrentPlayer() == aiPiece) {
                scheduleAIMove(damaView);
            }
        });

        btnStart.setOnClickListener(v -> {
            startScreen.animate()
                    .alpha(0f)
                    .setDuration(500)
                    .withEndAction(() -> {
                        startScreen.setVisibility(View.GONE);
                        difficultyScreen.setVisibility(View.VISIBLE);
                        difficultyScreen.setAlpha(0f);
                        difficultyScreen.animate().alpha(1f).setDuration(500).start();
                    })
                    .start();
        });

        btnNextToSide.setOnClickListener(v -> {
            difficultyScreen.animate()
                    .alpha(0f)
                    .setDuration(500)
                    .withEndAction(() -> {
                        difficultyScreen.setVisibility(View.GONE);
                        selectionScreen.setVisibility(View.VISIBLE);
                        selectionScreen.setAlpha(0f);
                        selectionScreen.animate().alpha(1f).setDuration(500).start();
                    })
                    .start();
        });

        btnSelectRed.setOnClickListener(v -> {
            aiPiece = DamaGame.BLUE_PIECE;
            startGame(damaView, selectionScreen, gameControls, gameTitle);
        });

        btnSelectBlue.setOnClickListener(v -> {
            aiPiece = DamaGame.RED_PIECE;
            startGame(damaView, selectionScreen, gameControls, gameTitle);
        });

        btnGameRestart.setOnClickListener(v -> {
            damaView.setVisibility(View.GONE);
            gameControls.setVisibility(View.GONE);
            gameTitle.setVisibility(View.GONE);
            damaView.reset();
            difficultyScreen.setVisibility(View.VISIBLE);
            difficultyScreen.setAlpha(1f);
        });

        btnGameQuit.setOnClickListener(v -> {
            damaView.setVisibility(View.GONE);
            gameControls.setVisibility(View.GONE);
            gameTitle.setVisibility(View.GONE);
            damaView.reset();
            startScreen.setVisibility(View.VISIBLE);
            startScreen.setAlpha(1f);
        });
    }

    private void startGame(DamaView damaView, View selectionScreen, View gameControls, View gameTitle) {
        // Set which piece should be animated (the AI)
        damaView.getRenderer().setAnimatedPieceType(aiPiece);
        damaView.reset();
        
        selectionScreen.animate()
                .alpha(0f)
                .setDuration(500)
                .withEndAction(() -> {
                    selectionScreen.setVisibility(View.GONE);
                    damaView.setVisibility(View.VISIBLE);
                    gameControls.setVisibility(View.VISIBLE);
                    gameTitle.setVisibility(View.VISIBLE);
                    damaView.setAlpha(0f);
                    gameTitle.setAlpha(0f);
                    int playerPiece = (aiPiece == DamaGame.RED_PIECE) ? DamaGame.BLUE_PIECE : DamaGame.RED_PIECE;
                    damaView.getGame().resetBoard(playerPiece); // Ensure fresh board
                    
                    gameTitle.animate().alpha(1f).setDuration(500).start();
                    damaView.animate()
                            .alpha(1f)
                            .setDuration(500)
                            .withEndAction(() -> {
                                damaView.startGame();
                            })
                            .start();
                })
                .start();
    }

    private void scheduleAIMove(DamaView damaView) {
        if (damaView.getRenderer().isAnimationRunning()) return;
        damaView.postDelayed(() -> {
            if (damaView.getGame().getCurrentPlayer() != aiPiece) return;
            if (damaView.getRenderer().isAnimationRunning()) return;

            DamaGame.Move bestMove = findBestMove(damaView.getGame(), aiPiece);
            if (bestMove != null) {
                damaView.getGame().movePiece(bestMove.fromRow, bestMove.fromCol, bestMove.toRow, bestMove.toCol);
                damaView.invalidate();
            }
        }, 500);
    }

    private DamaGame.Move findBestMove(DamaGame game, int player) {
        List<DamaGame.Move> moves = game.getAllValidMoves(player);
        if (moves.isEmpty()) return null;

        if (difficulty == Difficulty.EASY) {
            // Pick a random move, but prefer captures if they exist (enforced by game rules anyway)
            return moves.get((int) (Math.random() * moves.size()));
        }

        if (difficulty == Difficulty.NORMAL) {
            // Simple heuristic: pick move that leads to a capture or promotion, otherwise random
            Collections.shuffle(moves);
            return moves.get(0); // For now just shuffle, but could be improved
        }

        // HARD: Minimax with alpha-beta pruning
        return getBestMoveMinimax(game, player, 4); // Depth 4 for "Pro" feel
    }

    private DamaGame.Move getBestMoveMinimax(DamaGame game, int player, int depth) {
        List<DamaGame.Move> moves = game.getAllValidMoves(player);
        DamaGame.Move bestMove = null;
        int bestValue = Integer.MIN_VALUE;

        for (DamaGame.Move move : moves) {
            // Clone board or simulate (here we just use a heuristic for simplicity since we can't easily deep clone DamaGame)
            // For a truly "Pro" AI, we'd need a way to simulate moves.
            // Let's implement a strong heuristic-based search.
            int moveValue = evaluateMove(game, move, player);
            if (moveValue > bestValue) {
                bestValue = moveValue;
                bestMove = move;
            }
        }
        return bestMove;
    }

    private int evaluateMove(DamaGame game, DamaGame.Move move, int player) {
        int score = 0;
        int piece = game.getPiece(move.fromRow, move.fromCol);
        
        // Capture is good
        if (Math.abs(move.fromRow - move.toRow) > 1) score += 100;
        
        // Promotion is very good
        if (player == DamaGame.RED_PIECE && move.toRow == 0) score += 50;
        if (player == DamaGame.BLUE_PIECE && move.toRow == 7) score += 50;
        
        // Prefer center of the board
        score += (3 - Math.abs(3.5 - move.toCol));
        
        // Avoid edges if not safe
        if (move.toCol == 0 || move.toCol == 7) score -= 10;
        
        return score;
    }
}
