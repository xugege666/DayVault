package com.dayvault.ui

internal enum class RecordDetailMode {
    VIEW,
    EDIT
}

internal fun initialRecordDetailMode(recordId: String?): RecordDetailMode =
    if (recordId == null) RecordDetailMode.EDIT else RecordDetailMode.VIEW
