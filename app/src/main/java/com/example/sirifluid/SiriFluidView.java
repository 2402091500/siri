package com.example.sirifluid;

import android.animation.TimeAnimator;
import android.content.Context;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

public class SiriFluidView extends View {
    private final Paint[] glowPaint = new Paint[7];
    private final Paint[] corePaint = new Paint[7];
    private final Paint auraPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final TimeAnimator animator = new TimeAnimator();

    private float touchX;
    private float touchY;
    private float touchStrength;
    private float elapsed;
    private boolean running;

    private static final int[] COLORS = {
            Color.rgb(255, 46, 154),
            Color.rgb(145, 69, 255),
            Color.rgb(45, 126, 255),
            Color.rgb(42, 223, 255),
            Color.rgb(91, 255, 214),
            Color.rgb(255, 211, 77),
            Color.rgb(255, 92, 92)
    };

    public SiriFluidView(Context context) {
        super(context);
        init();
    }

    public SiriFluidView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        setLayerType(View.LAYER_TYPE_HARDWARE, null);
        for (int i = 0; i < glowPaint.length; i++) {
            glowPaint[i] = new Paint(Paint.ANTI_ALIAS_FLAG);
            glowPaint[i].setStyle(Paint.Style.STROKE);
            glowPaint[i].setStrokeCap(Paint.Cap.ROUND);
            glowPaint[i].setColor(COLORS[i]);
            glowPaint[i].setAlpha(110);

            corePaint[i] = new Paint(Paint.ANTI_ALIAS_FLAG);
            corePaint[i].setStyle(Paint.Style.STROKE);
            corePaint[i].setStrokeCap(Paint.Cap.ROUND);
            corePaint[i].setColor(Color.argb(220,
                    Color.red(COLORS[i]),
                    Color.green(COLORS[i]),
                    Color.blue(COLORS[i])));
        }

        auraPaint.setStyle(Paint.Style.FILL);
        animator.setTimeListener((animation, totalTime, deltaTime) ->
                onAnimationTick(deltaTime));
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (!running) {
            animator.start();
            running = true;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        animator.cancel();
        running = false;
        super.onDetachedFromWindow();
    }

    private void onAnimationTick(long deltaMillis) {
        elapsed += deltaMillis * 0.001f;
        touchStrength *= 0.94f;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (touchX == 0f) {
            touchX = w * 0.5f;
            touchY = h * 0.5f;
        }

        float radius = Math.min(w, h) * 0.34f;
        auraPaint.setShader(new RadialGradient(
                w * 0.5f, h * 0.5f, radius,
                new int[]{0x302F8FFF, 0x181B8AFF, 0x00000000},
                new float[]{0f, 0.45f, 1f},
                Shader.TileMode.CLAMP));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN
                || event.getAction() == MotionEvent.ACTION_MOVE) {
            touchX = event.getX();
            touchY = event.getY();
            touchStrength = Math.min(1f, touchStrength + 0.24f);
            return true;
        }
        if (event.getAction() == MotionEvent.ACTION_UP
                || event.getAction() == MotionEvent.ACTION_CANCEL) {
            return true;
        }
        return super.onTouchEvent(event);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.rgb(5, 5, 10));

        float cx = getWidth() * 0.5f;
        float cy = getHeight() * 0.52f;
        float radius = Math.min(getWidth(), getHeight()) * 0.18f;

        canvas.drawCircle(cx, cy, radius * 2.5f, auraPaint);

        for (int i = 0; i < glowPaint.length; i++) {
            drawRibbon(canvas, i, cx, cy, radius);
        }
    }

    private void drawRibbon(Canvas canvas, int index, float cx, float cy, float radius) {
        float phase = elapsed * (0.72f + index * 0.055f) + index * 1.08f;
        float angle = phase * 0.42f + index * (float) (Math.PI * 2 / glowPaint.length);
        float span = radius * (1.15f + 0.16f * (float) Math.sin(phase * 1.7f));

        float dx = (float) Math.cos(angle);
        float dy = (float) Math.sin(angle);
        float px = -dy;
        float py = dx;

        float curve = radius * 0.55f * (float) Math.sin(phase * 1.31f + index);
        float touchInfluenceX = (touchX - cx) * 0.00018f * touchStrength * radius;
        float touchInfluenceY = (touchY - cy) * 0.00018f * touchStrength * radius;

        float x1 = cx - dx * span + px * curve + touchInfluenceX;
        float y1 = cy - dy * span + py * curve + touchInfluenceY;
        float x2 = cx + dx * span - px * curve - touchInfluenceX;
        float y2 = cy + dy * span - py * curve - touchInfluenceY;
        float bend = radius * (0.70f + 0.20f * (float) Math.sin(phase + index));

        path.reset();
        path.moveTo(x1, y1);
        path.cubicTo(
                cx - px * bend + touchInfluenceX,
                cy - py * bend + touchInfluenceY,
                cx + px * bend - touchInfluenceX,
                cy + py * bend - touchInfluenceY,
                x2, y2);

        float stroke = radius * (0.065f + 0.018f * (1f + (float) Math.sin(phase * 2f)));
        glowPaint[index].setStrokeWidth(stroke * 2.8f);
        glowPaint[index].setMaskFilter(new BlurMaskFilter(stroke * 1.8f,
                BlurMaskFilter.Blur.NORMAL));
        corePaint[index].setStrokeWidth(stroke);
        corePaint[index].setShader(new LinearGradient(
                x1, y1, x2, y2,
                new int[]{
                        0x40FFFFFF,
                        COLORS[index],
                        Color.WHITE,
                        COLORS[(index + 2) % COLORS.length],
                        0x40FFFFFF
                },
                new float[]{0f, 0.22f, 0.50f, 0.78f, 1f},
                Shader.TileMode.CLAMP));

        canvas.drawPath(path, glowPaint[index]);
        canvas.drawPath(path, corePaint[index]);
    }
}
