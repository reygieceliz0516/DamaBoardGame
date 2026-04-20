package com.reygieceliz.damaboardgame;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public class DamaGLRenderer implements GLSurfaceView.Renderer {

    private final float[] projectionMatrix = new float[16];
    private final float[] viewMatrix = new float[16];
    private final float[] vPMatrix = new float[16];

    private Square square;
    private Circle circle;
    private Line line;

    private final DamaGame game;
    private final int boardSize = 8;

    private int selectedRow = -1;
    private int selectedCol = -1;
    private float dragX, dragY;
    private boolean isDragging = false;

    private int viewWidth = 1;
    private int viewHeight = 1;

    private long startTime = -1;
    private float animationProgress = 0f;
    private static final long ANIMATION_DURATION = 2500; // Increased to 2.5 seconds for better timing

    private boolean isAnimating = false;

    private static class AnimatedPiece {
        float row, col;
        float fromRow, fromCol;
        int piece;
        long startTime;
        float alpha = 1.0f;
        float scale = 1.0f;
        boolean isMoving = false;
    }

    private final List<AnimatedPiece> capturedAnimations = new ArrayList<>();
    private final List<AnimatedPiece> movingAnimations = new ArrayList<>();

    public DamaGLRenderer(DamaGame game) {
        this.game = game;
        this.game.setCapturedPieceListener(new DamaGame.CapturedPieceListener() {
            @Override
            public void onPieceCaptured(int row, int col, int piece) {
                // Only animate captures performed by the Blue player (AI)
                if (game.getCurrentPlayer() != DamaGame.BLUE_PIECE) {
                    return;
                }
                AnimatedPiece anim = new AnimatedPiece();
                anim.row = row;
                anim.col = col;
                anim.piece = piece;
                anim.startTime = System.currentTimeMillis();
                synchronized (capturedAnimations) {
                    capturedAnimations.add(anim);
                }
            }
        });
    }

    public boolean isAnimationRunning() {
        if (isAnimating) return true;
        synchronized (movingAnimations) {
            if (!movingAnimations.isEmpty()) return true;
        }
        synchronized (capturedAnimations) {
            return !capturedAnimations.isEmpty();
        }
    }

    public void animateMove(int fromRow, int fromCol, int toRow, int toCol, int piece) {
        if (piece == DamaGame.RED_PIECE || piece == DamaGame.RED_DAMA) {
            return;
        }
        AnimatedPiece anim = new AnimatedPiece();
        anim.fromRow = fromRow;
        anim.fromCol = fromCol;
        anim.row = toRow;
        anim.col = toCol;
        anim.piece = piece;
        anim.startTime = System.currentTimeMillis();
        anim.isMoving = true;
        synchronized (movingAnimations) {
            movingAnimations.add(anim);
        }
    }

    public void startGameAnimation() {
        startTime = System.currentTimeMillis();
        isAnimating = true;
    }

    public void handleTouchDown(float x, float y, int width, int height) {
        if (isAnimating && animationProgress < 1.0f) return;
        if (isAnimationRunning()) return;
        int[] cell = screenToBoard(x, y, width, height);
        int row = cell[0];
        int col = cell[1];
        int piece = game.getPiece(row, col);

        if (piece != DamaGame.EMPTY && isCurrentPlayerPiece(piece)) {
            selectedRow = row;
            selectedCol = col;
            isDragging = true;
            dragX = screenToGLX(x, width, height);
            dragY = screenToGLY(y, width, height);
        }
    }

    private boolean isCurrentPlayerPiece(int piece) {
        int currentPlayer = game.getCurrentPlayer();
        if (currentPlayer == DamaGame.RED_PIECE) {
            return piece == DamaGame.RED_PIECE || piece == DamaGame.RED_DAMA;
        } else {
            return piece == DamaGame.BLUE_PIECE || piece == DamaGame.BLUE_DAMA;
        }
    }

    public void handleTouchMove(float x, float y, int width, int height) {
        if (isDragging) {
            dragX = screenToGLX(x, width, height);
            dragY = screenToGLY(y, width, height);
        }
    }

    public void handleTouchUp(float x, float y, int width, int height) {
        if (isDragging) {
            int[] cell = screenToBoard(x, y, width, height);
            int toRow = cell[0];
            int toCol = cell[1];

            if (game.movePiece(selectedRow, selectedCol, toRow, toCol)) {
                // Move successful
            }
            
            isDragging = false;
            selectedRow = -1;
            selectedCol = -1;
        }
    }

    private float screenToGLX(float x, int width, int height) {
        float ratio = (float) width / height;
        if (width > height) {
            return (x / width * 2.0f - 1.0f) * ratio;
        } else {
            return (x / width * 2.0f - 1.0f);
        }
    }

    private float screenToGLY(float y, int width, int height) {
        float ratio = (float) width / height;
        if (width > height) {
            return -(y / height * 2.0f - 1.0f);
        } else {
            return -(y / height * 2.0f - 1.0f) / ratio;
        }
    }

    private int[] screenToBoard(float x, float y, int width, int height) {
        float glX = screenToGLX(x, width, height);
        float glY = screenToGLY(y, width, height);

        int col = (int) ((glX + 1.0f) / (2.0f / boardSize));
        int row = (int) ((1.0f - glY) / (2.0f / boardSize));
        
        // Clamp values
        if (col < 0) col = 0; if (col >= boardSize) col = boardSize - 1;
        if (row < 0) row = 0; if (row >= boardSize) row = boardSize - 1;
        
        return new int[]{row, col};
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.15f, 0.15f, 0.15f, 1.0f); // Dark background
        square = new Square();
        circle = new Circle();
        line = new Line();
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        viewWidth = width;
        viewHeight = height;
        GLES20.glViewport(0, 0, width, height);

        float ratio = (float) width / height;
        if (width > height) {
            Matrix.orthoM(projectionMatrix, 0, -ratio, ratio, -1, 1, 3, 7);
        } else {
            Matrix.orthoM(projectionMatrix, 0, -1, 1, -1 / ratio, 1 / ratio, 3, 7);
        }
        Matrix.setLookAtM(viewMatrix, 0, 0, 0, 3, 0, 0, 0, 0, 1, 0);
        Matrix.multiplyMM(vPMatrix, 0, projectionMatrix, 0, viewMatrix, 0);
    }

    public interface AnimationFinishedListener {
        void onAnimationFinished();
    }

    private AnimationFinishedListener animationFinishedListener;

    public void setAnimationFinishedListener(AnimationFinishedListener listener) {
        this.animationFinishedListener = listener;
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        long currentTime = System.currentTimeMillis();
        if (isAnimating) {
            long elapsed = currentTime - startTime;
            animationProgress = Math.min(1.0f, (float) elapsed / ANIMATION_DURATION);
            if (animationProgress >= 1.0f) {
                isAnimating = false;
                if (animationFinishedListener != null) {
                    animationFinishedListener.onAnimationFinished();
                }
            }
        } else if (startTime == -1) {
            animationProgress = 0f;
        } else {
            animationProgress = 1.0f;
        }

        // Split animation into phases:
        // 0.0 - 0.5: Board Flip
        // 0.5 - 1.0: Pieces Drop
        float boardT = Math.min(1.0f, animationProgress * 2.0f);
        float piecesT = Math.max(0.0f, (animationProgress - 0.5f) * 2.0f);

        // Interpolators
        float smoothBoardT = boardT * boardT * (3 - 2 * boardT);
        // Bounce effect for pieces
        float smoothPiecesT;
        if (piecesT < 0.6f) {
            smoothPiecesT = piecesT / 0.6f;
        } else {
            // Simple bounce back
            float t2 = (piecesT - 0.6f) / 0.4f;
            smoothPiecesT = 1.0f + (float) Math.sin(t2 * Math.PI) * 0.1f * (1.0f - t2);
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);

        float cellSize = 2.0f / boardSize;
        float startX = -1.0f;
        float startY = 1.0f;

        // Draw background board with FLIP effect (Rotate along X axis)
        float[] bgMvp = new float[16];
        Matrix.setIdentityM(bgMvp, 0);
        // Full 360 flip or just 90? Let's do a dramatic 180 flip
        float rotationAngle = (1.0f - smoothBoardT) * -180f;
        Matrix.rotateM(bgMvp, 0, rotationAngle, 1.0f, 0.0f, 0.0f);
        Matrix.scaleM(bgMvp, 0, smoothBoardT, smoothBoardT, 1.0f);
        Matrix.multiplyMM(bgMvp, 0, vPMatrix, 0, bgMvp, 0);
        square.draw(bgMvp, new float[]{0.3f, 0.3f, 0.3f, boardT});

        for (int row = 0; row < boardSize; row++) {
            for (int col = 0; col < boardSize; col++) {
                float[] scratch = new float[16];
                Matrix.setIdentityM(scratch, 0);
                
                // Board rotation affects everything initially
                Matrix.rotateM(scratch, 0, rotationAngle, 1.0f, 0.0f, 0.0f);

                int piece = game.getPiece(row, col);
                float pieceAlpha = piecesT;
                float dropOffset = (isAnimating) ? (1.0f - Math.min(1.0f, piecesT * 1.2f)) * 1.5f : 0.0f;

                Matrix.translateM(scratch, 0, startX + col * cellSize + cellSize / 2, startY - row * cellSize - cellSize / 2 + dropOffset, 0);
                Matrix.scaleM(scratch, 0, cellSize / 2 * smoothBoardT, cellSize / 2 * smoothBoardT, 1);
                
                float[] mvp = new float[16];
                Matrix.multiplyMM(mvp, 0, vPMatrix, 0, scratch, 0);

                if ((row + col) % 2 != 0) {
                    // Draw diagonal lines (X) in the dark square
                    float[] lineMvp = new float[16];
                    System.arraycopy(mvp, 0, lineMvp, 0, 16);
                    line.draw(lineMvp, new float[]{0.6f, 0.6f, 0.6f, boardT});

                    System.arraycopy(mvp, 0, lineMvp, 0, 16);
                    Matrix.rotateM(lineMvp, 0, 90, 0, 0, 1);
                    line.draw(lineMvp, new float[]{0.6f, 0.6f, 0.6f, boardT});
                }

        // Draw pieces based on game state
                boolean isBeingAnimated = false;
                synchronized (movingAnimations) {
                    for (AnimatedPiece anim : movingAnimations) {
                        if ((int) anim.row == row && (int) anim.col == col) {
                            isBeingAnimated = true;
                            break;
                        }
                    }
                }

                if (piece != DamaGame.EMPTY && !(isDragging && row == selectedRow && col == selectedCol) && !isBeingAnimated) {
                    // Adjust MVP for drop animation
                    float[] pieceMvp = new float[16];
                    System.arraycopy(mvp, 0, pieceMvp, 0, 16);
                    drawGamePiece(pieceMvp, piece, pieceAlpha);
                }
            }
        }

        // Draw dragged piece
        if (isDragging) {
            float[] scratch = new float[16];
            Matrix.setIdentityM(scratch, 0);
            Matrix.translateM(scratch, 0, dragX, dragY, 0);
            Matrix.scaleM(scratch, 0, cellSize / 2, cellSize / 2, 1);
            float[] mvp = new float[16];
            Matrix.multiplyMM(mvp, 0, vPMatrix, 0, scratch, 0);
            
            int piece = game.getPiece(selectedRow, selectedCol);
            drawGamePiece(mvp, piece, 1.0f);
        }

        boolean anyAnimationFinished = false;

        // Draw moving piece animations
        synchronized (movingAnimations) {
            Iterator<AnimatedPiece> it = movingAnimations.iterator();
            while (it.hasNext()) {
                AnimatedPiece anim = it.next();
                float elapsed = (currentTime - anim.startTime) / 500.0f; // 500ms duration
                if (elapsed > 1.0f) {
                    it.remove();
                    anyAnimationFinished = true;
                    continue;
                }

                // Smooth interpolation
                float t = elapsed * elapsed * (3 - 2 * elapsed);
                float currRow = anim.fromRow + (anim.row - anim.fromRow) * t;
                float currCol = anim.fromCol + (anim.col - anim.fromCol) * t;

                float[] scratch = new float[16];
                Matrix.setIdentityM(scratch, 0);
                Matrix.translateM(scratch, 0, startX + currCol * cellSize + cellSize / 2, startY - currRow * cellSize - cellSize / 2, 0);
                Matrix.scaleM(scratch, 0, cellSize / 2, cellSize / 2, 1);
                float[] mvp = new float[16];
                Matrix.multiplyMM(mvp, 0, vPMatrix, 0, scratch, 0);
                drawGamePiece(mvp, anim.piece, 1.0f);
            }
        }

        // Draw captured piece animations
        synchronized (capturedAnimations) {
            Iterator<AnimatedPiece> it = capturedAnimations.iterator();
            while (it.hasNext()) {
                AnimatedPiece anim = it.next();
                float elapsed = (currentTime - anim.startTime) / 500.0f; // 500ms duration
                if (elapsed > 1.0f) {
                    it.remove();
                    anyAnimationFinished = true;
                    continue;
                }

                // Animation: Scale down and fade out
                float scale = 1.0f - elapsed;
                float alpha = 1.0f - elapsed;

                float[] scratch = new float[16];
                Matrix.setIdentityM(scratch, 0);
                Matrix.translateM(scratch, 0, startX + anim.col * cellSize + cellSize / 2, startY - anim.row * cellSize - cellSize / 2, 0);
                Matrix.scaleM(scratch, 0, cellSize / 2 * scale, cellSize / 2 * scale, 1);
                float[] mvp = new float[16];
                Matrix.multiplyMM(mvp, 0, vPMatrix, 0, scratch, 0);
                drawGamePiece(mvp, anim.piece, alpha);
            }
        }

        if (anyAnimationFinished && movingAnimations.isEmpty() && capturedAnimations.isEmpty() && animationFinishedListener != null) {
            animationFinishedListener.onAnimationFinished();
        }
    }

    private void drawGamePiece(float[] mvp, int piece, float alpha) {
        float[] color = getPieceColor(piece);
        float[] finalColor = new float[]{color[0], color[1], color[2], alpha};
        boolean isDama = (piece == DamaGame.RED_DAMA || piece == DamaGame.BLUE_DAMA);
        
        if (isDama) {
            // Draw a slightly larger outer circle or double circle for Dama
            drawPiece(mvp, finalColor);
            float[] innerMvp = new float[16];
            System.arraycopy(mvp, 0, innerMvp, 0, 16);
            Matrix.scaleM(innerMvp, 0, 0.7f, 0.7f, 1);
            drawPiece(innerMvp, new float[]{1.0f, 1.0f, 1.0f, 0.5f * alpha}); // Semi-transparent white ring
        } else {
            drawPiece(mvp, finalColor);
        }
    }

    private float[] getPieceColor(int piece) {
        if (piece == DamaGame.BLUE_PIECE || piece == DamaGame.BLUE_DAMA) {
            return new float[]{0.5f, 0.8f, 1.0f, 1.0f}; // Light Sky Blue
        } else if (piece == DamaGame.RED_PIECE || piece == DamaGame.RED_DAMA) {
            return new float[]{1.0f, 0.5f, 0.5f, 1.0f}; // Light Coral Red
        }
        return new float[]{0,0,0,0};
    }

    private void drawPiece(float[] mvp, float[] color) {
        float[] pieceMvp = new float[16];
        float alpha = color[3];

        // 1. Shadow: Dark and slightly larger, offset to the bottom-right
        System.arraycopy(mvp, 0, pieceMvp, 0, 16);
        Matrix.translateM(pieceMvp, 0, 0.04f, -0.04f, 0);
        Matrix.scaleM(pieceMvp, 0, 0.85f, 0.85f, 1);
        circle.draw(pieceMvp, new float[]{0.0f, 0.0f, 0.0f, 0.4f * alpha});

        // 2. Main Body: Slightly smaller to allow the shadow to show
        System.arraycopy(mvp, 0, pieceMvp, 0, 16);
        Matrix.scaleM(pieceMvp, 0, 0.8f, 0.8f, 1);
        circle.draw(pieceMvp, color);
    }

    static class Square {
        private final String vertexShaderCode =
                "uniform mat4 uMVPMatrix;" +
                "attribute vec4 vPosition;" +
                "void main() {" +
                "  gl_Position = uMVPMatrix * vPosition;" +
                "}";

        private final String fragmentShaderCode =
                "precision mediump float;" +
                "uniform vec4 vColor;" +
                "void main() {" +
                "  gl_FragColor = vColor;" +
                "}";

        private final FloatBuffer vertexBuffer;
        private final int program;

        static final float coords[] = {
                -1.0f,  1.0f, 0.0f,
                -1.0f, -1.0f, 0.0f,
                 1.0f, -1.0f, 0.0f,
                 1.0f,  1.0f, 0.0f };

        public Square() {
            ByteBuffer bb = ByteBuffer.allocateDirect(coords.length * 4);
            bb.order(ByteOrder.nativeOrder());
            vertexBuffer = bb.asFloatBuffer();
            vertexBuffer.put(coords);
            vertexBuffer.position(0);

            int vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexShaderCode);
            int fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentShaderCode);

            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, vertexShader);
            GLES20.glAttachShader(program, fragmentShader);
            GLES20.glLinkProgram(program);
        }

        public void draw(float[] mvpMatrix, float[] color) {
            GLES20.glUseProgram(program);
            int positionHandle = GLES20.glGetAttribLocation(program, "vPosition");
            GLES20.glEnableVertexAttribArray(positionHandle);
            GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 12, vertexBuffer);

            int colorHandle = GLES20.glGetUniformLocation(program, "vColor");
            GLES20.glUniform4fv(colorHandle, 1, color, 0);

            int mvpMatrixHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix");
            GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0);

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_FAN, 0, 4);
            GLES20.glDisableVertexAttribArray(positionHandle);
        }
    }

    static class Circle {
        private final FloatBuffer vertexBuffer;
        private final int program;
        private final int vertexCount = 40;

        public Circle() {
            float[] coords = new float[vertexCount * 3];
            for (int i = 0; i < vertexCount; i++) {
                double angle = 2 * Math.PI * i / (vertexCount - 1);
                coords[i * 3] = (float) Math.cos(angle);
                coords[i * 3 + 1] = (float) Math.sin(angle);
                coords[i * 3 + 2] = 0.0f;
            }

            ByteBuffer bb = ByteBuffer.allocateDirect(coords.length * 4);
            bb.order(ByteOrder.nativeOrder());
            vertexBuffer = bb.asFloatBuffer();
            vertexBuffer.put(coords);
            vertexBuffer.position(0);

            int vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, 
                "uniform mat4 uMVPMatrix; attribute vec4 vPosition; void main() { gl_Position = uMVPMatrix * vPosition; }");
            int fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, 
                "precision mediump float; uniform vec4 vColor; void main() { gl_FragColor = vColor; }");

            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, vertexShader);
            GLES20.glAttachShader(program, fragmentShader);
            GLES20.glLinkProgram(program);
        }

        public void draw(float[] mvpMatrix, float[] color) {
            GLES20.glUseProgram(program);
            int positionHandle = GLES20.glGetAttribLocation(program, "vPosition");
            GLES20.glEnableVertexAttribArray(positionHandle);
            GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 12, vertexBuffer);

            int colorHandle = GLES20.glGetUniformLocation(program, "vColor");
            GLES20.glUniform4fv(colorHandle, 1, color, 0);

            int mvpMatrixHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix");
            GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0);

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_FAN, 0, vertexCount);
            GLES20.glDisableVertexAttribArray(positionHandle);
        }
    }

    static class Line {
        private final FloatBuffer vertexBuffer;
        private final int program;

        public Line() {
            float[] coords = {
                    -1.0f, -1.0f, 0.0f,
                    1.0f,  1.0f, 0.0f
            };
            ByteBuffer bb = ByteBuffer.allocateDirect(coords.length * 4);
            bb.order(ByteOrder.nativeOrder());
            vertexBuffer = bb.asFloatBuffer();
            vertexBuffer.put(coords);
            vertexBuffer.position(0);

            int vertexShader = loadShader(GLES20.GL_VERTEX_SHADER,
                    "uniform mat4 uMVPMatrix; attribute vec4 vPosition; void main() { gl_Position = uMVPMatrix * vPosition; }");
            int fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER,
                    "precision mediump float; uniform vec4 vColor; void main() { gl_FragColor = vColor; }");

            program = GLES20.glCreateProgram();
            GLES20.glAttachShader(program, vertexShader);
            GLES20.glAttachShader(program, fragmentShader);
            GLES20.glLinkProgram(program);
        }

        public void draw(float[] mvpMatrix, float[] color) {
            GLES20.glUseProgram(program);
            int positionHandle = GLES20.glGetAttribLocation(program, "vPosition");
            GLES20.glEnableVertexAttribArray(positionHandle);
            GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 12, vertexBuffer);

            int colorHandle = GLES20.glGetUniformLocation(program, "vColor");
            GLES20.glUniform4fv(colorHandle, 1, color, 0);

            int mvpMatrixHandle = GLES20.glGetUniformLocation(program, "uMVPMatrix");
            GLES20.glUniformMatrix4fv(mvpMatrixHandle, 1, false, mvpMatrix, 0);

            GLES20.glLineWidth(3.0f);
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2);
            GLES20.glDisableVertexAttribArray(positionHandle);
        }
    }

    public static int loadShader(int type, String shaderCode) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, shaderCode);
        GLES20.glCompileShader(shader);
        return shader;
    }
}
