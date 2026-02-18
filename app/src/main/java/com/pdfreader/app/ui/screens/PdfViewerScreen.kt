package com.pdfreader.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pdfreader.app.data.model.Bookmark as BookmarkModel
import com.pdfreader.app.ui.components.BookmarkDialog
import com.pdfreader.app.ui.components.FileInfoDialog
import com.pdfreader.app.ui.components.GoToPageDialog
import com.pdfreader.app.ui.components.PdfPageView
import com.pdfreader.app.ui.viewmodel.PdfViewerState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun PdfViewerScreen(
    state: PdfViewerState,
    bookmarks: List<BookmarkModel>,
    isHorizontalScroll: Boolean,
    onBack: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onToggleControls: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onShowPageSlider: (Boolean) -> Unit,
    onShowBookmarkDialog: (Boolean) -> Unit,
    onShowInfoDialog: (Boolean) -> Unit,
    onShowGoToPageDialog: (Boolean) -> Unit,
    onAddBookmark: (String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onGoToPage: (Int) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val isCurrentPageBookmarked = bookmarks.any {
        it.documentUri == state.documentUri && it.pageNumber == state.currentPage
    }

    LaunchedEffect(state.currentPage) {
        listState.animateScrollToItem(state.currentPage)
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { page ->
                onPageChanged(page)
            }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (state.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Loading PDF...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { onToggleControls() }
                        )
                    }
            ) {
                if (isHorizontalScroll) {
                    LazyRow(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = state.zoomLevel
                                scaleY = state.zoomLevel
                            }
                    ) {
                        items(state.pageCount) { pageIndex ->
                            PdfPageView(
                                pageIndex = pageIndex,
                                bitmap = state.pageBitmaps[pageIndex],
                                modifier = Modifier.fillParentMaxWidth()
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = state.zoomLevel
                                scaleY = state.zoomLevel
                            }
                    ) {
                        items(state.pageCount) { pageIndex ->
                            PdfPageView(
                                pageIndex = pageIndex,
                                bitmap = state.pageBitmaps[pageIndex]
                            )
                        }
                    }
                }
            }
        }

        // Top bar overlay
        AnimatedVisibility(
            visible = state.showControls,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut()
        ) {
            TopBar(
                title = state.documentName,
                onBack = onBack,
                onBookmark = {
                    if (isCurrentPageBookmarked) {
                        val bookmarkId = "${state.documentUri}-${state.currentPage}"
                        onRemoveBookmark(bookmarkId)
                        scope.launch {
                            snackbarHostState.showSnackbar("Bookmark removed")
                        }
                    } else {
                        onShowBookmarkDialog(true)
                    }
                },
                isBookmarked = isCurrentPageBookmarked,
                onInfo = { onShowInfoDialog(true) }
            )
        }

        // Bottom bar overlay (only when document has pages)
        AnimatedVisibility(
            visible = state.showControls && state.pageCount > 0,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            BottomBar(
                currentPage = state.currentPage,
                pageCount = state.pageCount,
                zoomLevel = state.zoomLevel,
                showPageSlider = state.showPageSlider,
                onPageSliderToggle = { onShowPageSlider(!state.showPageSlider) },
                onPageSliderChange = { onGoToPage(it) },
                onZoomIn = onZoomIn,
                onZoomOut = onZoomOut,
                onGoToPage = { onShowGoToPageDialog(true) }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp)
        )

        // Dialogs
        if (state.showBookmarkDialog) {
            BookmarkDialog(
                currentPage = state.currentPage,
                onAddBookmark = onAddBookmark,
                onDismiss = { onShowBookmarkDialog(false) }
            )
        }

        if (state.showInfoDialog) {
            FileInfoDialog(
                fileName = state.documentName,
                fileSize = state.fileSize,
                pageCount = state.pageCount,
                currentPage = state.currentPage,
                onDismiss = { onShowInfoDialog(false) }
            )
        }

        if (state.showGoToPageDialog) {
            GoToPageDialog(
                currentPage = state.currentPage,
                pageCount = state.pageCount,
                onGoToPage = onGoToPage,
                onDismiss = { onShowGoToPageDialog(false) }
            )
        }
    }
}

@Composable
private fun TopBar(
    title: String,
    onBack: () -> Unit,
    onBookmark: () -> Unit,
    isBookmarked: Boolean,
    onInfo: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            )
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        IconButton(onClick = onBookmark) {
            Icon(
                if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                contentDescription = "Bookmark",
                tint = if (isBookmarked) MaterialTheme.colorScheme.primary
                       else MaterialTheme.colorScheme.onSurface
            )
        }

        IconButton(onClick = onInfo) {
            Icon(
                Icons.Default.Info,
                contentDescription = "Info",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun BottomBar(
    currentPage: Int,
    pageCount: Int,
    zoomLevel: Float,
    showPageSlider: Boolean,
    onPageSliderToggle: () -> Unit,
    onPageSliderChange: (Int) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onGoToPage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Page slider
        AnimatedVisibility(visible = showPageSlider && pageCount > 1) {
            Column(
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                val safePageCount = pageCount.coerceAtLeast(1)
                Slider(
                    value = (currentPage + 1).toFloat().coerceIn(1f, safePageCount.toFloat()),
                    onValueChange = { onPageSliderChange(it.toInt()) },
                    valueRange = 1f..safePageCount.toFloat(),
                    steps = (safePageCount - 2).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Page indicator
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f))
                    .clickable(onClick = onPageSliderToggle)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${currentPage + 1} / $pageCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            // Zoom controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onZoomOut,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.ZoomOut,
                        contentDescription = "Zoom out",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "${(zoomLevel * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                IconButton(
                    onClick = onZoomIn,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        Icons.Default.ZoomIn,
                        contentDescription = "Zoom in",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Go to page
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .clickable(onClick = onGoToPage)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.FindInPage,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Go to",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
