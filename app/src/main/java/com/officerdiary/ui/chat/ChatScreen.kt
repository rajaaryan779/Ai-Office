package com.officerdiary.ui.chat

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.officerdiary.R
import com.officerdiary.ai.ContextBuilder
import com.officerdiary.ai.GrSource
import com.officerdiary.ai.NemotronRepository
import com.officerdiary.ai.NemotronResult
import com.officerdiary.data.Book
import com.officerdiary.bookmarks.Bookmark
import com.officerdiary.bookmarks.BookmarkRepository
import com.officerdiary.bookmarks.BookmarkType
import com.officerdiary.data.GrRepository
import com.officerdiary.data.GrTextRepository
import com.officerdiary.data.RemoteGr
import com.officerdiary.util.PdfDownloader
import com.officerdiary.util.PdfOpener
import kotlinx.coroutines.launch

private sealed class ChatItem {
    abstract val id: Long
    data class UserMessage(override val id: Long, val text: String) : ChatItem()
    data class AssistantMessage(
        override val id: Long,
        val text: String,
        val citations: List<RemoteGr>,
        val bookCitations: List<Book>,
    ) : ChatItem()
    data class Pending(override val id: Long) : ChatItem()
    data class Error(override val id: Long, val text: String) : ChatItem()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<ChatItem>() }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    var nextId by remember { mutableStateOf(1L) }
    val savedFlow = remember { BookmarkRepository.flow(context) }
    val saved by savedFlow.collectAsState(initial = emptyList())
    val savedIds = remember(saved) { saved.map { it.id }.toSet() }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Warm the app-wide GR index in the background so the first question is fast.
    LaunchedEffect(Unit) {
        GrRepository.getAllGrs(context)
    }

    fun send() {
        val q = input.trim()
        if (q.isEmpty()) return
        input = ""
        messages += ChatItem.UserMessage(nextId++, q)
        val pendingId = nextId++
        messages += ChatItem.Pending(pendingId)
        scope.launch {
            val allGrs = GrRepository.getAllGrs(context)
            val grHits = ContextBuilder.pickTopGrs(allGrs, q, maxGrs = 15)

            // Pull the ACTUAL text of the strongest candidates, best-scoring first.
            val fetched = grHits
                .filter { it.entry.gr.hasText }
                .take(5)
                .mapNotNull { hit -> GrTextRepository.fetch(hit.entry.gr)?.let { GrSource(hit, it) } }

            // A specific question resolves to one GR: read inside it and answer from it alone.
            // Only when the top scores are too close do several GRs stay in the context.
            val focus = ContextBuilder.focusSources(fetched)

            val snippet: String
            val citedGrs: List<RemoteGr>
            val citedBooks: List<Book>
            if (focus.isNotEmpty()) {
                snippet = ContextBuilder.buildGrTextSnippet(focus)
                // Cite exactly the GR(s) the answer came from — not merely the top-scoring names.
                citedGrs = focus.map { it.gr }.distinctBy { it.storagePath }
                citedBooks = emptyList()
            } else {
                // No GR text to read. Fall back to the topic/GR map so the reply can point at the
                // right GR to open, rather than inventing an answer without a source.
                val topicNames = GrRepository.getCachedTopics().map { it.labelMr }
                val hits = ContextBuilder.pickTopHits(context, q)
                val bookHits = ContextBuilder.pickTopBooks(context, q)
                snippet = ContextBuilder.buildContextSnippet(hits, bookHits, grHits, topicNames)
                citedGrs = grHits.map { it.entry.gr }.distinctBy { it.storagePath }.take(3)
                citedBooks = bookHits.map { it.book }.take(2)
            }

            val result = NemotronRepository.ask(q, snippet)
            val idx = messages.indexOfFirst { it.id == pendingId }
            if (idx >= 0) {
                messages[idx] = when (result) {
                    is NemotronResult.Success -> ChatItem.AssistantMessage(
                        id = pendingId,
                        text = result.text,
                        citations = citedGrs,
                        bookCitations = citedBooks,
                    )
                    is NemotronResult.Failure -> ChatItem.Error(pendingId, result.messageMr)
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.chat_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 4.dp,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(stringResource(R.string.chat_input_placeholder)) },
                        shape = RoundedCornerShape(24.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { send() }),
                        maxLines = 4,
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        modifier = Modifier.size(48.dp).clickable { send() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        if (messages.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                EmptyChatHint()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                state = listState,
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(messages, key = { it.id }) { msg ->
                    when (msg) {
                        is ChatItem.UserMessage -> UserBubble(msg.text)
                        is ChatItem.AssistantMessage -> {
                            val bookmarkId = "chat:${msg.id}"
                            AssistantBubble(
                                text = msg.text,
                                citations = msg.citations,
                                bookCitations = msg.bookCitations,
                                saved = bookmarkId in savedIds,
                                onBookClick = { book ->
                                    try {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(book.url))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    } catch (_: Throwable) {
                                        Toast.makeText(context,
                                            context.getString(R.string.pdf_open_failed),
                                            Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onPdfClick = { gr ->
                                    scope.launch {
                                        val cached = PdfDownloader.cacheFile(context, gr.storagePath)
                                        val file = if (cached.exists() && cached.length() > 0) cached
                                            else PdfDownloader.download(context, gr.storagePath, gr.downloadUrl)
                                        if (file != null) {
                                            PdfOpener.openFile(context, file)
                                        } else {
                                            Toast.makeText(context,
                                                context.getString(R.string.pdf_open_failed),
                                                Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onStarClick = {
                                    scope.launch {
                                        if (bookmarkId in savedIds) {
                                            BookmarkRepository.remove(context, bookmarkId)
                                        } else {
                                            BookmarkRepository.add(context, Bookmark(
                                                id = bookmarkId,
                                                type = BookmarkType.CHAT,
                                                title = msg.text.lineSequence().firstOrNull().orEmpty().take(80),
                                                subtitle = "AI सहाय्यक",
                                                body = msg.text,
                                            ))
                                        }
                                    }
                                },
                            )
                        }
                        is ChatItem.Pending -> PendingBubble()
                        is ChatItem.Error -> ErrorBubble(msg.text)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyChatHint() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            Icons.Filled.SmartToy,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.chat_empty_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.chat_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
    }
}

@Composable
private fun UserBubble(text: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Surface(
            shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth(0.85f),
        ) {
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun AssistantBubble(
    text: String,
    citations: List<RemoteGr>,
    bookCitations: List<Book>,
    saved: Boolean,
    onPdfClick: (RemoteGr) -> Unit,
    onBookClick: (Book) -> Unit,
    onStarClick: () -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.SmartToy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.chat_assistant_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onStarClick,
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(
                            imageVector = if (saved) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (citations.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            Text(
                                text = stringResource(R.string.chat_sources_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(4.dp))
                            citations.forEach { gr ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable { onPdfClick(gr) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Filled.PictureAsPdf,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = gr.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
                if (bookCitations.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(8.dp)) {
                            Text(
                                text = stringResource(R.string.chat_book_sources_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(Modifier.height(4.dp))
                            bookCitations.forEach { book ->
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .clickable { onBookClick(book) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = book.titleMr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingBubble() {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.chat_thinking),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun ErrorBubble(text: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
}

