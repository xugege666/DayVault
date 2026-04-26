package com.dayvault.ui

internal const val MIN_IMAGE_VIEWER_SCALE = 1f
internal const val MAX_IMAGE_VIEWER_SCALE = 5f

private const val IMAGE_VIEWER_BUTTON_ZOOM_IN = 1.25f
private const val IMAGE_VIEWER_BUTTON_ZOOM_OUT = 0.8f

internal fun imageViewerScaleAfterGesture(
    currentScale: Float,
    zoomChange: Float
): Float = (currentScale * zoomChange).coerceIn(MIN_IMAGE_VIEWER_SCALE, MAX_IMAGE_VIEWER_SCALE)

internal fun imageViewerScaleAfterButton(
    currentScale: Float,
    zoomIn: Boolean
): Float = imageViewerScaleAfterGesture(
    currentScale = currentScale,
    zoomChange = if (zoomIn) IMAGE_VIEWER_BUTTON_ZOOM_IN else IMAGE_VIEWER_BUTTON_ZOOM_OUT
)
