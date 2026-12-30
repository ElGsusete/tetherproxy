package com.gsuse.tetherproxy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * First-run coach-mark overlay. It dims everything except one highlighted
 * view, forwards taps inside that hole to the real control, and only lets the
 * highlighted control (or skip / final done) be activated.
 */
public class TutorialOverlay extends FrameLayout {

    public interface Listener {
        void onTargetClick();
        void onSkip();
        void onAction();
    }

    private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path scrimPath = new Path();
    private final Rect targetRect = new Rect();
    private final Rect holeRect = new Rect();

    private final int holePad;
    private final int tipMargin;
    private final int tipGap;
    private final int maxTipWidth;

    private final View tip;
    private final TextView counter;
    private final TextView title;
    private final TextView body;
    private final TextView done;
    private final ImageView skip;

    private Listener listener;
    private View target;
    private boolean targetClickable;
    private boolean hasAction;
    private boolean targetEnabled = true;
    private boolean hasHole;
    private boolean trackingTarget;
    private boolean pressed;
    private int tipLeft;
    private int tipTop;

    public TutorialOverlay(Context context) {
        super(context);
        float density = context.getResources().getDisplayMetrics().density;
        holePad = Math.round(6f * density);
        tipMargin = Math.round(16f * density);
        tipGap = Math.round(14f * density);
        maxTipWidth = Math.round(420f * density);

        scrimPaint.setColor(0xCC0D0C0A);
        scrimPaint.setStyle(Paint.Style.FILL);
        ringPaint.setColor(context.getColor(R.color.accent_fill));
        ringPaint.setStyle(Paint.Style.STROKE);

        setWillNotDraw(false);
        setClickable(true);
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);

        tip = LayoutInflater.from(context).inflate(R.layout.view_tutorial_tip, this, false);
        counter = tip.findViewById(R.id.tutorialTipCounter);
        title = tip.findViewById(R.id.tutorialTipTitle);
        body = tip.findViewById(R.id.tutorialTipBody);
        done = tip.findViewById(R.id.tutorialTipDone);
        skip = tip.findViewById(R.id.tutorialTipSkip);

