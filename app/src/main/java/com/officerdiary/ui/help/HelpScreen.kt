package com.officerdiary.ui.help

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.officerdiary.R
import com.officerdiary.auth.AuthRepository
import com.officerdiary.auth.UserPreferences
import com.officerdiary.auth.UserProfile
import com.officerdiary.data.MaharashtraDepartments
import kotlinx.coroutines.flow.first
import com.officerdiary.help.ContactMethod
import com.officerdiary.help.HelpRepository
import com.officerdiary.help.HelpRequest
import com.officerdiary.help.HelpResult
import com.officerdiary.help.HelpStatus
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HelpTab { POST, OPEN, MINE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(HelpTab.OPEN) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.HelpOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.help_title),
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
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab.ordinal) {
                Tab(selected = tab == HelpTab.POST, onClick = { tab = HelpTab.POST },
                    text = { Text(stringResource(R.string.help_tab_post)) })
                Tab(selected = tab == HelpTab.OPEN, onClick = { tab = HelpTab.OPEN },
                    text = { Text(stringResource(R.string.help_tab_open)) })
                Tab(selected = tab == HelpTab.MINE, onClick = { tab = HelpTab.MINE },
                    text = { Text(stringResource(R.string.help_tab_mine)) })
            }
            when (tab) {
                HelpTab.POST -> PostRequestSection { tab = HelpTab.MINE }
                HelpTab.OPEN -> OpenRequestsSection()
                HelpTab.MINE -> MyRequestsSection()
            }
        }
    }
}

