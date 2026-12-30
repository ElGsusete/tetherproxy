package com.gsuse.tetherproxy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** Twelve-segment state bar: all accent when the proxy is active, all dim when stopped. */
public class SegmentBarView extends View {

    private static final int SEGMENTS = 12;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean active = false;

    public SegmentBarView(Context context) {
        super(context);
    }

    public SegmentBarView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public SegmentBarView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
            invalidate();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        float density = getResources().getDisplayMetrics().density;
        int width = Math.round((SEGMENTS * 6f + (SEGMENTS - 1) * 3f) * density);
        int height = Math.round(11f * density);
        setMeasuredDimension(resolveSize(width, widthMeasureSpec), resolveSize(height, heightMeasureSpec));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float density = getResources().getDisplayMetrics().density;
        float segW = 6f * density;
        float gap = 3f * density;
        paint.setColor(getContext().getColor(active ? R.color.accent_fill : R.color.hairline));
        float top = 0f;
        float bottom = getHeight();
        for (int i = 0; i < SEGMENTS; i++) {
            float left = i * (segW + gap);
            if (left + segW > getWidth()) {
                break;
            }
            canvas.drawRect(left, top, left + segW, bottom, paint);
        }
    }
}
