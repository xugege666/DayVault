package com.dayvault.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageViewerZoomTest {
    @Test
    fun pinchZoomMultipliesCurrentScale() {
        val scale = imageViewerScaleAfterGesture(currentScale = 2f, zoomChange = 1.5f)

        assertEquals(3f, scale, 0.001f)
    }

    @Test
    fun zoomIsClampedToMaximum() {
        val scale = imageViewerScaleAfterGesture(currentScale = 4.5f, zoomChange = 2f)

        assertEquals(MAX_IMAGE_VIEWER_SCALE, scale, 0.001f)
    }

    @Test
    fun zoomIsClampedToMinimum() {
        val scale = imageViewerScaleAfterGesture(currentScale = 1.2f, zoomChange = 0.1f)

        assertEquals(MIN_IMAGE_VIEWER_SCALE, scale, 0.001f)
    }

    @Test
    fun buttonsZoomByFixedStep() {
        val zoomedIn = imageViewerScaleAfterButton(currentScale = 1f, zoomIn = true)
        val zoomedOut = imageViewerScaleAfterButton(currentScale = 2f, zoomIn = false)

        assertEquals(1.25f, zoomedIn, 0.001f)
        assertEquals(1.6f, zoomedOut, 0.001f)
    }
}
