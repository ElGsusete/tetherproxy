package com.gsuse.tetherproxy;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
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
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * First-run coach-mark overlay. It dims everything except one highlighted
 * view, forwards taps inside that hole to the real control, and only lets the
 * highlighted control (or skip / step action) be activated. Step changes glide
 * the spotlight to the next target and cross-fade the tooltip.
 */
public class TutorialOverlay extends FrameLayout {

    public interface Listener {
        void onTargetClick();
        void onSkip();
        void onAction();
    }

    private static final long HOLE_MOVE_MS = 300L;
    private static final long HOLE_REVEAL_MS = 320L;
    private static final long TIP_OUT_MS = 90L;
    private static final long TIP_IN_MS = 210L;
    private static final long PULSE_MS = 460L;
    private static final long DISMISS_MS = 150L;

    private final Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pulsePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path scrimPath = new Path();
    private final Rect targetRect = new Rect();
    private final Rect holeRect = new Rect();
    private final Rect holeNow = new Rect();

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
    private boolean transitioning;
    private boolean dismissing;
    private boolean revealPending;
    private boolean firstReveal;
    private boolean hasShownAnyStep;
    private int stepRequestId;
    private int tipLeft;
    private int tipTop;

    private ValueAnimator holeAnimator;
    private ValueAnimator scrimAnimator;
    private ValueAnimator pulseAnimator;
    private float scrimAlpha;
    private float pulse = 1f;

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
        pulsePaint.setColor(context.getColor(R.color.accent_fill));
        pulsePaint.setStyle(Paint.Style.STROKE);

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

