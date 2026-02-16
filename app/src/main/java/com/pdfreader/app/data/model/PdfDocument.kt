package com.pdfreader.app.data.model

import android.net.Uri

data class PdfDocument(
    val uri: Uri,
    val name: String,
    val size: Long = 0L,
    val pageCount: Int = 0,
    val lastOpenedTimestamp: Long = System.currentTimeMillis(),
    val lastPage: Int = 0
)
