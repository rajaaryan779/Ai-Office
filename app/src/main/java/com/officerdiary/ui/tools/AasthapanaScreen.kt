package com.officerdiary.ui.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.MoveDown
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.School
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController

/**
 * आस्थापना (Establishment) — hub grouping the personal service-record tools:
 *   • सेवा पुस्तक (service-book scan album, section by section)
 *   • अर्जित रजा (earned & medical leave auto-calculator)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AasthapanaScreen(navController: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Badge, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("आस्थापना",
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text("आस्थापनाविषयक वैयक्तिक सेवा-अभिलेख साधने:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
            }
            item {
                AasthapanaItem(
                    icon = Icons.Filled.CollectionsBookmark,
                    title = "सेवा पुस्तक",
                    subtitle = "सेवा पुस्तकातील कागदपत्रांच्या स्कॅन प्रती — विभागनिहाय जतन",
                ) { navController.navigate("sevapustak") }
            }
            item {
                AasthapanaItem(
                    icon = Icons.Filled.EventAvailable,
                    title = "अर्जित रजा",
                    subtitle = "अर्जित व वैद्यकीय रजा — सहामाही जमा, उपभोग व शिल्लक नोंदवही",
                ) { navController.navigate("arjitraja") }
            }
            item {
                AasthapanaItem(
                    icon = Icons.Filled.Gavel,
                    title = "विभागीय चौकशी अल्बम",
                    subtitle = "प्रकरणनिहाय व टप्पानिहाय (१६ टप्पे) चौकशी नोंदवही व डॅशबोर्ड",
                ) { navController.navigate("vibhagiyachaukashi") }
            }
            item {
                AasthapanaItem(
                    icon = Icons.Filled.Groups,
                    title = "आरक्षण बिंदुनामावली",
                    subtitle = "प्रवर्गनिहाय १०० बिंदू रोस्टर व दिव्यांग (४%) क्षैतिज आरक्षण",
                ) { navController.navigate("aarakshan") }
            }
            item {
                AasthapanaItem(
                    icon = Icons.Filled.Diversity3,
                    title = "अनुकंपा नियुक्ती तपासणी",
                    subtitle = "अनुकंपा नियुक्तीसाठी आवश्यक कागदपत्रे व पात्रता तपासणी सूची",
                ) { navController.navigate("anukampa") }
            }
            item {
                AasthapanaItem(
                    icon = Icons.Filled.EventBusy,
                    title = "रजा नियम, १९८१",
                    subtitle = "महाराष्ट्र नागरी सेवा (रजा) नियम — नियमनिहाय मजकूर व शोध",
                ) { navController.navigate("mcsrleave") }
            }
            item {
                AasthapanaItem(
                    icon = Icons.Filled.Inventory2,
                    title = "अभिलेख जतन",
                    subtitle = "महाराष्ट्र सार्वजनिक अभिलेख नियम, २००७ — नोंदवही, आठ विहित नमुने व मुदती",
                ) { navController.navigate("abhilekhjatan") }
            }
            item {
                AasthapanaItem(
                    icon = Icons.Filled.MoveDown,
                    title = "पदग्रहण अवधी",
                    subtitle = "बदली/नियुक्तीनंतरचा पदग्रहण अवधी, प्रवास सवलत व वेतन",
                ) { navController.navigate("padgrahan") }
            }
            item {
                AasthapanaItem(
                    icon = Icons.Filled.School,
                    title = "अशासकीय महाविद्यालय अनुदान निर्धारण",
                    subtitle = "अनुदान पात्रता, तुकडी मान्यता व अनुदान निर्धारण तपासणी",
                ) { navController.navigate("collegegrant") }
            }
        }
    }
}

@Composable
private fun AasthapanaItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
    }
}
