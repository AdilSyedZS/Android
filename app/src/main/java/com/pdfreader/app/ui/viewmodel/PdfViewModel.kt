package com.pdfreader.app.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pdfreader.app.data.model.Bookmark
import com.pdfreader.app.data.model.RecentFile
import com.pdfreader.app.data.repository.PreferencesRepository
import com.pdfreader.app.util.FileUtils
import com.pdfreader.app.util.PdfRendererHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PdfViewerState(
    val isLoading: Boolean = false,
    val isDocumentOpen: Boolean = false,
    val documentName: String = "",
    val documentUri: String = "",
    val pageCount: Int = 0,
    val currentPage: Int = 0,
    val zoomLevel: Float = 1.0f,
    val errorMessage: String? = null,
    val pageBitmaps: Map<Int, Bitmap> = emptyMap(),
    val showControls: Boolean = true,
    val showPageSlider: Boolean = false,
    val showBookmarkDialog: Boolean = false,
    val showInfoDialog: Boolean = false,
    val showGoToPageDialog: Boolean = false,
    val fileSize: Long = 0L
)

class PdfViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)
    private val pdfRenderer = PdfRendererHelper(application)

    private val _state = MutableStateFlow(PdfViewerState())
    val state: StateFlow<PdfViewerState> = _state.asStateFlow()

    val isDarkMode = prefsRepo.isDarkMode.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )

    val isHorizontalScroll = prefsRepo.isHorizontalScroll.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), false
    )

    val recentFiles = prefsRepo.recentFiles.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val bookmarks = prefsRepo.bookmarks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun openDocument(uri: Uri) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)

            val context = getApplication<Application>()

            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}

            val result = pdfRenderer.openDocument(uri)

            result.fold(
                onSuccess = { pageCount ->
                    val name = FileUtils.getFileName(context, uri)
                    val size = FileUtils.getFileSize(context, uri)

                    _state.value = _state.value.copy(
                        isLoading = false,
                        isDocumentOpen = true,
                        documentName = name,
                        documentUri = uri.toString(),
                        pageCount = pageCount,
                        currentPage = 0,
                        zoomLevel = 1.0f,
                        fileSize = size,
                        pageBitmaps = emptyMap()
                    )

                    prefsRepo.addRecentFile(
                        RecentFile(
                            uri = uri.toString(),
                            name = name,
                            size = size,
                            pageCount = pageCount
                        )
                    )

                    loadVisiblePages(0)
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        errorMessage = "Failed to open PDF: ${error.message}"
                    )
                }
            )
        }
    }

    fun loadVisiblePages(centerPage: Int) {
        viewModelScope.launch {
            val currentState = _state.value
            if (!currentState.isDocumentOpen) return@launch

            val startPage = (centerPage - 2).coerceAtLeast(0)
            val endPage = (centerPage + 2).coerceAtMost(currentState.pageCount - 1)

            val screenWidth = getApplication<Application>().resources.displayMetrics.widthPixels
            val renderWidth = (screenWidth * currentState.zoomLevel).toInt()

            val newBitmaps = currentState.pageBitmaps.toMutableMap()

            for (page in startPage..endPage) {
                if (newBitmaps[page] == null) {
                    val bitmap = pdfRenderer.renderPage(page, renderWidth)
                    if (bitmap != null) {
                        newBitmaps[page] = bitmap
                    }
                }
            }

            val keysToRemove = newBitmaps.keys.filter { it < startPage - 3 || it > endPage + 3 }
            keysToRemove.forEach { newBitmaps.remove(it) }

            _state.value = _state.value.copy(pageBitmaps = newBitmaps)
        }
    }

    fun setCurrentPage(page: Int) {
        val currentState = _state.value
        if (page in 0 until currentState.pageCount) {
            _state.value = currentState.copy(currentPage = page)
            loadVisiblePages(page)
        }
    }

    fun goToPage(page: Int) {
        setCurrentPage((page - 1).coerceIn(0, _state.value.pageCount - 1))
    }

    fun nextPage() {
        setCurrentPage(_state.value.currentPage + 1)
    }

    fun previousPage() {
        setCurrentPage(_state.value.currentPage - 1)
    }

    fun setZoomLevel(zoom: Float) {
        val newZoom = zoom.coerceIn(0.5f, 5.0f)
        _state.value = _state.value.copy(zoomLevel = newZoom)
        pdfRenderer.clearCache()
        _state.value = _state.value.copy(pageBitmaps = emptyMap())
        loadVisiblePages(_state.value.currentPage)
    }

    fun zoomIn() {
        setZoomLevel(_state.value.zoomLevel + 0.25f)
    }

    fun zoomOut() {
        setZoomLevel(_state.value.zoomLevel - 0.25f)
    }

    fun toggleControls() {
        _state.value = _state.value.copy(showControls = !_state.value.showControls)
    }

    fun showPageSlider(show: Boolean) {
        _state.value = _state.value.copy(showPageSlider = show)
    }

    fun showBookmarkDialog(show: Boolean) {
        _state.value = _state.value.copy(showBookmarkDialog = show)
    }

    fun showInfoDialog(show: Boolean) {
        _state.value = _state.value.copy(showInfoDialog = show)
    }

    fun showGoToPageDialog(show: Boolean) {
        _state.value = _state.value.copy(showGoToPageDialog = show)
    }

    fun addBookmark(label: String = "") {
        viewModelScope.launch {
            val currentState = _state.value
            if (!currentState.isDocumentOpen) return@launch

            val bookmark = Bookmark(
                documentUri = currentState.documentUri,
                documentName = currentState.documentName,
                pageNumber = currentState.currentPage,
                label = label.ifEmpty { "Page ${currentState.currentPage + 1}" }
            )
            prefsRepo.addBookmark(bookmark)
        }
    }

    fun removeBookmark(bookmarkId: String) {
        viewModelScope.launch {
            prefsRepo.removeBookmark(bookmarkId)
        }
    }

    fun removeRecentFile(uri: String) {
        viewModelScope.launch {
            prefsRepo.removeRecentFile(uri)
        }
    }

    fun clearRecentFiles() {
        viewModelScope.launch {
            prefsRepo.clearRecentFiles()
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch {
            prefsRepo.setDarkMode(!isDarkMode.value)
        }
    }

    fun toggleScrollOrientation() {
        viewModelScope.launch {
            prefsRepo.setHorizontalScroll(!isHorizontalScroll.value)
        }
    }

    fun closeDocument() {
        pdfRenderer.close()
        _state.value = PdfViewerState()
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    override fun onCleared() {
        super.onCleared()
        pdfRenderer.close()
    }
}
