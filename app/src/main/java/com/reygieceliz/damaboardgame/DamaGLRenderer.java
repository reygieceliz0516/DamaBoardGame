package com.reygieceliz.damaboardgame;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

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
    private static final long ANIMATION_DURATION = 1500; // 1.5 seconds

    private boolean isAnimating = false;

    public DamaGLRenderer(DamaGame game) {
        this.game = game;
    }

    public void startGameAnimation() {
        startTime = System.currentTimeMillis();
        isAnimating = true;
    }

    public void handleTouchDown(float x, float y, int width, int height) {
        if (isAnimating && animationProgress < 1.0f) return;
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
        GLES20.glClearColor(0.1f, 0.1f, 0.1f, 1.0f);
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

    @Override
    public void onDrawFrame(GL10 gl) {
        if (isAnimating) {
            long elapsed = System.currentTimeMillis() - startTime;
            animationProgress = Math.min(1.0f, (float) elapsed / ANIMATION_DURATION);
            if (animationProgress >= 1.0f) {
                isAnimating = false;
            }
        } else if (startTime == -1) {
            animationProgress = 0f;
        } else {
            animationProgress = 1.0f;
        }

        // Smooth step for nicer feel
        float t = animationProgress;
        float smoothT = t * t * (3 - 2 * t);

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT);

        float cellSize = 2.0f / boardSize;
        float startX = -1.0f;
        float startY = 1.0f;

        // Draw background board with scaling/fade effect
        float[] bgMvp = new float[16];
        Matrix.setIdentityM(bgMvp, 0);
        Matrix.scaleM(bgMvp, 0, smoothT, smoothT, 1.0f);
        Matrix.multiplyMM(bgMvp, 0, vPMatrix, 0, bgMvp, 0);
        square.draw(bgMvp, new float[]{0.2f, 0.2f, 0.2f, smoothT});

        for (int row = 0; row < boardSize; row++) {
            for (int col = 0; col < boardSize; col++) {
                float[] scratch = new float[16];
                Matrix.setIdentityM(scratch, 0);
                
                // Animation logic: pieces fly in from edges or scale up
                float pieceScale = smoothT;
                float offsetY = (1.0f - smoothT) * (row < 4 ? 1.0f : -1.0f); // Top pieces from top, bottom from bottom

                Matrix.translateM(scratch, 0, startX + col * cellSize + cellSize / 2, startY - row * cellSize - cellSize / 2 + offsetY, 0);
                Matrix.scaleM(scratch, 0, cellSize / 2 * pieceScale, cellSize / 2 * pieceScale, 1);
                
                float[] mvp = new float[16];
                Matrix.multiplyMM(mvp, 0, vPMatrix, 0, scratch, 0);

                if ((row + col) % 2 != 0) {
                    // Draw diagonal lines (X) in the dark square
                    float[] lineMvp = new float[16];
                    System.arraycopy(mvp, 0, lineMvp, 0, 16);
                    line.draw(lineMvp, new float[]{0.6f, 0.6f, 0.6f, smoothT});

                    System.arraycopy(mvp, 0, lineMvp, 0, 16);
                    Matrix.rotateM(lineMvp, 0, 90, 0, 0, 1);
                    line.draw(lineMvp, new float[]{0.6f, 0.6f, 0.6f, smoothT});
                }

                // Draw pieces based on game state
                int piece = game.getPiece(row, col);
                if (piece != DamaGame.EMPTY && !(isDragging && row == selectedRow && col == selectedCol)) {
                    drawGamePiece(mvp, piece);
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
            drawGamePiece(mvp, piece);
        }
    }

    private void drawGamePiece(float[] mvp, int piece) {
        float[] color = getPieceColor(piece);
        boolean isDama = (piece == DamaGame.RED_DAMA || piece == DamaGame.BLUE_DAMA);
        
        if (isDama) {
            // Draw a slightly larger outer circle or double circle for Dama
            drawPiece(mvp, color);
            float[] innerMvp = new float[16];
            System.arraycopy(mvp, 0, innerMvp, 0, 16);
            Matrix.scaleM(innerMvp, 0, 0.7f, 0.7f, 1);
            drawPiece(innerMvp, new float[]{1.0f, 1.0f, 1.0f, 0.5f}); // Semi-transparent white ring
        } else {
            drawPiece(mvp, color);
        }
    }

    private float[] getPieceColor(int piece) {
        if (piece == DamaGame.BLUE_PIECE || piece == DamaGame.BLUE_DAMA) {
            return new float[]{0.0f, 0.0f, 1.0f, 1.0f};
        } else if (piece == DamaGame.RED_PIECE || piece == DamaGame.RED_DAMA) {
            return new float[]{1.0f, 0.0f, 0.0f, 1.0f};
        }
        return new float[]{0,0,0,0};
    }

    private void drawPiece(float[] mvp, float[] color) {
        float[] pieceMvp = new float[16];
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
