package com.officerdiary.ui.chat

import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.ai.ContextBuilder
import com.officerdiary.ai.Crag
import com.officerdiary.ai.GrSource
import com.officerdiary.ai.NemotronRepository
import com.officerdiary.ai.NemotronResult
import com.officerdiary.bookmarks.Bookmark
import com.officerdiary.bookmarks.BookmarkRepository
import com.officerdiary.bookmarks.BookmarkType
import com.officerdiary.data.ArchiveGrRepository
import com.officerdiary.data.GrDirectoryRepository
import com.officerdiary.data.GrRepository
import com.officerdiary.data.GrScope
import com.officerdiary.data.GrTextRepository
import com.officerdiary.data.RemoteGr
import com.officerdiary.tools.GovDocType
import com.officerdiary.util.PdfDownloader
import com.officerdiary.util.PdfOpener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed class ChatItem {
    abstract val id: Long
    data class UserMessage(override val id: Long, val text: String) : ChatItem()
    data class AssistantMessage(
        override val id: Long,
        val text: String,
        val citations: List<RemoteGr>,
    ) : ChatItem()
    data class Pending(override val id: Long) : ChatItem()
    data class Error(override val id: Long, val text: String) : ChatItem()
}

/** One administrative department in the assistant's picker: name, GR count, current scope. */
@Composable
private fun DeptRow(nameMr: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                             else MaterialTheme.colorScheme.surface,
        ),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.AutoMirrored.Filled.MenuBook,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = nameMr,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.grdir_dept_count, count),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messages = remember { mutableStateListOf<ChatItem>() }
    var input by remember { mutableStateOf("") }
    // बोलून लिहा — प्रणालीचे वाणी-ओळख ॲप वापरते, त्यामुळे RECORD_AUDIO परवानगीची गरज नाही.
    // ओळखलेला मजकूर टाइप-पट्टीत जोडला जातो; पाठवायचे की नाही हे वापरकर्ता ठरवतो.
    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val spoken = result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            ?.firstOrNull()
            .orEmpty()
        if (spoken.isNotBlank()) {
            input = if (input.isBlank()) spoken else "$input $spoken"
        }
    }
    // Department the assistant is restricted to (chosen from the directory), and the
    // departments themselves — shown as the empty-state picker.
    var scopeDept by remember { mutableStateOf(GrScope.dept) }
    /*
     * gr/departments.tsv वाचणे ही डिस्क-कृती आहे; ती composition मध्ये (मुख्य थ्रेडवर)
     * केल्याने पडदा उघडताना UI थांबत होता. आता ती IO थ्रेडवर होते.
     */
    var departments by remember { mutableStateOf<List<com.officerdiary.data.GrDept>>(emptyList()) }
    LaunchedEffect(Unit) {
        departments = withContext(Dispatchers.IO) { GrDirectoryRepository.departments(context) }
    }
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
          /*
           * संपूर्ण उत्तर-प्रक्रिया try मध्ये.
           *
           * संदर्भ जुळवताना (ContextBuilder → PayReckonerRepository / TopicRepository)
           * बंडल केलेली JSON वाचली जाते. ती वाचता आली नाही किंवा तिचा आकार बिघडला
           * असेल तर अपवाद येथून बाहेर पडत असे आणि "उत्तर तयार होत आहे" हे वर्तुळ
           * कायमचे फिरत राही — वापरकर्त्याला ॲप पुन्हा सुरू करण्याशिवाय मार्ग नव्हता.
           * आता अशा वेळी स्पष्ट त्रुटी-संदेश दिसतो.
           */
          try {
            val allGrs = GrRepository.getAllGrs(context)
            val grHits = ContextBuilder.pickTopGrs(allGrs, q, maxGrs = 15)

            // Pull the ACTUAL text of the strongest candidates, best-scoring first.
            //
            // Fetched CONCURRENTLY. Sequentially these five sidecar downloads stacked their
            // round-trips one behind the other, so the assistant sat idle for seconds before
            // it even began composing — the "GR घेण्यास वेळ लागतो" complaint. In parallel the
            // wait is one round-trip, not five. Order is preserved by awaitAll.
            val fetched = coroutineScope {
                grHits
                    .filter { it.entry.gr.hasText }
                    .take(5)
                    .map { hit ->
                        async { GrTextRepository.fetch(hit.entry.gr)?.let { GrSource(hit, it) } }
                    }
                    .awaitAll()
                    .filterNotNull()
            }

            // A specific question resolves to one GR: read inside it and answer from it alone.
            // Only when the top scores are too close do several GRs stay in the context.
            val focus = ContextBuilder.focusSources(fetched)

            // ॲपमधील नियम-मजकूर (म.ना.से. (रजा) नियम १९८१ + वित्तीय अधिकार) — GR संग्रहाव्यतिरिक्त —
            // अधिक विभागनिहाय वेतन माहिती व वेतन निश्चिती नियम (RPS-2019 reckoner). Non-empty only
            // for matching / pay / fixation questions.
            // buildDataContext pay_reckoner.json (≈२७८ KB) वाचून ~६,०४५ नोंदी उभ्या
            // करते. हे मुख्य धाग्यावर होत असल्याने पहिल्या वेतनविषयक प्रश्नाला ॲप
            // काही क्षण गोठत असे. म्हणून IO धाग्यावर.
            val dataCtx = withContext(Dispatchers.IO) {
                ContextBuilder.buildInAppRulesSnippet(q) +
                    ContextBuilder.buildDataContext(context, q)
            }

            val snippet: String
            val citedGrs: List<RemoteGr>
            // Set when the answer came from the full online corpus rather than the curated
            // set — that document has no in-app PDF, so it is cited as a link under the answer.
            var wideSource: ArchiveGrRepository.ArchiveGr? = null
            // What that document actually is: शासन निर्णय / परिपत्रक / अधिसूचना / आदेश.
            var wideKind: String? = null
            if (dataCtx.isNotEmpty()) {
                // Pay / post / fixation question — answer from the official RPS-2019 pay data
                // and rules, with any focused GR text as a supplementary source.
                // Attach GR text only when ONE GR clearly dominates (a specifically-named GR),
                // so a generic pay query answers from the pay table + rules without GR noise.
                val supportingGr = if (focus.size == 1) focus else emptyList()
                snippet = buildString {
                    append(dataCtx)
                    if (supportingGr.isNotEmpty()) {
                        append("\n════ संबंधित शासन निर्णय (GR) मजकूर — पूरक स्रोत ════\n")
                        supportingGr.forEach { s ->
                            append("【GR: ").append(s.nameMr).append("】\n")
                            append(s.text.take(20_000)).append('\n')
                        }
                    }
                }
                citedGrs = supportingGr.map { it.grWithMarathiName() }.distinctBy { it.storagePath }
            } else if (focus.isNotEmpty()) {
                snippet = ContextBuilder.buildGrTextSnippet(focus)
                // Cite exactly the GR(s) the answer came from — not merely the top-scoring names.
                // Named in Marathi from each GR's own विषय, since some stored names are English.
                citedGrs = focus.map { it.grWithMarathiName() }.distinctBy { it.storagePath }
            } else {
                // Nothing readable in the curated set — widen to the FULL official corpus
                // (~१,६९,००० शा.नि. of every department) and read the best-matching GR's own
                // Marathi text, so the answer is still grounded in a real शासन निर्णय.
                // With a department chosen, match against just that department's bundled
                // titles (a few thousand, on-device) instead of querying the whole corpus
                // online — a far smaller haystack, so a far better match.
                val picked = scopeDept
                val candidates = if (picked != null) {
                    val terms = ArchiveGrRepository.englishTerms(q)
                    val items = withContext(Dispatchers.IO) {
                        GrDirectoryRepository.items(context, picked)
                    }
                    GrDirectoryRepository.rank(items, terms, max = 4).map { item ->
                        ArchiveGrRepository.ArchiveGr(item.code, item.title, picked.nameMr)
                    }
                } else {
                    // No department chosen: search every department's bundled titles on-device
                    // rather than relying on archive.org's search endpoint.
                    val terms = ArchiveGrRepository.englishTerms(q)
                    withContext(Dispatchers.IO) {
                        GrDirectoryRepository.rankAll(context, terms, max = 4)
                    }.map { item ->
                        ArchiveGrRepository.ArchiveGr(item.code, item.title, "")
                    }
                }

                // Corrective RAG: candidates were ranked on their ENGLISH titles, so read each
                // one and grade it on its Marathi body — the same language as the question —
                // before trusting it. Answering from a GR that merely looked right by title is
                // what produced the wrong-document answers this replaces. Nothing passing the
                // grade means we decline below rather than invent an answer.
                var wide: Pair<ArchiveGrRepository.ArchiveGr, String>? = null
                var wideKindLocal: String? = null
                var best: Triple<ArchiveGrRepository.ArchiveGr, String, Double>? = null
                for (c in candidates) {
                    val full = ArchiveGrRepository.fetchText(c) ?: continue
                    val s = Crag.score(q, full, c.titleEn)
                    val b = best
                    if (b == null || s > b.third) best = Triple(c, full, s)
                    // Clearly the right document — no reason to pay for more round-trips.
                    if (Crag.verdictOf(s) == Crag.Verdict.RELEVANT) break
                }
                // Take the best-scoring GR rather than merely the first tolerable one: the
                // candidates were ordered by English title, which is the weaker signal, so the
                // strongest body match may well sit second or third in that order.
                best?.let { (c, full, s) ->
                    if (Crag.verdictOf(s) != Crag.Verdict.IRRELEVANT) {
                        // Send only the passages bearing on the question, not the whole GR.
                        wide = c to Crag.refine(q, full)
                        // Name it by what it declares itself to be (GR / परिपत्रक / अधिसूचना).
                        wideKindLocal = GovDocType.of(full)
                    }
                }
                wideKind = wideKindLocal
                if (wide != null) {
                    val (gr, wideText) = wide
                    wideSource = gr
                    snippet = ContextBuilder.buildArchiveGrSnippet(
                        dateMr = gr.dateMr,
                        text = wideText,
                    )
                    citedGrs = emptyList()
                } else {
                    // Still no GR text to read. Fall back to the topic/GR map so the reply can
                    // point at the right GR to open, rather than inventing an answer.
                    val topicNames = GrRepository.getCachedTopics().map { it.labelMr }
                    val hits = ContextBuilder.pickTopHits(context, q)
                    snippet = ContextBuilder.buildContextSnippet(hits, grHits, topicNames)
                    citedGrs = grHits.map { it.entry.gr }.distinctBy { it.storagePath }.take(3)
                }
            }

            val result = NemotronRepository.ask(q, snippet)
            val idx = messages.indexOfFirst { it.id == pendingId }
            if (idx >= 0) {
                messages[idx] = when (result) {
                    is NemotronResult.Success -> ChatItem.AssistantMessage(
                        id = pendingId,
                        // A corpus-sourced GR has no in-app PDF, so its link goes under the answer.
                        text = wideSource?.let { src ->
                            buildString {
                                append(result.text)
                                append("\n\n🔗 संदर्भ ").append(wideKind ?: GovDocType.GENERIC)
                                if (src.dateMr.isNotBlank()) append(" (").append(src.dateMr).append(")")
                                append(":\n").append(src.pdfUrl)
                            }
                        } ?: result.text,
                        citations = citedGrs,
                    )
                    is NemotronResult.Failure -> ChatItem.Error(pendingId, result.messageMr)
                }
            }
          } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            val idx = messages.indexOfFirst { it.id == pendingId }
            if (idx >= 0) {
                messages[idx] = ChatItem.Error(
                    pendingId,
                    "उत्तर तयार करताना अडचण आली. कृपया पुन्हा प्रयत्न करा.",
                )
            }
          }
        }
    }

    // "AI ला विचारा" tapped in the GR directory — answer from that one GR's own Marathi text.
    LaunchedEffect(Unit) {
        val item = GrScope.consumeAsk() ?: return@LaunchedEffect
        /*
         * item.title हे संग्रहाच्या इंग्रजी अनुक्रमणिकेतील शीर्षक आहे — ते इथे दाखवले तर
         * पडद्यावर शासन निर्णयाचे नाव इंग्रजीत दिसते. म्हणून सुरुवातीला फक्त दिनांक दाखवला
         * जातो आणि मजकूर उतरल्यावर तोच संदेश त्या दस्तऐवजाच्या स्वतःच्या मराठी विषयाने
         * बदलला जातो.
         */
        val askId = nextId++
        messages += ChatItem.UserMessage(askId, item.dateMr.ifBlank { GovDocType.GENERIC })
        val pendingId = nextId++
        messages += ChatItem.Pending(pendingId)
        val text = ArchiveGrRepository.readByCode(item.code)

        messages.indexOfFirst { it.id == askId }.takeIf { it >= 0 }?.let { at ->
            messages[at] = ChatItem.UserMessage(askId, GovDocType.marathiLabel(text, item.dateMr))
        }

        val result = if (text.isNullOrBlank()) {
            NemotronResult.Failure(context.getString(R.string.grdir_text_failed))
        } else {
            NemotronRepository.ask(
                context.getString(R.string.chat_ask_about_gr),
                ContextBuilder.buildArchiveGrSnippet(dateMr = item.dateMr, text = text),
            )
        }
        val idx = messages.indexOfFirst { it.id == pendingId }
        if (idx >= 0) {
            messages[idx] = when (result) {
                is NemotronResult.Success -> ChatItem.AssistantMessage(
                    id = pendingId,
                    text = result.text + "\n\n🔗 " + (GovDocType.of(text) ?: GovDocType.GENERIC) +
                        " (" + item.dateMr + "):\n" + item.pdfUrl,
                    citations = emptyList(),
                )
                is NemotronResult.Failure -> ChatItem.Error(pendingId, result.messageMr)
            }
        }
    }

    /*
     * पडद्यावर रिकाम्या जागी टॅप केल्यास कीबोर्ड खाली जातो.
     * indication = null — अन्यथा पूर्ण पडद्यावर ripple उमटते.
     */
    val focusManager = LocalFocusManager.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focusManager.clearFocus() },
    ) {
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
                  Column(Modifier.fillMaxWidth()) {
                    // Which department the assistant is currently restricted to, with a way out.
                    scopeDept?.let { d ->
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.chat_scope, d.nameMr),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = { GrScope.dept = null; scopeDept = null }) {
                                Text(stringResource(R.string.chat_scope_clear))
                            }
                        }
                    }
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
                            trailingIcon = {
                                // बोलून लिहा — ओळखलेला मजकूर टाइप-पट्टीत भरतो; पाठवणे वापरकर्त्याच्या हातात.
                                IconButton(onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "mr-IN")
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "बोला…")
                                    }
                                    try {
                                        voiceLauncher.launch(intent)
                                    } catch (_: Throwable) {
                                        Toast.makeText(context,
                                            "या उपकरणावर वाणी-ओळख (voice input) उपलब्ध नाही.",
                                            Toast.LENGTH_LONG).show()
                                    }
                                }) {
                                    Icon(Icons.Filled.Mic,
                                        contentDescription = "बोलून लिहा",
                                        tint = MaterialTheme.colorScheme.primary)
                                }
                            },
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
                }
            },
        ) { padding ->
            if (messages.isEmpty()) {
                // Empty state doubles as the entry point to the GR directory: pick a department
                // to browse its शासन निर्णय, and to narrow what the assistant searches.
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { EmptyChatHint() }
                    item {
                        Text(
                            text = stringResource(R.string.grdir_pick_dept),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                        )
                    }
                    itemsIndexed(departments) { i, d ->
                        DeptRow(
                            nameMr = d.nameMr,
                            count = d.count,
                            selected = d.file == scopeDept?.file,
                            onClick = {
                                GrScope.dept = d
                                scopeDept = d
                                navController.navigate("grdir/$i")
                            },
                        )
                    }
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
                                    saved = bookmarkId in savedIds,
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
    saved: Boolean,
    onPdfClick: (RemoteGr) -> Unit,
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
                /*
                 * प्रत्येक AI उत्तरासोबत अस्वीकरण — हे उत्तर वेतन/निवृत्तिवेतन/कराच्या
                 * रकमांबाबत असू शकते. संदर्भ (GR) जोडलेला असल्याने उत्तर अधिक अधिकृत
                 * वाटते; म्हणून आकडा पडताळल्याशिवाय वापरू नये असा स्पष्ट इशारा आवश्यक.
                 */
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.chat_ai_disclaimer),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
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

