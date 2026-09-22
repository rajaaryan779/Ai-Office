package com.officerdiary.ui.gr

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.R
import com.officerdiary.data.GrDirectoryRepository
import com.officerdiary.data.GrItem
import com.officerdiary.data.GrScope
import com.officerdiary.data.GrTitleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Every शासन निर्णय of one administrative department, read from the bundled offline index.
 *
 * The big departments hold ~14,000 GRs, so a plain list is useless — title search and a year
 * filter are what make the department actually navigable. Both run on-device over the
 * bundled titles, so browsing needs no network at all; the network is touched only when a
 * GR is opened or asked about.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrDirectoryScreen(navController: NavController, deptIndex: Int) {
    val context = LocalContext.current
    // डिस्क वाचन मुख्य थ्रेडवर नको — IO थ्रेडवर हलवले आहे.
    var depts by remember { mutableStateOf<List<com.officerdiary.data.GrDept>>(emptyList()) }
    LaunchedEffect(Unit) {
        depts = withContext(Dispatchers.IO) { GrDirectoryRepository.departments(context) }
    }
    val dept = depts.getOrNull(deptIndex)

    var all by remember { mutableStateOf<List<GrItem>?>(null) }
    var query by remember { mutableStateOf("") }
    var year by remember { mutableStateOf<Int?>(null) }

    // A department file is up to ~1.5 MB, so parse it off the main thread.
    LaunchedEffect(dept?.file) {
        val d = dept ?: return@LaunchedEffect
        all = withContext(Dispatchers.IO) { GrDirectoryRepository.items(context, d) }
    }

    val loaded = all
    val years = remember(loaded) { loaded?.let { GrDirectoryRepository.years(it) } ?: emptyList() }
    val shown = remember(loaded, query, year) {
        loaded?.let { GrDirectoryRepository.filter(it, query, year) } ?: emptyList()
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
                        Text(
                            text = dept?.nameMr ?: stringResource(R.string.grdir_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                            )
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
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.grdir_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                )

                if (years.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = year == null,
                                onClick = { year = null },
                                label = { Text(stringResource(R.string.grdir_all_years)) },
                                colors = FilterChipDefaults.filterChipColors(),
                            )
                        }
                        items(years) { y ->
                            FilterChip(
                                selected = year == y,
                                onClick = { year = if (year == y) null else y },
                                label = { Text(y.toString()) },
                            )
                        }
                    }
                }

                if (loaded == null) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.grdir_loading))
                    }
                    return@Column
                }

                Text(
                    text = stringResource(R.string.grdir_count, loaded.size, shown.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )

                if (shown.isEmpty()) {
                    Text(
                        text = stringResource(R.string.grdir_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 20.dp),
                    )
                    return@Column
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shown, key = { it.code }) { item ->
                        GrRow(
                            item = item,
                            onOpen = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(item.pdfUrl))
                                    )
                                }
                            },
                            onAsk = {
                                GrScope.pendingAsk = item
                                /*
                                 * चॅट → विभाग-यादी → चॅट असे चक्र तयार होत होते आणि प्रत्येक
                                 * फेरीला दोन नव्या नोंदी मागच्या रांगेत जमा होत होत्या. popUpTo
                                 * मुळे मूळ चॅटवरच परत जाते, नवी प्रत तयार होत नाही.
                                 */
                                navController.navigate("chat") {
                                    popUpTo("chat") { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }
                }
            }
        }

    }
}

@Composable
private fun GrRow(item: GrItem, onOpen: () -> Unit, onAsk: () -> Unit) {
    val rowContext = LocalContext.current

    /*
     * बंडल केलेली अनुक्रमणिका शासनाच्या *इंग्रजी* विभागातून घेतलेली असल्याने तिच्यातील शीर्षक
     * इंग्रजीत आहे. शासन निर्णयाचा मजकूर मात्र मराठीच असतो आणि त्यात "विषय :" ही ओळ असते —
     * तेच खरे मराठी शीर्षक. ती ओळ फक्त पडद्यावर दिसणाऱ्या नोंदींसाठीच आणली जाते व उपकरणावर
     * साठवली जाते, त्यामुळे तोच विभाग पुन्हा उघडल्यास ती ऑफलाइनही लगेच मराठीत दिसते.
     */
    var titleMr by remember(item.code) {
        mutableStateOf(GrTitleRepository.cached(rowContext, item.code))
    }
    LaunchedEffect(item.code) {
        if (titleMr == null) titleMr = GrTitleRepository.marathiTitle(rowContext, item.code)
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = item.dateMr,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                // मराठी विषय मिळेपर्यंत मूळ शीर्षक — रिकामी ओळ दाखवण्यापेक्षा ते बरे.
                text = titleMr ?: item.title.ifBlank { item.code },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onOpen) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.grdir_open))
                }
                TextButton(onClick = onAsk) {
                    Icon(Icons.Filled.SmartToy, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.grdir_ask))
                }
            }
        }
    }
}
