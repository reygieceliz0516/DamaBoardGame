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
        init();
    }

    public DamaView(Context context, AttributeSet attrs) {
        super(context, attrs);
        game = new DamaGame();
        renderer = new DamaGLRenderer(game);
        init();
    }

    private void init() {
        setEGLContextClientVersion(2);
        setRenderer(renderer);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        
        game.setMoveListener((fromRow, fromCol, toRow, toCol, piece) -> {
            renderer.animateMove(fromRow, fromCol, toRow, toCol, piece);
        });
    }

    public DamaGame getGame() {
        return game;
    }

    public void startGame() {
        renderer.startGameAnimation();
    }

    public void reset() {
        renderer.reset();
    }

    public void restartGame() {
        reset();
        game.resetBoard();
        renderer.startGameAnimation();
    }

    public void animateMove(int fromRow, int fromCol, int toRow, int toCol, int piece) {
        renderer.animateMove(fromRow, fromCol, toRow, toCol, piece);
    }

    public DamaGLRenderer getRenderer() {
        return renderer;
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
