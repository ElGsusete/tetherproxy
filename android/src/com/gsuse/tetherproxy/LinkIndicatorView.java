package com.gsuse.tetherproxy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** Straight patch link between the two endpoints: filled accent when active, hairline outline when idle. */
public class LinkIndicatorView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean active = false;

    public LinkIndicatorView(Context context) {
        super(context);
        init();
    }

    public LinkIndicatorView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public LinkIndicatorView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        float density = getResources().getDisplayMetrics().density;
        linePaint.setStyle(Paint.Style.FILL);
        linePaint.setStrokeWidth(2f * density);
        nodePaint.setStrokeWidth(1.5f * density);
    }

    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
            invalidate();
        }
    }

    public boolean isActive() {
        return active;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        float cy = h / 2f;
        float node = 9f * density;
        float half = node / 2f;
        float lineY = cy - density;
        int color = getContext().getColor(active ? R.color.accent_fill : R.color.hairline);

        float leftX = half;
        float rightX = w - half;

        linePaint.setColor(color);
        canvas.drawRect(leftX, lineY, rightX, lineY + 2f * density, linePaint);

        if (active) {
            nodePaint.setStyle(Paint.Style.FILL);
            nodePaint.setColor(color);
            canvas.drawRect(leftX - half, cy - half, leftX + half, cy + half, nodePaint);
            canvas.drawRect(rightX - half, cy - half, rightX + half, cy + half, nodePaint);
        } else {
            nodePaint.setStyle(Paint.Style.STROKE);
            nodePaint.setColor(color);
            canvas.drawRect(leftX - half, cy - half, leftX + half, cy + half, nodePaint);
            canvas.drawRect(rightX - half, cy - half, rightX + half, cy + half, nodePaint);
        }
    }
}
