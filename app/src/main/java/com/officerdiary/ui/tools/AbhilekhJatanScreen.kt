package com.officerdiary.ui.tools

import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.navigation.NavController
import com.officerdiary.tools.AbhilekhJatan
import com.officerdiary.tools.AbhilekhJatan.RecordClass
import com.officerdiary.tools.AbhilekhJatan.RecordFile
import com.officerdiary.tools.AbhilekhJatan.SecurityGrade
import com.officerdiary.tools.AbhilekhJatan.Status
import com.officerdiary.util.PdfOpener
import com.officerdiary.util.XlsxExporter
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val C_OK = Color(0xFF1B5E20)
private val C_OK_BG = Color(0xFFE8F5E9)
private val C_DUE = Color(0xFF8D6E00)
private val C_DUE_BG = Color(0xFFFFF8E1)
private val C_STOP = Color(0xFFB3261E)
private val C_STOP_BG = Color(0xFFFCEAE8)
private val C_DONE = Color(0xFF4A5A42)
private val C_DONE_BG = Color(0xFFEDF3E4)

private val Context.abhilekhStore by preferencesDataStore(
    name = "abhilekh_jatan",
    // खराब झालेली संचिका (उदा. लिहिताना वीज गेल्यास) वाचताना IOException येतो
    // आणि तो कुठेही पकडला जात नव्हता. आता खराब संचिका टाकून रिकाम्याने
    // सुरुवात होते — वापरकर्त्याला फक्त ही सोय पुन्हा निवडावी लागते.
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
private val KEY_FILES = stringPreferencesKey("register")
private val KEY_OFFICE = stringPreferencesKey("office")

/**
 * अभिलेख जतन — महाराष्ट्र सार्वजनिक अभिलेख नियम, २००७.
 *
 * नोंदवहीत फायली एकदा नोंदवल्या की विहित नमुन्यांतील आकडे व याद्या [AbhilekhJatan] मधून
 * आपोआप निघतात; प्रत्येक नमुना Excel मध्ये निर्यात होतो. नोंदवही या साधनाच्या स्वतःच्या
 * DataStore मध्ये उपकरणावरच राहते.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AbhilekhJatanScreen(navController: NavController) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf("नोंदवही", "विहित नमुने", "कालदर्शिका", "नियम")

    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val files = remember { mutableStateListOf<RecordFile>() }
    var office by remember { mutableStateOf(AbhilekhJatan.Office()) }
    var loaded by remember { mutableStateOf(false) }

    /*
     * ── साठवलेली नोंदवही वाचणे ──
     *
     * वाचताना काही चुकले तर loaded = false राहत असे. खालचा साठवणारा effect
     * `if (!loaded) return` करतो, त्यामुळे पुढे नोंदवलेली प्रत्येक फाइल निमूटपणे
     * हरवत होती — पडद्यावर सर्व ठीक दिसत असूनही. म्हणून loaded आता finally मध्ये.
     */
    LaunchedEffect(Unit) {
        try {
            val stored = withContext(Dispatchers.IO) {
                val prefs = ctx.abhilekhStore.data.first()
                AbhilekhJatan.decode(prefs[KEY_FILES].orEmpty()) to
                    AbhilekhJatan.decodeOffice(prefs[KEY_OFFICE].orEmpty())
            }
            files.addAll(stored.first)
            office = stored.second
        } catch (_: Throwable) {
            // जुनी नोंदवही वाचता आली नाही; रिकाम्या नोंदवहीने सुरुवात.
        } finally {
            loaded = true
        }
    }

    // ── बदल झाल्यावर साठवणे ──
    LaunchedEffect(loaded) {
        if (!loaded) return@LaunchedEffect
        snapshotFlow { AbhilekhJatan.encode(files.toList()) to AbhilekhJatan.encodeOffice(office) }
            .collect { (f, o) ->
                withContext(Dispatchers.IO) {
                    ctx.abhilekhStore.edit { it[KEY_FILES] = f; it[KEY_OFFICE] = o }
                }
            }
    }

    fun export(name: String, sheet: String, rows: List<List<XlsxExporter.Cell>>) {
        val ok = XlsxExporter.writeAndShare(ctx, name, sheet, rows)
        if (!ok) Toast.makeText(ctx, "Excel संचिका तयार करता आली नाही", Toast.LENGTH_LONG).show()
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
                            Icon(Icons.Filled.Inventory2, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("अभिलेख जतन",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary)
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            scope.launch {
                                // PdfOpener स्वतः "pdfs/" जोडते — इथे फक्त संचिकेचे नाव.
                                // प्रत आता PdfOpener आतच IO धाग्यावर करते.
                                val ok = PdfOpener.openAsync(ctx, AbhilekhJatan.PDF_ASSET)
                                if (!ok) Toast.makeText(
                                    ctx, "मूळ अधिसूचना उघडता आली नाही", Toast.LENGTH_LONG).show()
                            }
                        }) {
                            Icon(Icons.Filled.PictureAsPdf, contentDescription = "मूळ अधिसूचना",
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
            Column(Modifier.fillMaxSize().padding(padding)) {
                ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                    tabs.forEachIndexed { i, t ->
                        Tab(selected = tab == i, onClick = { tab = i },
                            text = { Text(t, fontWeight = FontWeight.SemiBold) })
                    }
                }
                when (tab) {
                    0 -> RegisterTab(files, office, { office = it }, currentYear, ::export)
                    1 -> FormsTab(files.toList(), office, currentYear, ::export)
                    2 -> CalendarTab()
                    else -> RulesTab()
                }
            }
        }

    }
}

