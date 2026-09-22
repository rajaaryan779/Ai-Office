package com.officerdiary.ui.topics

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.bookmarks.Bookmark
import com.officerdiary.bookmarks.BookmarkRepository
import com.officerdiary.bookmarks.BookmarkType
import com.officerdiary.data.GrRepository
import com.officerdiary.data.RemoteGr
import com.officerdiary.util.PdfDownloader
import com.officerdiary.util.PdfOpener
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicDetailScreen(navController: NavController, topicId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var topicLabel by remember { mutableStateOf("") }
    var grs by remember { mutableStateOf<List<RemoteGr>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var downloadingPath by remember { mutableStateOf<String?>(null) }

    val savedFlow = remember { BookmarkRepository.flow(context) }
    val saved by savedFlow.collectAsState(initial = emptyList())
    val savedIds = remember(saved) { saved.map { it.id }.toSet() }

    LaunchedEffect(topicId) {
        topicLabel = GrRepository.findTopicById(topicId)?.labelMr
            ?: GrRepository.getTopics(context).firstOrNull { it.id == topicId }?.labelMr
            ?: topicId
        grs = GrRepository.getGrs(topicId)
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topicLabel.ifBlank { stringResource(R.string.topics_title) },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        when {
            loading -> {
                Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            grs.isEmpty() -> {
                Box(
                    Modifier.fillMaxSize().padding(padding).padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.foundation.layout.Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(Modifier.size(12.dp))
                        Text(
                            text = stringResource(R.string.topic_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = stringResource(R.string.topic_empty_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(grs, key = { it.id }) { gr ->
                        val bookmarkId = "pdf:${gr.storagePath}"
                        val isDownloading = downloadingPath == gr.storagePath
                        // Bundled PDFs ship in the APK, so they are always "on device".
                        val isCached = gr.isBundled || PdfDownloader.isCached(context, gr.storagePath)

                        GrRow(
                            gr = gr,
                            saved = bookmarkId in savedIds,
                            isDownloading = isDownloading,
                            isCached = isCached,
                            onClick = {
                                if (gr.isBundled) {
                                    // Ships inside the APK — open from assets, no download.
                                    PdfOpener.open(context, gr.assetName) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.pdf_open_failed),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                } else scope.launch {
                                    downloadingPath = gr.storagePath
                                    val cached = PdfDownloader.cacheFile(context, gr.storagePath)
                                    val file = if (cached.exists() && cached.length() > 0) {
                                        cached
                                    } else {
                                        PdfDownloader.download(context, gr.storagePath, gr.downloadUrl)
                                    }
                                    downloadingPath = null
                                    if (file != null) {
                                        PdfOpener.openFile(context, file)
                                    } else {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.pdf_open_failed),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            },
                            onStarClick = {
                                scope.launch {
                                    if (bookmarkId in savedIds) {
                                        BookmarkRepository.remove(context, bookmarkId)
                                        Toast.makeText(context,
                                            context.getString(R.string.bookmark_removed),
                                            Toast.LENGTH_SHORT).show()
                                    } else {
                                        BookmarkRepository.add(context, Bookmark(
                                            id = bookmarkId,
                                            type = BookmarkType.PDF,
                                            title = gr.name,
                                            subtitle = topicLabel,
                                            target = gr.storagePath,
                                        ))
                                        Toast.makeText(context,
                                            context.getString(R.string.bookmark_added),
                                            Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                        )
                    }
                    item {
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = "${grs.size} " + stringResource(R.string.pdf_count_suffix),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrRow(
    gr: RemoteGr,
    saved: Boolean,
    isDownloading: Boolean,
    isCached: Boolean,
    onClick: () -> Unit,
    onStarClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                isDownloading -> CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                isCached -> Icon(
                    Icons.Filled.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                else -> Icon(
                    Icons.Filled.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                Text(
                    text = gr.name,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = if (isCached) "${gr.sizeKb} KB" else "${gr.sizeKb} KB · टॅप करून उघडा",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                )
            }
            IconButton(onClick = onStarClick) {
                Icon(
                    imageVector = if (saved) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
