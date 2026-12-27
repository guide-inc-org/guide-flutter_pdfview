package com.github.barteksc.pdfviewer;

import android.content.Context;
import android.util.AttributeSet;

/**
 * A PDFView that keeps the line at the top of the view when its size changes (fold/unfold, split screen, rotation).
 * PDFView keeps the middle of the view as a part of the whole document, so the top moved by a few lines and a page
 * could move to the end of the page before it. It is in this package to read the package-private pdfFile.
 */
public class KeepPositionPDFView extends PDFView {

    public KeepPositionPDFView(Context context, AttributeSet set) {
        super(context, set);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        int page = -1;
        float partOfPage = 0;
        if (pdfFile != null && oldw > 0 && oldh > 0 && isSwipeVertical()) {
            float zoom = getZoom();
            float top = -getCurrentYOffset();
            page = pdfFile.getPageAtOffset(top, zoom);
            float pageLength = pdfFile.getPageLength(page, zoom);
            if (pageLength > 0) {
                partOfPage = (top - pdfFile.getPageOffset(page, zoom)) / pageLength;
            }
        }
        super.onSizeChanged(w, h, oldw, oldh);
        if (page >= 0 && pdfFile != null) {
            float zoom = getZoom();
            float top = pdfFile.getPageOffset(page, zoom) + partOfPage * pdfFile.getPageLength(page, zoom);
            moveTo(getCurrentXOffset(), -top);
            loadPages();
        }
    }
}
