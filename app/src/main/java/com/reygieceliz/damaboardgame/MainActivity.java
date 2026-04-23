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

import android.media.SoundPool;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    public enum Difficulty { EASY, NORMAL, HARD }
    private int aiPiece = DamaGame.BLUE_PIECE;
    private Difficulty difficulty = Difficulty.NORMAL;
    private MediaPlayer mediaPlayer;
    private MediaPlayer nextMediaPlayer;
    private int musicResId;
    private SoundPool soundPool;
    private int moveSoundId;
    private int captureSoundId;
    private int winSoundId;
    private int lostSoundId;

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

        damaView.getGame().addGameOverListener(winner -> {
            runOnUiThread(() -> {
                if (winner == aiPiece) {
                    playSound(lostSoundId);
                    winnerText.setText("YOU LOST");
                } else {
                    playSound(winSoundId);
                    winnerText.setText("YOU WIN");
                }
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
                        // Resume music
                        resumeMusic();
                    })
                    .start();
        });

        damaView.getGame().addTurnChangeListener(currentPlayer -> {
            if (currentPlayer == aiPiece) {
                scheduleAIMove(damaView);
            }
        });

        damaView.getGame().addMoveListener((fromRow, fromCol, toRow, toCol, piece) -> {
            playSound(moveSoundId);
        });

        damaView.getGame().addCapturedPieceListener((row, col, piece) -> {
            playSound(captureSoundId);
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
            // Resume music
            resumeMusic();
        });

        btnGameQuit.setOnClickListener(v -> {
            damaView.setVisibility(View.GONE);
            gameControls.setVisibility(View.GONE);
            gameTitle.setVisibility(View.GONE);
            damaView.reset();
            startScreen.setVisibility(View.VISIBLE);
            startScreen.setAlpha(1f);
            // Resume music
            resumeMusic();
        });

        // Initialize Background Music
        initBackgroundMusic();
        initSoundPool();
    }

    private void initSoundPool() {
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(5)
                .setAudioAttributes(audioAttributes)
                .build();
        
        moveSoundId = soundPool.load(this, R.raw.move, 1);
        captureSoundId = soundPool.load(this, R.raw.capture, 1);
        winSoundId = soundPool.load(this, R.raw.win, 1);
        lostSoundId = soundPool.load(this, R.raw.lost, 1);
    }

    private void playSound(int soundId) {
        if (soundId != 0) {
            soundPool.play(soundId, 1f, 1f, 0, 0, 1f);
        }
    }

    private void initBackgroundMusic() {
        try {
            musicResId = getResources().getIdentifier("bg_music", "raw", getPackageName());
            if (musicResId != 0) {
                mediaPlayer = MediaPlayer.create(this, musicResId);
                mediaPlayer.setVolume(0.5f, 0.5f);
                mediaPlayer.start();
                setupNextPlayer();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void setupNextPlayer() {
        if (musicResId == 0) return;
        nextMediaPlayer = MediaPlayer.create(this, musicResId);
        nextMediaPlayer.setVolume(0.5f, 0.5f);
        mediaPlayer.setNextMediaPlayer(nextMediaPlayer);
        mediaPlayer.setOnCompletionListener(mp -> {
            mp.release();
            mediaPlayer = nextMediaPlayer;
            setupNextPlayer();
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mediaPlayer != null) {
            mediaPlayer.start();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        if (nextMediaPlayer != null) {
            nextMediaPlayer.release();
            nextMediaPlayer = null;
        }
        if (soundPool != null) {
            soundPool.release();
            soundPool = null;
        }
    }

    private void startGame(DamaView damaView, View selectionScreen, View gameControls, View gameTitle) {
        // Fade out music when game starts
        fadeOutMusic();
        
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
            return moves.get((int) (Math.random() * moves.size()));
        }

        if (difficulty == Difficulty.NORMAL) {
            // NORMAL: Greedy - pick the best immediate move
            DamaGame.Move bestMove = null;
            int bestValue = Integer.MIN_VALUE;
            Collections.shuffle(moves); // Add variety to greedy choices
            for (DamaGame.Move move : moves) {
                int val = evaluateMoveHeuristic(game, move, player);
                if (val > bestValue) {
                    bestValue = val;
                    bestMove = move;
                }
            }
            return bestMove;
        }

        // HARD: Minimax with depth 8
        return getBestMoveMinimax(game, player, 8);
    }

    private DamaGame.Move getBestMoveMinimax(DamaGame game, int player, int depth) {
        List<DamaGame.Move> moves = game.getAllValidMoves(player);
        if (moves.isEmpty()) return null;

        DamaGame.Move bestMove = null;
        int bestValue = Integer.MIN_VALUE;
        int alpha = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;

        Collections.shuffle(moves); // Randomize equal value moves

        for (DamaGame.Move move : moves) {
            DamaGame simGame = game.copy();
            simGame.movePiece(move.fromRow, move.fromCol, move.toRow, move.toCol);
            
            // If the turn didn't change, the same player moves again (multi-capture)
            int nextPlayer = simGame.getCurrentPlayer();
            int value;
            if (nextPlayer == player) {
                value = minimax(simGame, depth, alpha, beta, true, player);
            } else {
                value = minimax(simGame, depth - 1, alpha, beta, false, player);
            }

            if (value > bestValue) {
                bestValue = value;
                bestMove = move;
            }
            alpha = Math.max(alpha, bestValue);
        }
        return bestMove;
    }

    private int minimax(DamaGame game, int depth, int alpha, int beta, boolean isMaximizing, int aiColor) {
        if (depth == 0) {
            return evaluateBoard(game, aiColor);
        }

        int currentPlayer = game.getCurrentPlayer();
        List<DamaGame.Move> moves = game.getAllValidMoves(currentPlayer);

        if (moves.isEmpty()) {
            // Game over state in simulation
            return (currentPlayer == aiColor) ? -10000 : 10000;
        }

        if (isMaximizing) {
            int maxEval = Integer.MIN_VALUE;
            for (DamaGame.Move move : moves) {
                DamaGame simGame = game.copy();
                simGame.movePiece(move.fromRow, move.fromCol, move.toRow, move.toCol);
                
                int eval;
                if (simGame.getCurrentPlayer() == currentPlayer) {
                    eval = minimax(simGame, depth, alpha, beta, true, aiColor);
                } else {
                    eval = minimax(simGame, depth - 1, alpha, beta, false, aiColor);
                }
                maxEval = Math.max(maxEval, eval);
                alpha = Math.max(alpha, eval);
                if (beta <= alpha) break;
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            for (DamaGame.Move move : moves) {
                DamaGame simGame = game.copy();
                simGame.movePiece(move.fromRow, move.fromCol, move.toRow, move.toCol);

                int eval;
                if (simGame.getCurrentPlayer() == currentPlayer) {
                    eval = minimax(simGame, depth, alpha, beta, false, aiColor);
                } else {
                    eval = minimax(simGame, depth - 1, alpha, beta, true, aiColor);
                }
                minEval = Math.min(minEval, eval);
                beta = Math.min(beta, eval);
                if (beta <= alpha) break;
            }
            return minEval;
        }
    }

    private int evaluateMoveHeuristic(DamaGame game, DamaGame.Move move, int player) {
        DamaGame simGame = game.copy();
        simGame.movePiece(move.fromRow, move.fromCol, move.toRow, move.toCol);
        return evaluateBoard(simGame, player);
    }

    private int evaluateBoard(DamaGame game, int aiColor) {
        int score = 0;
        int aiPiecesCount = 0;
        int enemyPiecesCount = 0;

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                int piece = game.getPiece(r, c);
                if (piece == DamaGame.EMPTY) continue;

                boolean isAI = (aiColor == DamaGame.RED_PIECE) ? 
                    (piece == DamaGame.RED_PIECE || piece == DamaGame.RED_DAMA) :
                    (piece == DamaGame.BLUE_PIECE || piece == DamaGame.BLUE_DAMA);
                
                boolean isDama = (piece == DamaGame.RED_DAMA || piece == DamaGame.BLUE_DAMA);

                int val = isDama ? 100 : 20; 
                
                if (!isDama) {
                    // Reward advancement
                    int rowProgress = (aiColor == DamaGame.RED_PIECE) ? (7 - r) : r;
                    val += rowProgress;
                    
                    // Reward keeping pieces in back row (defensive)
                    if (aiColor == DamaGame.RED_PIECE && r == 7) val += 5;
                    if (aiColor == DamaGame.BLUE_PIECE && r == 0) val += 5;
                }
                
                // Reward center control
                if (c >= 2 && c <= 5 && r >= 2 && r <= 5) {
                    val += 3;
                }

                if (isAI) {
                    score += val;
                    aiPiecesCount++;
                } else {
                    score -= val;
                    enemyPiecesCount++;
                }
            }
        }
        
        // Bonus for material advantage
        score += (aiPiecesCount - enemyPiecesCount) * 15;

        return score;
    }

    private void fadeOutMusic() {
        if (mediaPlayer == null || !mediaPlayer.isPlaying()) return;
        final float fadeDuration = 1000f; // 1 second fade
        final float fadeInterval = 50f;
        final float currentVol = 0.5f; // Assuming 0.5f is the normal volume
        final float volumeStep = currentVol / (fadeDuration / fadeInterval);

        final android.os.Handler handler = new android.os.Handler();
        handler.post(new Runnable() {
            float currentVolume = currentVol;
            @Override
            public void run() {
                currentVolume -= volumeStep;
                if (currentVolume <= 0) {
                    if (mediaPlayer != null) {
                        mediaPlayer.pause();
                        mediaPlayer.setVolume(0f, 0f);
                    }
                } else {
                    if (mediaPlayer != null) {
                        mediaPlayer.setVolume(currentVolume, currentVolume);
                        handler.postDelayed(this, (long) fadeInterval);
                    }
                }
            }
        });
    }

    private void resumeMusic() {
        if (mediaPlayer == null) return;
        
        final float fadeDuration = 1000f; // 1 second fade
        final float fadeInterval = 50f;
        final float volumeStep = 0.5f / (fadeDuration / fadeInterval);

        if (!mediaPlayer.isPlaying()) {
            mediaPlayer.setVolume(0f, 0f);
            mediaPlayer.start();
        }

        final android.os.Handler handler = new android.os.Handler();
        handler.post(new Runnable() {
            float currentVolume = 0f;
            @Override
            public void run() {
                currentVolume += volumeStep;
                if (currentVolume >= 0.5f) {
                    if (mediaPlayer != null) {
                        mediaPlayer.setVolume(0.5f, 0.5f);
                    }
                } else {
                    if (mediaPlayer != null) {
                        mediaPlayer.setVolume(currentVolume, currentVolume);
                        handler.postDelayed(this, (long) fadeInterval);
                    }
                }
            }
        });
    }
}