// ── नोंदवही ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegisterTab(
    files: MutableList<RecordFile>,
    office: AbhilekhJatan.Office,
    onOffice: (AbhilekhJatan.Office) -> Unit,
    year: Int,
    export: (String, String, List<List<XlsxExporter.Cell>>) -> Unit,
) {
    var fileNo by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var branch by remember { mutableStateOf("") }
    var cls by remember { mutableStateOf(RecordClass.C) }
    var grade by remember { mutableStateOf(SecurityGrade.NONE) }
    var closedYear by remember { mutableStateOf("") }
    var retainYears by remember { mutableStateOf(RecordClass.C.defaultRetainYears.toString()) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("कार्यालयाचा तपशील", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(office.agency, { onOffice(office.copy(agency = it)) },
                        label = { Text("अभिलेख निर्मिती अभिकरण") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(office.branch, { onOffice(office.copy(branch = it)) },
                        label = { Text("शाखा / उपविभाग") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(office.officer, { onOffice(office.copy(officer = it)) },
                        label = { Text("अभिलेख अधिकारी (नियम ३)") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(office.place, { onOffice(office.copy(place = it)) },
                        label = { Text("ठिकाण") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("नवीन फाईल नोंदवा", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(fileNo, { fileNo = it },
                        label = { Text("फाईल क्रमांक") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subject, { subject = it },
                        label = { Text("फायलीचा विषय") },
                        modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(branch, { branch = it },
                        label = { Text("शाखा") }, singleLine = true,
                        modifier = Modifier.fillMaxWidth())

                    Text("वर्ग", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(RecordClass.entries) { c ->
                            FilterChip(
                                selected = cls == c,
                                onClick = {
                                    cls = c
                                    retainYears = c.defaultRetainYears.toString()
                                },
                                label = { Text(c.labelMr) },
                            )
                        }
                    }
                    Text(cls.noteMr, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))

                    Text("सुरक्षा दर्जा (नियम २(ग))", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SecurityGrade.entries) { g ->
                            FilterChip(selected = grade == g, onClick = { grade = g },
                                label = { Text(g.labelMr) })
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(closedYear, { closedYear = it.filter(Char::isDigit).take(4) },
                            label = { Text("निकाली वर्ष") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f))
                        OutlinedTextField(retainYears, { retainYears = it.filter(Char::isDigit).take(3) },
                            label = { Text("जतन कालावधी (वर्षे)") }, singleLine = true,
                            enabled = !cls.isPermanent,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f))
                    }

                    Button(
                        onClick = {
                            if (fileNo.isBlank() && subject.isBlank()) return@Button
                            files.add(
                                RecordFile(
                                    fileNo = fileNo.trim(), subject = subject.trim(),
                                    branch = branch.trim().ifBlank { office.branch },
                                    recordClass = cls, grade = grade,
                                    closedYear = closedYear.toIntOrNull() ?: 0,
                                    retainYears = retainYears.toIntOrNull()
                                        ?: cls.defaultRetainYears,
                                )
                            )
                            fileNo = ""; subject = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("नोंदवहीत जोडा") }
                }
            }
        }

        if (files.isNotEmpty()) {
            item {
                val counts = Status.entries.associateWith { st ->
                    files.count { AbhilekhJatan.statusOf(it, year) == st }
                }
                Card(colors = CardDefaults.cardColors(containerColor = C_OK_BG)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("सारांश — ${AbhilekhJatan.mr(files.size)} फायली",
                            fontWeight = FontWeight.SemiBold, color = C_OK)
                        counts.filterValues { it > 0 }.forEach { (st, n) ->
                            Text("${st.labelMr} : ${AbhilekhJatan.mr(n)}",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = {
                        export("Abhilekh_Nondvahi_$year", "Abhilekh Register",
                            AbhilekhJatan.registerSheet(office, files.toList(), year))
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("संपूर्ण नोंदवही Excel मध्ये") }
            }
        }

        itemsIndexed(files) { i, f ->
            val st = AbhilekhJatan.statusOf(f, year)
            val (fg, bg) = when (st) {
                Status.RETAIN -> C_OK to C_OK_BG
                Status.TRANSFER_DUE, Status.DESTROY_ELIGIBLE -> C_DUE to C_DUE_BG
                Status.APPRAISAL_DUE -> C_STOP to C_STOP_BG
                Status.TRANSFERRED, Status.DESTROYED -> C_DONE to C_DONE_BG
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = bg),
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${AbhilekhJatan.mr(i + 1)}. ${f.fileNo}".trimEnd('.', ' '),
                                fontWeight = FontWeight.SemiBold)
                            Text(f.subject, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { files.removeAt(i) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "काढा", tint = C_STOP)
                        }
                    }
                    Text(
                        buildString {
                            append(f.recordClass.labelMr)
                            if (f.grade.isClassified) append(" · ${f.grade.labelMr}")
                            if (f.closedYear > 0) {
                                append(" · निकाली ${AbhilekhJatan.mr(f.closedYear)}")
                                append(" · वय ${AbhilekhJatan.mr(AbhilekhJatan.ageOf(f, year))} वर्षे")
                            }
                            if (f.retainUntilYear > 0) {
                                append(" · जतन ${AbhilekhJatan.mr(f.retainUntilYear)} पर्यंत")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    )
                    AssistChip(
                        onClick = {},
                        label = {
                            Text(
                                st.labelMr + if (st.ruleMr.isNotBlank()) " · ${st.ruleMr}" else "",
                                style = MaterialTheme.typography.labelSmall,
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(labelColor = fg),
                    )
                    HorizontalDivider()
                    // नमुना-७ चे चार आकडे या खुणांवरून मोजले जातात.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Mark("नोंदणी", f.registered) { files[i] = f.copy(registered = it) }
                        Mark("निर्देशसूची", f.indexed) { files[i] = f.copy(indexed = it) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Mark("पुनर्विलोकन", f.reviewed) { files[i] = f.copy(reviewed = it) }
                        Mark("निंदणी", f.weeded) { files[i] = f.copy(weeded = it) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Mark("हस्तांतरित", f.transferred) { files[i] = f.copy(transferred = it) }
                        Mark("नष्ट केले", f.destroyed) {
                            files[i] = f.copy(destroyed = it, destroyedYear = if (it) year else 0)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.Mark(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

// ── विहित नमुने ─────────────────────────────────────────────────────────────

@Composable
private fun FormsTab(
    files: List<RecordFile>,
    office: AbhilekhJatan.Office,
    year: Int,
    export: (String, String, List<List<XlsxExporter.Cell>>) -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "राजपत्रात जोडलेले आठ विहित नमुने. \"स्वयंचलित\" असे चिन्हांकित नमुने " +
                    "नोंदवहीतील फायलींवरून आपोआप भरले जातात; उरलेले विहित मायन्यासह कोरे मिळतात.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            )
        }
        items(AbhilekhJatan.FORMS) { spec ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (spec.auto) C_OK_BG else MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(spec.nameMr, fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(8.dp))
                        Text("[ ${spec.ruleRef} ]", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    Text(spec.purposeMr, style = MaterialTheme.typography.bodySmall)
                    if (spec.auto) {
                        Text("स्वयंचलित — नोंदवहीतून भरला जातो",
                            style = MaterialTheme.typography.labelSmall, color = C_OK)
                    }
                    Button(
                        onClick = {
                            val half = if (Calendar.getInstance().get(Calendar.MONTH) < 6)
                                "जानेवारी ते जून" else "जुलै ते डिसेंबर"
                            val periodEnd = if (Calendar.getInstance().get(Calendar.MONTH) < 6)
                                "३० जून ${AbhilekhJatan.mr(year)}"
                            else "३१ डिसेंबर ${AbhilekhJatan.mr(year)}"
                            val rows = when (spec.id) {
                                1 -> AbhilekhJatan.namuna1(office, files, year)
                                2 -> AbhilekhJatan.namuna2(office, files, year)
                                3 -> AbhilekhJatan.namuna3(office)
                                4 -> AbhilekhJatan.namuna4(office, files, year, half)
                                5 -> AbhilekhJatan.namuna5(office, files, year)
                                6 -> AbhilekhJatan.namuna6(office, files, year)
                                7 -> AbhilekhJatan.namuna7(office, files, periodEnd)
                                else -> AbhilekhJatan.namuna8()
                            }
                            export("Namuna_${spec.id}_$year", "Namuna ${spec.id}", rows)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Excel मध्ये तयार करा") }
                }
            }
        }
    }
}

// ── कालदर्शिका ──────────────────────────────────────────────────────────────

@Composable
private fun CalendarTab() {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "नियमांनी घालून दिलेल्या मुदती. या तारखा चुकल्या की वार्षिक अहवालात व " +
                    "लेखापरीक्षणात आक्षेप येतो.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            )
        }
        items(AbhilekhJatan.CALENDAR) { d ->
            Card(
                colors = CardDefaults.cardColors(containerColor = C_DUE_BG),
                shape = RoundedCornerShape(12.dp),
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(d.whenMr, fontWeight = FontWeight.Bold, color = C_DUE)
                        Spacer(Modifier.width(8.dp))
                        Text(d.ruleRef, style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    Text(d.actionMr, style = MaterialTheme.typography.bodySmall)
                    d.formId?.let {
                        Text("नमुना - ${AbhilekhJatan.mr(it)}",
                            style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

// ── नियम ────────────────────────────────────────────────────────────────────

@Composable
private fun RulesTab() {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("महाराष्ट्र सार्वजनिक अभिलेख नियम, २००७",
                        fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text(AbhilekhJatan.GAZETTE_REF, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    Text("वरील 📄 चिन्हावर टिचकी मारून मूळ अधिसूचना वाचता येईल.",
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        items(AbhilekhJatan.RULE_NOTES) { r ->
            Card(shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("नियम ${r.no} — ${r.titleMr}", fontWeight = FontWeight.SemiBold)
                    Text(r.textMr, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = C_STOP_BG)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("लक्षात ठेवा", fontWeight = FontWeight.Bold, color = C_STOP)
                    Text(
                        "वर्गनिहाय जतन कालावधी (३० / १० / १ वर्षे) या नियमांतून येत नाही — तो " +
                            "आपल्या कार्यालयाच्या अभिलेख जतन अनुसूचीतून येतो (नियम ८(१)(४)). " +
                            "साधनात दिलेले आकडे नेहमीच्या कार्यालयीन नियमपुस्तिकेनुसार " +
                            "सर्वसाधारण आहेत; प्रत्येक फाईलसाठी ते बदलता येतात.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "नियमांतून येणारा ठाम आकडा म्हणजे पंचवीस वर्षे — पंचवीस वर्षांपेक्षा " +
                            "जुना अभिलेख मूल्यमापनाशिवाय नष्ट करता येत नाही (नियम ९(३)), आणि " +
                            "पंचवीस वर्षे जुना स्थायी अभिलेख संचालक जतनासाठी स्वीकारतात " +
                            "(नियम ५(१)).",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}
