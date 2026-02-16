package com.pdfreader.app.data.model

data class RecentFile(
    val uri: String,
    val name: String,
    val size: Long,
    val pageCount: Int,
    val lastOpenedTimestamp: Long = System.currentTimeMillis(),
    val lastPage: Int = 0,
    val thumbnailPath: String? = null
)
