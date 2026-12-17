package io.endigo.plugins.pdfviewflutter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.view.InputDevice;
import android.view.MotionEvent;

import com.github.barteksc.pdfviewer.PDFView;

import org.junit.Before;
import org.junit.Test;
import org.mockito.InOrder;

public class MouseWheelScrollerTest {
    private static final float VERTICAL_FACTOR = 100f;
    private static final float HORIZONTAL_FACTOR = 50f;

    private PDFView pdfView;
    private MouseWheelScroller scroller;

    @Before
    public void setUp() {
        pdfView = mock(PDFView.class);
        when(pdfView.isSwipeEnabled()).thenReturn(true);
        when(pdfView.getPageCount()).thenReturn(3);
        when(pdfView.getPositionOffset()).thenReturn(0.25f);
        scroller = new MouseWheelScroller(pdfView, VERTICAL_FACTOR, HORIZONTAL_FACTOR);
    }

    private static MotionEvent wheel(float horizontal, float vertical) {
        final MotionEvent event = mock(MotionEvent.class);
        when(event.getActionMasked()).thenReturn(MotionEvent.ACTION_SCROLL);
        when(event.isFromSource(InputDevice.SOURCE_CLASS_POINTER)).thenReturn(true);
        when(event.getAxisValue(MotionEvent.AXIS_HSCROLL)).thenReturn(horizontal);
        when(event.getAxisValue(MotionEvent.AXIS_VSCROLL)).thenReturn(vertical);
        return event;
    }

    @Test
    public void wheelTowardsTheUserMovesToLaterContent() {
        assertTrue(scroller.onGenericMotion(pdfView, wheel(0f, -1f)));

        verify(pdfView).moveRelativeTo(0f, -VERTICAL_FACTOR);
        // Reloads the pages at the new position.
        verify(pdfView).setPositionOffset(0.25f);
    }

    @Test
    public void wheelAwayFromTheUserMovesToEarlierContent() {
        assertTrue(scroller.onGenericMotion(pdfView, wheel(0f, 2f)));

        verify(pdfView).moveRelativeTo(0f, 2 * VERTICAL_FACTOR);
    }

    @Test
    public void horizontalWheelMovesSideways() {
        assertTrue(scroller.onGenericMotion(pdfView, wheel(1f, 0f)));

        verify(pdfView).moveRelativeTo(-HORIZONTAL_FACTOR, 0f);
    }

    @Test
    public void doesNotSetANaNPositionWhenTheDocumentIsAsLongAsTheView() {
        // getPositionOffset() is 0 / 0 in that case.
        when(pdfView.getPositionOffset()).thenReturn(Float.NaN);

        assertTrue(scroller.onGenericMotion(pdfView, wheel(0f, -1f)));

        verify(pdfView).moveRelativeTo(0f, -VERTICAL_FACTOR);
        verify(pdfView, never()).setPositionOffset(anyFloat());
        verify(pdfView).loadPages();
    }

    @Test
    public void stopsARunningFlingBeforeMoving() {
        assertTrue(scroller.onGenericMotion(pdfView, wheel(0f, -1f)));

        final InOrder inOrder = inOrder(pdfView);
        inOrder.verify(pdfView).stopFling();
        inOrder.verify(pdfView).moveRelativeTo(0f, -VERTICAL_FACTOR);
    }

    @Test
    public void ignoresOtherGenericEvents() {
        final MotionEvent hover = wheel(0f, -1f);
        when(hover.getActionMasked()).thenReturn(MotionEvent.ACTION_HOVER_MOVE);

        assertFalse(scroller.onGenericMotion(pdfView, hover));

        verify(pdfView, never()).moveRelativeTo(anyFloat(), anyFloat());
    }

    @Test
    public void ignoresScrollFromNonPointerDevices() {
        final MotionEvent rotary = wheel(0f, -1f);
        when(rotary.isFromSource(InputDevice.SOURCE_CLASS_POINTER)).thenReturn(false);

        assertFalse(scroller.onGenericMotion(pdfView, rotary));

        verify(pdfView, never()).moveRelativeTo(anyFloat(), anyFloat());
    }

    @Test
    public void ignoresTheWheelWhenSwipeIsDisabled() {
        when(pdfView.isSwipeEnabled()).thenReturn(false);

        assertFalse(scroller.onGenericMotion(pdfView, wheel(0f, -1f)));

        verify(pdfView, never()).moveRelativeTo(anyFloat(), anyFloat());
    }

    @Test
    public void ignoresTheWheelBeforeTheDocumentIsLoaded() {
        when(pdfView.getPageCount()).thenReturn(0);

        assertFalse(scroller.onGenericMotion(pdfView, wheel(0f, -1f)));

        verify(pdfView, never()).moveRelativeTo(anyFloat(), anyFloat());
    }

    @Test
    public void ignoresAWheelEventWithoutMovement() {
        assertFalse(scroller.onGenericMotion(pdfView, wheel(0f, 0f)));

        verify(pdfView, never()).moveRelativeTo(anyFloat(), anyFloat());
    }
}
