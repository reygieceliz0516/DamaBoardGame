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
        DamaView damaView = findViewById(R.id.damaView);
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
                        damaView.restartGame();
                    })
                    .start();
        });

        damaView.getGame().setTurnChangeListener(currentPlayer -> {
            if (currentPlayer == DamaGame.BLUE_PIECE) {
                scheduleAIMove(damaView);
            }
        });

        renderer.setAnimationFinishedListener(() -> {
            if (damaView.getGame().getCurrentPlayer() == DamaGame.BLUE_PIECE) {
                scheduleAIMove(damaView);
            }
        });

        btnStart.setOnClickListener(v -> {
            startScreen.animate()
                    .alpha(0f)
                    .setDuration(500)
                    .withEndAction(() -> {
                        startScreen.setVisibility(View.GONE);
                        damaView.setVisibility(View.VISIBLE);
                        damaView.setAlpha(0f);
                        damaView.animate()
                                .alpha(1f)
                                .setDuration(500)
                                .withEndAction(() -> {
                                    damaView.startGame();
                                })
                                .start();
                    })
                    .start();
        });
    }

    private void scheduleAIMove(DamaView damaView) {
        if (damaView.getRenderer().isAnimationRunning()) return;
        damaView.postDelayed(() -> {
            if (damaView.getGame().getCurrentPlayer() != DamaGame.BLUE_PIECE) return;
            if (damaView.getRenderer().isAnimationRunning()) return;

            java.util.List<DamaGame.Move> moves = damaView.getGame().getAllValidMoves(DamaGame.BLUE_PIECE);
            if (!moves.isEmpty()) {
                DamaGame.Move move = moves.get((int) (Math.random() * moves.size()));
                damaView.getGame().movePiece(move.fromRow, move.fromCol, move.toRow, move.toCol);
                damaView.invalidate();
            }
        }, 300);
    }
}
