package com.dayvault.ui

import com.dayvault.domain.SecretKind
import com.dayvault.repository.SecretView

internal enum class SavedContentAction {
    NONE,
    OPEN_IMAGE_VIEWER
}

internal fun savedContentAction(secret: SecretView): SavedContentAction =
    if (secret.kind == SecretKind.IMAGE || secret.mimeType.startsWith("image/")) {
        SavedContentAction.OPEN_IMAGE_VIEWER
    } else {
        SavedContentAction.NONE
    }
