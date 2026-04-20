package com.reygieceliz.damaboardgame;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.ViewCompat;

public class MainActivity extends AppCompatActivity {

    private int aiPiece = DamaGame.BLUE_PIECE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        
        // Hide system bars for a truly full screen immersive experience
        WindowInsetsControllerCompat windowInsetsController =
                ViewCompat.getWindowInsetsController(getWindow().getDecorView());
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
        View selectionScreen = findViewById(R.id.selectionScreen);
        View btnSelectRed = findViewById(R.id.btnSelectRed);
        View btnSelectBlue = findViewById(R.id.btnSelectBlue);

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
            selectionScreen.setVisibility(View.VISIBLE);
            selectionScreen.setAlpha(1f);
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

            java.util.List<DamaGame.Move> moves = damaView.getGame().getAllValidMoves(aiPiece);
            if (!moves.isEmpty()) {
                DamaGame.Move move = moves.get((int) (Math.random() * moves.size()));
                damaView.getGame().movePiece(move.fromRow, move.fromCol, move.toRow, move.toCol);
                damaView.invalidate();
            }
        }, 300);
    }
}
