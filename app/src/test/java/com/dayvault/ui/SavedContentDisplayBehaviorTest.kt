package com.dayvault.ui

import com.dayvault.domain.SecretKind
import com.dayvault.repository.SecretView
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedContentDisplayBehaviorTest {
    @Test
    fun imageSecretCanOpenImageViewer() {
        val secret = secretView(kind = SecretKind.IMAGE, mimeType = "image/png")

        val action = savedContentAction(secret)

        assertEquals(SavedContentAction.OPEN_IMAGE_VIEWER, action)
    }

    @Test
    fun imageMimeTypeCanOpenImageViewerEvenWhenKindIsFile() {
        val secret = secretView(kind = SecretKind.FILE, mimeType = "image/jpeg")

        val action = savedContentAction(secret)

        assertEquals(SavedContentAction.OPEN_IMAGE_VIEWER, action)
    }

    @Test
    fun nonImageSecretDoesNotOpenImageViewer() {
        val secret = secretView(kind = SecretKind.FILE, mimeType = "application/pdf")

        val action = savedContentAction(secret)

        assertEquals(SavedContentAction.NONE, action)
    }

    private fun secretView(kind: SecretKind, mimeType: String): SecretView =
        SecretView(
            id = "secret-1",
            kind = kind,
            name = "secret",
            mimeType = mimeType,
            size = 3,
            updatedAt = 1_776_000_000_000,
            bytes = byteArrayOf(1, 2, 3)
        )
}
