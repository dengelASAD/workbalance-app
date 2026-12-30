package com.workbalance.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

/** Animated wave background (Lab 4). Draws two translucent sine waves along the bottom edge. */
public final class WaveView extends View {
    private final Paint back = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint front = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private ValueAnimator animator;
    private float phase;

    public WaveView(Context context) {
        this(context, null);
    }

    public WaveView(Context context, AttributeSet attrs) {
        super(context, attrs);
        back.setColor(context.getColor(R.color.wave_back));
        front.setColor(context.getColor(R.color.wave_front));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        animator = ValueAnimator.ofFloat(0f, (float) (2 * Math.PI));
        animator.setDuration(4500);
        animator.setInterpolator(new LinearInterpolator());
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.addUpdateListener(
                a -> {
                    phase = (float) a.getAnimatedValue();
                    invalidate();
                });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animator != null) animator.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        wave(canvas, back, 0.60f, 0.07f, phase);
        wave(canvas, front, 0.74f, 0.06f, 1.5f - phase * 1.3f);
    }

    private void wave(Canvas canvas, Paint paint, float level, float amplitude, float shift) {
        int w = getWidth(), h = getHeight();
        if (w == 0 || h == 0) return;
        float base = h * level, amp = h * amplitude;
        path.reset();
        path.moveTo(0, h);
        for (int x = 0; x <= w; x += 8) {
            double angle = 2 * Math.PI * 1.5 * x / w + shift;
            path.lineTo(x, base + amp * (float) Math.sin(angle));
        }
        path.lineTo(w, h);
        path.close();
        canvas.drawPath(path, paint);
    }
}
