package com.officerdiary.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.data.FormRepository
import com.officerdiary.data.SavedForm
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * सेव केलेली नोंद — सर्व साठवलेल्या फॉर्मची यादी.
 *
 * येथून वापरकर्ता:
 * - लोड करू शकतात (क्लिक करून टूल स्क्रीनवर परत येतात)
 * - हटवू शकतात
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedFormsScreen(navController: NavController) {
    val scope = rememberCoroutineScope()
    val forms by FormRepository.savedFormsFlow().collectAsState(emptyList())
    val dateFormat = SimpleDateFormat("dd MMM yyyy HH:mm", Locale("mr", "IN"))

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("सेव केलेली नोंद",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold)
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
        if (forms.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("कोणतीही सेव केलेली नोंद नाही",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(forms, key = { it.id }) { form ->
                    SavedFormCard(
                        form = form,
                        onLoad = {
                            routeForFormType(form.formType)?.let { route ->
                                // Users arrive here from a calculator's Save button, so
                                // returning to that tool must replace the existing entry
                                // rather than stack a second copy behind this screen.
                                // popUpTo takes the *registered* route pattern, which
                                // includes the optional formId argument.
                                navController.navigate("$route?formId=${form.id}") {
                                    popUpTo("$route?formId={formId}") { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        },
                        onDelete = {
                            scope.launch {
                                FormRepository.deleteForm(form.id)
                            }
                        },
                        dateFormat = dateFormat,
                    )
                }
            }
        }
    }
}

/**
 * Maps a stored [SavedForm.formType] to its navigation route. Returns null for a type with
 * no matching screen (e.g. a form saved by a tool that has since been renamed), so the card
 * can disable its Load button rather than offer a tap that silently does nothing.
 */
private fun routeForFormType(formType: String): String? = when (formType) {
    "DaCalculator" -> "da"
    // "GisCalculator" जाणीवपूर्वक वगळले — GIS गणक काढून टाकला आहे.
    // जुन्या वापरकर्त्यांची जतन केलेली GIS विवरणपत्रे यादीत दिसतील पण
    // "उघडा" बटण निष्क्रिय राहील (routeForFormType null परत करते).
    "GpfCalculator" -> "gpf"
    "GratuityCalculator" -> "gratuity"
    "LeaveEncashment" -> "leave"
    "PayFixation" -> "payfix"
    "PensionCalculator" -> "pension"
    "RoyaltyCalculator" -> "royalty"
    "TaxCalculator" -> "tax"
    "TransferTa" -> "transferta"
    "TribalFixation" -> "tribal"
    "UgcFixation" -> "ugcfix"
    else -> null
}

@Composable
private fun SavedFormCard(
    form: SavedForm,
    onLoad: () -> Unit,
    onDelete: () -> Unit,
    dateFormat: SimpleDateFormat,
) {
    val canLoad = routeForFormType(form.formType) != null
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(form.title, fontWeight = FontWeight.SemiBold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        form.formType,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "हटवा",
                        tint = MaterialTheme.colorScheme.error)
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "अपडेट: ${dateFormat.format(Date(form.updatedAt))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
                Surface(
                    color = if (canLoad) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.clickable(enabled = canLoad, onClick = onLoad),
                ) {
                    Row(
                        Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val loadTint = if (canLoad) MaterialTheme.colorScheme.onPrimary
                                       else MaterialTheme.colorScheme.onSurfaceVariant
                        Icon(Icons.Filled.FileOpen, contentDescription = null,
                            tint = loadTint,
                            modifier = Modifier.padding(end = 4.dp))
                        Text("लोड करा",
                            style = MaterialTheme.typography.labelSmall,
                            color = loadTint,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
