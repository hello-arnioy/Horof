package com.horof.keyboard;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.util.function.IntConsumer;

final class SpacebarGesture implements View.OnTouchListener {
    private final IntConsumer switchLayout;
    private boolean tracking;
    private float startX;
    private float startY;
    private float maxMovement;

    SpacebarGesture(IntConsumer switchLayout) {
        this.switchLayout = switchLayout;
    }

    @Override public boolean onTouch(View key, MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                tracking = true;
                startX = event.getRawX();
                startY = event.getRawY();
                maxMovement = 0;
                key.drawableHotspotChanged(event.getX(), event.getY());
                key.setPressed(true);
                break;
            case MotionEvent.ACTION_MOVE:
                if (tracking) {
                    maxMovement = Math.max(maxMovement, movement(event));
                    if (maxMovement > ViewConfiguration.get(key.getContext()).getScaledTouchSlop()) {
                        key.setPressed(false);
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
                key.setPressed(false);
                if (tracking) {
                    tracking = false;
                    release(key, event);
                }
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                tracking = false;
                key.setPressed(false);
                break;
            default:
                break;
        }
        return true;
    }

    private float movement(MotionEvent event) {
        return Math.max(Math.abs(event.getRawX() - startX), Math.abs(event.getRawY() - startY));
    }

    private void release(View key, MotionEvent event) {
        int touchSlop = ViewConfiguration.get(key.getContext()).getScaledTouchSlop();
        int swipeDistance = Math.max(Palette.dp(key.getContext(), 32), touchSlop * 2);
        float deltaX = event.getRawX() - startX;
        float deltaY = event.getRawY() - startY;

        if (Math.abs(deltaX) >= swipeDistance && Math.abs(deltaX) >= 1.5f * Math.abs(deltaY)) {
            switchLayout.accept(deltaX < 0 ? 1 : -1);
        } else if (Math.max(maxMovement, movement(event)) <= touchSlop) {
            key.performClick();
        }
    }
}