@Composable
private fun PostRequestSection(onPosted: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileFlow = remember { UserPreferences.profileFlow(context) }
    val profile by profileFlow.collectAsState(initial = UserProfile())

    var topic by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var contactMethod by remember { mutableStateOf(ContactMethod.WHATSAPP) }
    var contactValue by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.help_post_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
        }
        item {
            OutlinedTextField(
                value = topic, onValueChange = { topic = it },
                label = { Text(stringResource(R.string.help_field_topic)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
        }
        item {
            OutlinedTextField(
                value = description, onValueChange = { description = it },
                label = { Text(stringResource(R.string.help_field_description)) },
                modifier = Modifier.fillMaxWidth().height(140.dp),
                maxLines = 6,
            )
        }
        item {
            Text(
                text = stringResource(R.string.help_field_contact_method),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = contactMethod == ContactMethod.WHATSAPP,
                    onClick = { contactMethod = ContactMethod.WHATSAPP },
                    label = { Text("WhatsApp") },
                )
                FilterChip(
                    selected = contactMethod == ContactMethod.PHONE,
                    onClick = { contactMethod = ContactMethod.PHONE },
                    label = { Text(stringResource(R.string.help_contact_phone)) },
                )
                FilterChip(
                    selected = contactMethod == ContactMethod.EMAIL,
                    onClick = { contactMethod = ContactMethod.EMAIL },
                    label = { Text(stringResource(R.string.help_contact_email)) },
                )
            }
        }
        item {
            OutlinedTextField(
                value = contactValue, onValueChange = { contactValue = it },
                label = {
                    Text(
                        when (contactMethod) {
                            ContactMethod.WHATSAPP, ContactMethod.PHONE ->
                                stringResource(R.string.help_field_phone)
                            ContactMethod.EMAIL ->
                                stringResource(R.string.help_field_email)
                        }
                    )
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        feedback?.let {
            item {
                Text(it, color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        error?.let {
            item {
                Text(it, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            Button(
                onClick = {
                    feedback = null; error = null
                    if (topic.isBlank() || description.isBlank() || contactValue.isBlank()) {
                        error = context.getString(R.string.auth_error_required)
                        return@Button
                    }
                    loading = true
                    scope.launch {
                        // Read profile freshly (the collected state may still be the empty initial).
                        val fresh = UserPreferences.profileFlow(context).first()
                        val effectiveName = fresh.name.ifBlank {
                            AuthRepository.currentUser?.displayName.orEmpty()
                        }.ifBlank {
                            AuthRepository.currentUser?.email?.substringBefore('@').orEmpty()
                        }
                        val res = HelpRepository.postRequest(
                            requesterName = effectiveName,
                            requesterDeptId = fresh.deptId,
                            topic = topic,
                            description = description,
                            contactMethod = contactMethod,
                            contactValue = contactValue,
                        )
                        loading = false
                        when (res) {
                            is HelpResult.Success -> {
                                feedback = context.getString(R.string.help_post_success)
                                topic = ""; description = ""; contactValue = ""
                                onPosted()
                            }
                            is HelpResult.Failure -> { error = res.messageMr }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.primary),
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.help_post_button),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun OpenRequestsSection() {
    val openFlow = remember { HelpRepository.openRequestsFlow() }
    val requests by openFlow.collectAsState(initial = emptyList())

    if (requests.isEmpty()) {
        EmptySection(stringResource(R.string.help_open_empty))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(requests, key = { it.id }) { req ->
            RequestCard(req, ownerView = false)
        }
    }
}

@Composable
private fun MyRequestsSection() {
    val myFlow = remember { HelpRepository.myRequestsFlow() }
    val requests by myFlow.collectAsState(initial = emptyList())

    if (requests.isEmpty()) {
        EmptySection(stringResource(R.string.help_mine_empty))
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(requests, key = { it.id }) { req ->
            RequestCard(req, ownerView = true)
        }
    }
}

@Composable
private fun EmptySection(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.HelpOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                modifier = Modifier.size(56.dp),
            )
            Spacer(Modifier.size(8.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun RequestCard(req: HelpRequest, ownerView: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showHelpDialog by remember { mutableStateOf(false) }
    val profileFlow = remember { UserPreferences.profileFlow(context) }
    val profile by profileFlow.collectAsState(initial = UserProfile())

    if (showHelpDialog) {
        AcceptHelpDialog(
            helperDefaultName = profile.name,
            onDismiss = { showHelpDialog = false },
            onSubmit = { helperName, response ->
                scope.launch {
                    HelpRepository.acceptRequest(req.id, helperName, response)
                    showHelpDialog = false
                }
            },
        )
    }

    val dept = MaharashtraDepartments.firstOrNull { it.id == req.requesterDeptId }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(36.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Person, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(req.requesterName.ifBlank { "अनामिक" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold)
                    Text(
                        text = (dept?.nameMr ?: "—") + " · " + formatDate(req.createdAt),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                    )
                }
                StatusChip(req.status)
            }
            Spacer(Modifier.height(8.dp))
            Text(req.topic, style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text(req.description, style = MaterialTheme.typography.bodyLarge)

            if (req.helperResponse.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(10.dp)) {
                        Text(
                            text = stringResource(R.string.help_response_from, req.helperName.ifBlank { "—" }),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(req.helperResponse, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (ownerView) {
                    if (req.status != HelpStatus.RESOLVED) {
                        TextButton(onClick = {
                            scope.launch { HelpRepository.markResolved(req.id) }
                        }) { Text(stringResource(R.string.help_mark_resolved)) }
                    }
                    TextButton(onClick = {
                        scope.launch { HelpRepository.deleteRequest(req.id) }
                    }) { Text(stringResource(R.string.help_delete)) }
                } else {
                    if (req.status == HelpStatus.OPEN) {
                        Button(
                            onClick = { showHelpDialog = true },
                            colors = ButtonDefaults.buttonColors(MaterialTheme.colorScheme.primary),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null,
                                modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.help_offer_button))
                        }
                    }
                    ContactButton(req.contactMethod, req.contactValue)
                }
            }
        }
    }
}

@Composable
private fun ContactButton(method: ContactMethod, value: String) {
    val context = LocalContext.current
    TextButton(onClick = {
        val intent = when (method) {
            ContactMethod.WHATSAPP -> {
                val cleaned = value.replace(Regex("[^0-9+]"), "")
                Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleaned"))
            }
            ContactMethod.PHONE -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:$value"))
            ContactMethod.EMAIL -> Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$value"))
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }) {
        Icon(
            imageVector = when (method) {
                ContactMethod.EMAIL -> Icons.Filled.Email
                else -> Icons.Filled.Phone
            },
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(stringResource(R.string.help_contact_button))
    }
}

@Composable
private fun AcceptHelpDialog(
    helperDefaultName: String,
    onDismiss: () -> Unit,
    onSubmit: (helperName: String, response: String) -> Unit,
) {
    var helperName by remember { mutableStateOf(helperDefaultName) }
    var response by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.help_offer_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = helperName, onValueChange = { helperName = it },
                    label = { Text(stringResource(R.string.auth_field_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = response, onValueChange = { response = it },
                    label = { Text(stringResource(R.string.help_offer_response_hint)) },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(helperName, response) }) {
                Text(stringResource(R.string.help_offer_button))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun StatusChip(status: HelpStatus) {
    val (label, color) = when (status) {
        HelpStatus.OPEN -> stringResource(R.string.help_status_open) to MaterialTheme.colorScheme.primary
        HelpStatus.IN_PROGRESS -> stringResource(R.string.help_status_in_progress) to MaterialTheme.colorScheme.tertiary
        HelpStatus.RESOLVED -> stringResource(R.string.help_status_resolved) to MaterialTheme.colorScheme.outline
    }
    Surface(color = color.copy(alpha = 0.12f), shape = RoundedCornerShape(8.dp)) {
        Text(
            text = label, style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold, color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

private fun formatDate(ts: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale("mr", "IN")).format(Date(ts))
