package com.dayvault.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordDetailModeTest {
    @Test
    fun existingRecordOpensInViewMode() {
        assertEquals(RecordDetailMode.VIEW, initialRecordDetailMode("record-1"))
    }

    @Test
    fun newRecordOpensInEditMode() {
        assertEquals(RecordDetailMode.EDIT, initialRecordDetailMode(null))
    }
}
