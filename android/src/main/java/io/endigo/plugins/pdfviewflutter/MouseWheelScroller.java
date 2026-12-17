package io.endigo.plugins.pdfviewflutter;

import android.content.Context;
import android.os.Build;
import android.util.TypedValue;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import com.github.barteksc.pdfviewer.PDFView;

/**
 * Scrolls the PDF with the mouse wheel.
 *
 * <p>android-pdf-viewer only moves the document from touch gestures and ignores
 * {@link MotionEvent#ACTION_SCROLL}, so without this a mouse or trackpad cannot scroll it.
 */
final class MouseWheelScroller implements View.OnGenericMotionListener {
    // Same distance per wheel step as the platform default (ViewConfiguration), for API < 26.
    private static final float FALLBACK_SCROLL_FACTOR_DP = 64f;

    private final PDFView pdfView;
    private final float verticalFactor;
    private final float horizontalFactor;

    MouseWheelScroller(Context context, PDFView pdfView) {
        this(pdfView, verticalFactor(context), horizontalFactor(context));
    }

    MouseWheelScroller(PDFView pdfView, float verticalFactor, float horizontalFactor) {
        this.pdfView = pdfView;
        this.verticalFactor = verticalFactor;
        this.horizontalFactor = horizontalFactor;
    }

    private static float verticalFactor(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return ViewConfiguration.get(context).getScaledVerticalScrollFactor();
        }
        return fallbackFactor(context);
    }

    private static float horizontalFactor(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return ViewConfiguration.get(context).getScaledHorizontalScrollFactor();
        }
        return fallbackFactor(context);
    }

    private static float fallbackFactor(Context context) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                FALLBACK_SCROLL_FACTOR_DP,
                context.getResources().getDisplayMetrics());
    }

    @Override
    public boolean onGenericMotion(View view, MotionEvent event) {
        if (event.getActionMasked() != MotionEvent.ACTION_SCROLL
                || !event.isFromSource(InputDevice.SOURCE_CLASS_POINTER)) {
            return false;
        }
        // Follow the swipe setting, and wait for the document: PDFView dereferences it when moving.
        if (!pdfView.isSwipeEnabled() || pdfView.getPageCount() == 0) {
            return false;
        }
        // PDFView offsets are zero at the start of the document and negative after it. A positive
        // AXIS_VSCROLL (wheel away from the user) shows earlier content, so the offset grows;
        // a positive AXIS_HSCROLL shows content further right, so the offset shrinks.
        // "0f -" and not a unary minus, so that no horizontal movement is 0f and not -0f.
        final float dx = 0f - event.getAxisValue(MotionEvent.AXIS_HSCROLL) * horizontalFactor;
        final float dy = event.getAxisValue(MotionEvent.AXIS_VSCROLL) * verticalFactor;
        if (dx == 0f && dy == 0f) {
            return false;
        }
        // A fling still running would overwrite the new position on its next frame.
        pdfView.stopFling();
        // moveRelativeTo keeps the offsets inside the document.
        pdfView.moveRelativeTo(dx, dy);
        // Setting the offset it already has is the only public way to reach loadPageByOffset(),
        // which updates the current page and renders the newly visible parts.
        final float positionOffset = pdfView.getPositionOffset();
        if (Float.isNaN(positionOffset)) {
            // 0 / 0: the document is exactly as long as the view (e.g. one page with auto spacing).
            // Setting NaN would make the offset NaN for good, so only render again.
            pdfView.loadPages();
        } else {
            pdfView.setPositionOffset(positionOffset);
        }
        return true;
    }
}
