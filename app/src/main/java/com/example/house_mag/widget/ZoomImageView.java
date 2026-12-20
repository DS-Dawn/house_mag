package com.example.house_mag.widget;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatImageView;

/**
 * 支持双指缩放、双击放大、放大后拖动查看的 ImageView。
 *
 * <p>只依赖系统组件，不引第三方库。图片先按 View 大小等比缩放到「刚好放得下」
 * （baseMatrix），用户的手势叠加在 suppMatrix 上，最大放大 5 倍。</p>
 */
public class ZoomImageView extends AppCompatImageView {

    private static final float MAX_SCALE = 5f;
    private static final float DOUBLE_TAP_SCALE = 2.5f;

    private final Matrix baseMatrix = new Matrix();
    private final Matrix suppMatrix = new Matrix();
    private final Matrix drawMatrix = new Matrix();

    private ScaleGestureDetector scaleDetector;
    private GestureDetector gestureDetector;
    private boolean ready = false;

    public ZoomImageView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public ZoomImageView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ZoomImageView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        setScaleType(ScaleType.MATRIX);
        scaleDetector = new ScaleGestureDetector(context, new ScaleListener());
        gestureDetector = new GestureDetector(context, new GestureListener());
        gestureDetector.setIsLongpressEnabled(false);
    }

    @Override
    public void setImageDrawable(@Nullable Drawable drawable) {
        super.setImageDrawable(drawable);
        // 等 View 量好尺寸再算 baseMatrix
        post(this::configureBase);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        configureBase();
    }

    /** 计算「刚好放得下」的基准矩阵，并把用户缩放复位。 */
    private void configureBase() {
        Drawable drawable = getDrawable();
        int viewWidth = getWidth();
        int viewHeight = getHeight();
        if (drawable == null || viewWidth == 0 || viewHeight == 0) return;

        int imageWidth = drawable.getIntrinsicWidth();
        int imageHeight = drawable.getIntrinsicHeight();
        if (imageWidth <= 0 || imageHeight <= 0) return;

        float scale = Math.min((float) viewWidth / imageWidth, (float) viewHeight / imageHeight);
        baseMatrix.reset();
        baseMatrix.postScale(scale, scale);
        baseMatrix.postTranslate((viewWidth - imageWidth * scale) / 2f,
                (viewHeight - imageHeight * scale) / 2f);
        suppMatrix.reset();
        ready = true;
        applyMatrix();
    }

    private void applyMatrix() {
        drawMatrix.set(baseMatrix);
        drawMatrix.postConcat(suppMatrix);
        setImageMatrix(drawMatrix);
    }

    /** 相对「刚好放得下」的放大倍数。 */
    private float currentScale() {
        float[] values = new float[9];
        suppMatrix.getValues(values);
        return values[Matrix.MSCALE_X];
    }

    private void resetZoom() {
        suppMatrix.reset();
        applyMatrix();
    }

    /** 放大后把图片边界拉回 View 内：小的方向居中，大的方向不允许露出空白。 */
    private void fixTranslation() {
        Drawable drawable = getDrawable();
        if (drawable == null) return;

        RectF rect = new RectF(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        drawMatrix.set(baseMatrix);
        drawMatrix.postConcat(suppMatrix);
        drawMatrix.mapRect(rect);

        float dx = 0f;
        float dy = 0f;
        float viewWidth = getWidth();
        float viewHeight = getHeight();

        if (rect.width() <= viewWidth) {
            dx = (viewWidth - rect.width()) / 2f - rect.left;
        } else if (rect.left > 0) {
            dx = -rect.left;
        } else if (rect.right < viewWidth) {
            dx = viewWidth - rect.right;
        }

        if (rect.height() <= viewHeight) {
            dy = (viewHeight - rect.height()) / 2f - rect.top;
        } else if (rect.top > 0) {
            dy = -rect.top;
        } else if (rect.bottom < viewHeight) {
            dy = viewHeight - rect.bottom;
        }

        if (dx != 0f || dy != 0f) {
            suppMatrix.postTranslate(dx, dy);
            applyMatrix();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!ready) return super.onTouchEvent(event);
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        return true;
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            float current = currentScale();
            float factor = detector.getScaleFactor();
            float target = current * factor;
            if (target > MAX_SCALE) {
                factor = MAX_SCALE / current;
            } else if (target < 1f) {
                factor = 1f / current;
            }
            suppMatrix.postScale(factor, factor, detector.getFocusX(), detector.getFocusY());
            // 缩回 1 倍时把可能残留的位移清掉
            if (currentScale() <= 1.0001f) {
                suppMatrix.reset();
            }
            applyMatrix();
            fixTranslation();
            return true;
        }
    }

    private class GestureListener extends GestureDetector.SimpleOnGestureListener {
        @Override
        public boolean onDown(@NonNull MotionEvent e) {
            return true;
        }

        @Override
        public boolean onScroll(@NonNull MotionEvent e1, @NonNull MotionEvent e2,
                                float distanceX, float distanceY) {
            if (scaleDetector.isInProgress() || currentScale() <= 1f) return false;
            suppMatrix.postTranslate(-distanceX, -distanceY);
            applyMatrix();
            fixTranslation();
            return true;
        }

        @Override
        public boolean onDoubleTap(@NonNull MotionEvent e) {
            if (currentScale() > 1.01f) {
                resetZoom();
                return true;
            }
            float factor = DOUBLE_TAP_SCALE / currentScale();
            suppMatrix.postScale(factor, factor, e.getX(), e.getY());
            applyMatrix();
            fixTranslation();
            return true;
        }
    }
}