        tip.setOnTouchListener(new OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                return true;
            }
        });
        skip.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onSkip();
                }
            }
        });
        done.setOnClickListener(new OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onAction();
                }
            }
        });
        addView(tip, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void showStep(int step, int total, View target, int titleRes, int bodyRes,
                         boolean targetClickable, int actionLabelRes) {
        this.target = target;
        this.targetClickable = targetClickable;
        this.hasAction = actionLabelRes != 0;
        this.targetEnabled = true;
        trackingTarget = false;
        setTargetPressed(false);

        Context context = getContext();
        counter.setText(context.getString(R.string.tutorial_counter, step, total));
        title.setText(titleRes);
        body.setText(bodyRes);
        if (hasAction) {
            done.setText(actionLabelRes);
            done.setVisibility(VISIBLE);
        } else {
            done.setVisibility(GONE);
        }
        updateContentDescription();

        if (target != null) {
            Rect margin = new Rect(0, 0, 0, Math.round(130f * context.getResources().getDisplayMetrics().density));
            target.requestRectangleOnScreen(margin, true);
        }
        post(new Runnable() {
            @Override
            public void run() {
                refreshLayout();
            }
        });
        final String announcement = context.getString(R.string.tutorial_counter, step, total)
                + ". " + context.getString(titleRes) + ". " + context.getString(bodyRes);
        postDelayed(new Runnable() {
            @Override
            public void run() {
                announceForAccessibility(announcement);
            }
        }, 180L);
    }

    public void setBody(int bodyRes) {
        body.setText(bodyRes);
        updateContentDescription();
    }

    public void setTargetEnabled(boolean enabled) {
        targetEnabled = enabled;
        if (!enabled) {
            trackingTarget = false;
            setTargetPressed(false);
        }
        updateContentDescription();
        invalidate();
    }

    private void updateContentDescription() {
        setContentDescription(title.getText().toString() + ". " + body.getText().toString());
    }

    private void refreshLayout() {
        requestLayout();
        invalidate();
    }

    private void updateTargetRects(int width, int height) {
        hasHole = false;
        if (target == null || width <= 0 || height <= 0) {
            return;
        }
        int[] targetLoc = new int[2];
        int[] overlayLoc = new int[2];
        target.getLocationOnScreen(targetLoc);
        getLocationOnScreen(overlayLoc);
        int left = targetLoc[0] - overlayLoc[0];
        int top = targetLoc[1] - overlayLoc[1];
        targetRect.set(left, top, left + target.getWidth(), top + target.getHeight());
        if (targetRect.right <= 0 || targetRect.left >= width
                || targetRect.bottom <= 0 || targetRect.top >= height) {
            return;
        }
        holeRect.set(targetRect.left - holePad, targetRect.top - holePad,
                targetRect.right + holePad, targetRect.bottom + holePad);
        if (holeRect.intersect(0, 0, width, height)) {
            hasHole = true;
        }
    }

    private void measureAndPlaceTip(int width, int height, int tipWidth) {
        int widthSpec = MeasureSpec.makeMeasureSpec(tipWidth, MeasureSpec.EXACTLY);
        int heightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
        tip.measure(widthSpec, heightSpec);
        int desiredHeight = tip.getMeasuredHeight();

        int x = Math.max(tipMargin, (width - tipWidth) / 2);
        x = Math.min(x, Math.max(tipMargin, width - tipWidth - tipMargin));

        int y = Math.max(tipMargin, (height - desiredHeight) / 2);
        if (hasHole) {
            int below = holeRect.bottom + tipGap;
            int aboveTop = holeRect.top - tipGap;
            int bottomLimit = height - tipMargin;
            if (below + desiredHeight <= bottomLimit) {
                y = below;
            } else if (aboveTop - desiredHeight >= tipMargin) {
                y = aboveTop - desiredHeight;
            } else {
                int availableBelow = bottomLimit - below;
                int availableAbove = aboveTop - tipMargin;
                if (availableBelow >= availableAbove && availableBelow > 0) {
                    int capped = Math.min(desiredHeight, availableBelow);
                    tip.measure(widthSpec, MeasureSpec.makeMeasureSpec(capped, MeasureSpec.EXACTLY));
                    y = below;
                } else if (availableAbove > 0) {
                    int capped = Math.min(desiredHeight, availableAbove);
                    tip.measure(widthSpec, MeasureSpec.makeMeasureSpec(capped, MeasureSpec.EXACTLY));
                    y = aboveTop - capped;
                } else {
                    y = Math.max(tipMargin, bottomLimit - desiredHeight);
                }
            }
        }
        tipLeft = x;
        tipTop = y;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        updateTargetRects(width, height);
        int tipWidth = Math.min(Math.max(0, width - tipMargin * 2), maxTipWidth);
        measureAndPlaceTip(width, height, tipWidth);
        setMeasuredDimension(width, height);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int tipWidth = tip.getMeasuredWidth();
        int tipHeight = tip.getMeasuredHeight();
        tip.layout(tipLeft, tipTop, tipLeft + tipWidth, tipTop + tipHeight);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        if (hasHole) {
            scrimPath.reset();
            scrimPath.setFillType(Path.FillType.EVEN_ODD);
            scrimPath.addRect(0f, 0f, width, height, Path.Direction.CW);
            scrimPath.addRect(holeRect.left, holeRect.top, holeRect.right, holeRect.bottom, Path.Direction.CW);
            canvas.drawPath(scrimPath, scrimPaint);
            float density = getResources().getDisplayMetrics().density;
            ringPaint.setStrokeWidth((pressed ? 3.5f : 2f) * density);
            canvas.drawRect(holeRect.left, holeRect.top, holeRect.right, holeRect.bottom, ringPaint);
        } else {
            canvas.drawRect(0f, 0f, width, height, scrimPaint);
        }
    }

    private boolean isInsideActiveTarget(float x, float y) {
        return targetClickable && targetEnabled && hasHole && holeRect.contains((int) x, (int) y);
    }

    private void setTargetPressed(boolean value) {
        if (pressed == value) {
            return;
        }
        pressed = value;
        if (target != null) {
            target.setPressed(value);
        }
        invalidate();
    }

    private void activateTarget() {
        if (target != null && targetClickable && targetEnabled) {
            target.playSoundEffect(SoundEffectConstants.CLICK);
            target.performClick();
            if (listener != null) {
                listener.onTargetClick();
            }
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (trackingTarget) {
            switch (action) {
                case MotionEvent.ACTION_MOVE:
                    if (pressed && !isInsideActiveTarget(event.getX(), event.getY())) {
                        setTargetPressed(false);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    trackingTarget = false;
                    boolean fire = pressed && isInsideActiveTarget(event.getX(), event.getY());
                    setTargetPressed(false);
                    if (fire) {
                        activateTarget();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    trackingTarget = false;
                    setTargetPressed(false);
                    return true;
                default:
                    return true;
            }
        }
        if (action == MotionEvent.ACTION_DOWN && isInsideActiveTarget(event.getX(), event.getY())) {
            trackingTarget = true;
            setTargetPressed(true);
            return true;
        }
        return super.dispatchTouchEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return true;
    }

    @Override
    public boolean performClick() {
        super.performClick();
        if (targetClickable && targetEnabled && target != null) {
            activateTarget();
        } else if (hasAction && listener != null) {
            listener.onAction();
        }
        return true;
    }
}