    public void showStep(final int step, final int total, final View target, final int titleRes,
                         final int bodyRes, final boolean targetClickable, final int actionLabelRes) {
        cancelStepAnimations();
        final int requestId = ++stepRequestId;
        Context context = getContext();
        final String announcement = context.getString(R.string.tutorial_counter, step, total)
                + ". " + context.getString(titleRes) + ". " + context.getString(bodyRes);
        postDelayed(new Runnable() {
            @Override
            public void run() {
                if (requestId == stepRequestId && !dismissing) {
                    announceForAccessibility(announcement);
                }
            }
        }, 190L);

        if (hasShownAnyStep && animationsEnabled() && getParent() != null) {
            transitioning = true;
            trackingTarget = false;
            setTargetPressed(false);
            tip.animate().cancel();
            tip.animate()
                    .alpha(0f)
                    .translationY(-dp(6))
                    .setDuration(TIP_OUT_MS)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            if (requestId == stepRequestId && !dismissing) {
                                applyStep(step, total, target, titleRes, bodyRes,
                                        targetClickable, actionLabelRes);
                            }
                        }
                    })
                    .start();
            return;
        }
        applyStep(step, total, target, titleRes, bodyRes, targetClickable, actionLabelRes);
    }

    private void applyStep(int step, int total, View target, int titleRes, int bodyRes,
                           boolean targetClickable, int actionLabelRes) {
        if (dismissing) {
            return;
        }
        this.target = target;
        this.targetClickable = targetClickable;
        this.hasAction = actionLabelRes != 0;
        this.targetEnabled = true;
        this.transitioning = false;
        trackingTarget = false;
        setTargetPressed(false);

        counter.setText(getContext().getString(R.string.tutorial_counter, step, total));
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
            Rect margin = new Rect(0, 0, 0, dp(130));
            target.requestRectangleOnScreen(margin, true);
        }
        firstReveal = !hasShownAnyStep;
        hasShownAnyStep = true;
        revealPending = true;
        tip.animate().cancel();
        if (animationsEnabled()) {
            tip.setAlpha(0f);
            tip.setTranslationY(dp(10));
        } else {
            tip.setAlpha(1f);
            tip.setTranslationY(0f);
        }
        post(new Runnable() {
            @Override
            public void run() {
                if (!dismissing) {
                    refreshLayout();
                }
            }
        });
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

    public void dismiss(final Runnable onEnd) {
        if (dismissing) {
            return;
        }
        dismissing = true;
        stepRequestId++;
        transitioning = false;
        trackingTarget = false;
        setTargetPressed(false);
        cancelStepAnimations();
        tip.animate().cancel();
        if (!animationsEnabled()) {
            if (onEnd != null) {
                onEnd.run();
            }
            return;
        }
        animate().cancel();
        animate()
                .alpha(0f)
                .setDuration(DISMISS_MS)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(new Runnable() {
                    @Override
                    public void run() {
                        if (onEnd != null) {
                            onEnd.run();
                        }
                    }
                })
                .start();
    }

    private void updateContentDescription() {
        setContentDescription(title.getText().toString() + ". " + body.getText().toString());
    }

    private boolean animationsEnabled() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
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

        if (revealPending) {
            revealPending = false;
            if (dismissing) {
                return;
            }
            if (!hasHole || !animationsEnabled()) {
                snapToCurrentStep();
            } else {
                startRevealAnimations(firstReveal);
            }
        }
    }

    private void snapToCurrentStep() {
        cancelStepAnimations();
        holeNow.set(holeRect);
        scrimAlpha = 1f;
        pulse = 1f;
        tip.animate().cancel();
        tip.setAlpha(1f);
        tip.setTranslationY(0f);
        invalidate();
    }

    private void startRevealAnimations(boolean first) {
        cancelStepAnimations();
        Rect to = new Rect(holeRect);
        Rect from;
        if (first) {
            from = new Rect(to);
            int cx = to.centerX();
            int cy = to.centerY();
            int smallW = Math.max(dp(22), Math.round(to.width() * 0.34f));
            int smallH = Math.max(dp(14), Math.round(to.height() * 0.34f));
            from.set(cx - smallW / 2, cy - smallH / 2, cx + smallW / 2, cy + smallH / 2);
            holeNow.set(from);
            scrimAlpha = 0f;
            scrimAnimator = ValueAnimator.ofFloat(0f, 1f);
            scrimAnimator.setDuration(220L);
            scrimAnimator.setInterpolator(new DecelerateInterpolator());
            scrimAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                @Override
                public void onAnimationUpdate(ValueAnimator animation) {
                    scrimAlpha = (float) animation.getAnimatedValue();
                    invalidate();
                }
            });
            scrimAnimator.start();
        } else {
            if (holeNow.isEmpty()) {
                holeNow.set(to);
            }
            from = new Rect(holeNow);
        }

        holeAnimator = ValueAnimator.ofFloat(0f, 1f);
        holeAnimator.setDuration(first ? HOLE_REVEAL_MS : HOLE_MOVE_MS);
        holeAnimator.setInterpolator(new DecelerateInterpolator(1.7f));
        final Rect startRect = from;
        final Rect endRect = to;
        holeAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float f = (float) animation.getAnimatedValue();
                holeNow.set(
                        Math.round(startRect.left + (endRect.left - startRect.left) * f),
                        Math.round(startRect.top + (endRect.top - startRect.top) * f),
                        Math.round(startRect.right + (endRect.right - startRect.right) * f),
                        Math.round(startRect.bottom + (endRect.bottom - startRect.bottom) * f));
                invalidate();
            }
        });
        holeAnimator.start();

        long pulseDelay = first ? 80L : 50L;
        pulse = 0f;
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f);
        pulseAnimator.setStartDelay(pulseDelay);
        pulseAnimator.setDuration(PULSE_MS);
        pulseAnimator.setInterpolator(new DecelerateInterpolator());
        pulseAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                pulse = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        pulseAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                pulse = 1f;
                invalidate();
            }
        });
        pulseAnimator.start();

        tip.animate().cancel();
        tip.setAlpha(0f);
        tip.setTranslationY(dp(10));
        tip.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(first ? 70L : 50L)
                .setDuration(TIP_IN_MS)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    private void cancelStepAnimations() {
        if (holeAnimator != null) {
            holeAnimator.cancel();
            holeAnimator = null;
        }
        if (scrimAnimator != null) {
            scrimAnimator.cancel();
            scrimAnimator = null;
        }
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        dismissing = true;
        stepRequestId++;
        transitioning = false;
        trackingTarget = false;
        setTargetPressed(false);
        cancelStepAnimations();
        tip.animate().cancel();
        animate().cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int scrimBaseAlpha = 0xCC;
        scrimPaint.setAlpha(Math.round(scrimBaseAlpha * Math.max(0f, Math.min(1f, scrimAlpha))));
        if (hasHole && !holeNow.isEmpty()) {
            scrimPath.reset();
            scrimPath.setFillType(Path.FillType.EVEN_ODD);
            scrimPath.addRect(0f, 0f, width, height, Path.Direction.CW);
            scrimPath.addRect(holeNow.left, holeNow.top, holeNow.right, holeNow.bottom, Path.Direction.CW);
            canvas.drawPath(scrimPath, scrimPaint);
            if (pulse < 1f) {
                float expand = (2f + pulse * 9f) * density;
                pulsePaint.setAlpha(Math.round((1f - pulse) * 130f));
                pulsePaint.setStrokeWidth(1.5f * density);
                canvas.drawRect(holeNow.left - expand, holeNow.top - expand,
                        holeNow.right + expand, holeNow.bottom + expand, pulsePaint);
            }
            ringPaint.setStrokeWidth((pressed ? 3.5f : 2f) * density);
            canvas.drawRect(holeNow.left, holeNow.top, holeNow.right, holeNow.bottom, ringPaint);
        } else {
            canvas.drawRect(0f, 0f, width, height, scrimPaint);
        }
    }

    private boolean isInsideActiveTarget(float x, float y) {
        return !dismissing && !transitioning && targetClickable && targetEnabled
                && hasHole && holeRect.contains((int) x, (int) y);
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
        if (target != null && targetClickable && targetEnabled && !transitioning && !dismissing) {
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
        if (dismissing) {
            return true;
        }
        if (targetClickable && targetEnabled && target != null) {
            activateTarget();
        } else if (hasAction && listener != null) {
            listener.onAction();
        }
        return true;
    }
}
