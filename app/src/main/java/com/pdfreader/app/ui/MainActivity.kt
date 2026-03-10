package com.pdfreader.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.pdfreader.app.ui.screens.HomeScreen
import com.pdfreader.app.ui.screens.PdfViewerScreen
import com.pdfreader.app.ui.theme.PDFReaderTheme
import com.pdfreader.app.ui.viewmodel.PdfViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PdfViewModel by viewModels()

    private val openDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { viewModel.openDocument(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            enableEdgeToEdge()
        } catch (_: Exception) {
            // Fallback: some OEM devices don't support enableEdgeToEdge properly
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (viewModel.state.value.isDocumentOpen) {
                    viewModel.closeDocument()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        handleIntent(intent)

        setContent {
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            val isHorizontalScroll by viewModel.isHorizontalScroll.collectAsState()
            val state by viewModel.state.collectAsState()
            val recentFiles by viewModel.recentFiles.collectAsState()
            val bookmarks by viewModel.bookmarks.collectAsState()

            PDFReaderTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (state.isDocumentOpen || state.isLoading) {
                        PdfViewerScreen(
                            state = state,
                            bookmarks = bookmarks,
                            isHorizontalScroll = isHorizontalScroll,
                            onBack = { viewModel.closeDocument() },
                            onPageChanged = { viewModel.setCurrentPage(it) },
                            onToggleControls = { viewModel.toggleControls() },
                            onZoomIn = { viewModel.zoomIn() },
                            onZoomOut = { viewModel.zoomOut() },
                            onShowPageSlider = { viewModel.showPageSlider(it) },
                            onShowBookmarkDialog = { viewModel.showBookmarkDialog(it) },
                            onShowInfoDialog = { viewModel.showInfoDialog(it) },
                            onShowGoToPageDialog = { viewModel.showGoToPageDialog(it) },
                            onAddBookmark = { label ->
                                viewModel.addBookmark(label)
                            },
                            onRemoveBookmark = { viewModel.removeBookmark(it) },
                            onGoToPage = { viewModel.goToPage(it) }
                        )
                    } else {
                        HomeScreen(
                            recentFiles = recentFiles,
                            bookmarks = bookmarks,
                            isDarkMode = isDarkMode,
                            onOpenFilePicker = { openPdfPicker() },
                            onOpenRecentFile = { uri ->
                                viewModel.openDocument(Uri.parse(uri))
                            },
                            onRemoveRecentFile = { viewModel.removeRecentFile(it) },
                            onClearRecentFiles = { viewModel.clearRecentFiles() },
                            onBookmarkClick = { bookmark ->
                                viewModel.openDocument(Uri.parse(bookmark.documentUri))
                            },
                            onRemoveBookmark = { viewModel.removeBookmark(it) },
                            onToggleDarkMode = { viewModel.toggleDarkMode() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) {
            intent.data?.let { uri ->
                viewModel.openDocument(uri)
            }
        }
    }

    private fun openPdfPicker() {
        openDocumentLauncher.launch(arrayOf("application/pdf"))
    }
}
