package com.reygieceliz.damaboardgame;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.util.AttributeSet;
import android.view.MotionEvent;

public class DamaView extends GLSurfaceView {

    private final DamaGLRenderer renderer;
    private final DamaGame game;

    public DamaView(Context context) {
        super(context);
        game = new DamaGame();
        renderer = new DamaGLRenderer(game);
        setEGLContextClientVersion(2);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }

    public DamaView(Context context, AttributeSet attrs) {
        super(context, attrs);
        game = new DamaGame();
        renderer = new DamaGLRenderer(game);
        setEGLContextClientVersion(2);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
    }

    public void startGame() {
        renderer.startGameAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        int width = getWidth();
        int height = getHeight();

        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                renderer.handleTouchDown(x, y, width, height);
                break;
            case MotionEvent.ACTION_MOVE:
                renderer.handleTouchMove(x, y, width, height);
                break;
            case MotionEvent.ACTION_UP:
                renderer.handleTouchUp(x, y, width, height);
                break;
        }
        return true;
    }
}
