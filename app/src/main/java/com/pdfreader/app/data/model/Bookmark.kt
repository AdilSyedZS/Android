package com.pdfreader.app.data.model

data class Bookmark(
    val documentUri: String,
    val documentName: String,
    val pageNumber: Int,
    val label: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    val id: String get() = "$documentUri-$pageNumber"
}
