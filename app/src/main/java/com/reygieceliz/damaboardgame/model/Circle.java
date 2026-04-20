package com.reygieceliz.damaboardgame.model;

import android.opengl.GLES20;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import com.reygieceliz.damaboardgame.DamaGLRenderer;

public class Circle {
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

        int vertexShader = DamaGLRenderer.loadShader(GLES20.GL_VERTEX_SHADER, 
            "uniform mat4 uMVPMatrix; attribute vec4 vPosition; void main() { gl_Position = uMVPMatrix * vPosition; }");
        int fragmentShader = DamaGLRenderer.loadShader(GLES20.GL_FRAGMENT_SHADER, 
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
