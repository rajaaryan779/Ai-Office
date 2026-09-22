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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.MenuBook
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
 * डिजिटल पुस्तके (Digital Books) — hub grouping the full rule books that ship
 * inside the APK and read offline:
 *   • महाराष्ट्र नागरी सेवा नियम, १९८१        → [NagariSevaNiyamScreen]
 *   • म.ना.से. (सर्वसाधारण शर्ती) नियम, १९८१  → [McsSarvasadharanShartiScreen]
 *   • आकस्मिक खर्च नियम, १९६५                → [AakasmikKharchScreen]
 *   • GPF नियम मार्गदर्शक                     → [GpfNiyamScreen]
 *   • महाराष्ट्र कोषागार नियम, १९६८           → [KoshagarNiyamScreen]
 *   • म.ना.से. (वेतन) नियम, १९८१              → [McsrPayRulesScreen]
 *   • विभागीय चौकशी नियमपुस्तिका             → [EnquiryManualScreen]
 *
 * All are reference editions of publicly available rules; each screen carries its
 * own contents index and rule-wise navigation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalBooksScreen(navController: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.LibraryBooks, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("डिजिटल पुस्तके",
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
                Text("संपूर्ण नियमपुस्तिका — नियमवार, मराठीत, ऑफलाइन वाचता येणाऱ्या:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f))
            }
            item {
                BookHubItem(
                    icon = Icons.Filled.Badge,
                    title = "महाराष्ट्र नागरी सेवा नियम, १९८१",
                    subtitle = "म.ना.से. नियम — संपूर्ण पुस्तिका",
                ) { navController.navigate("nagarisevaniyam") }
            }
            item {
                BookHubItem(
                    icon = Icons.Filled.Gavel,
                    title = "म.ना.से. (सर्वसाधारण शर्ती) नियम, १९८१",
                    subtitle = "सेवेच्या सर्वसाधारण शर्तींसंबंधीचे नियम",
                ) { navController.navigate("mcssharti") }
            }
            item {
                BookHubItem(
                    icon = Icons.Filled.ReceiptLong,
                    title = "आकस्मिक खर्च नियम, १९६५",
                    subtitle = "महाराष्ट्र आकस्मिक खर्च नियम — संपूर्ण पुस्तिका",
                ) { navController.navigate("aakasmikkharch") }
            }
            item {
                BookHubItem(
                    icon = Icons.Filled.Savings,
                    title = "GPF नियम मार्गदर्शक",
                    subtitle = "महाराष्ट्र सर्वसाधारण भविष्य निर्वाह निधी नियम",
                ) { navController.navigate("gpfniyam") }
            }
            item {
                /*
                 * उप-कोषागार नियमपुस्तिका काढताना ही नोंदही चुकून निघाली होती.
                 * पुस्तक (kosagar_niyam.html), पडदा व मार्ग तिन्ही शाबूत होते —
                 * फक्त इथली टाइल नसल्याने ते कोणालाही उघडता येत नव्हते.
                 */
                BookHubItem(
                    icon = Icons.Filled.AccountBalance,
                    title = "महाराष्ट्र कोषागार नियम, १९६८",
                    subtitle = "कोषागार नियम — संपूर्ण पुस्तिका",
                ) { navController.navigate("koshagarniyam") }
            }
            item {
                BookHubItem(
                    icon = Icons.Filled.Balance,
                    title = "विभागीय चौकशी नियमपुस्तिका",
                    subtitle = "चौकशी कार्यपद्धती — परस्परसंवादी मार्गदर्शक",
                ) { navController.navigate("enquirymanual") }
            }
            item {
                // हीसुद्धा त्याच वेळी निघालेली नोंद — पुस्तक व पडदा शाबूत होते.
                BookHubItem(
                    icon = Icons.Filled.Payments,
                    title = "म.ना.से. (वेतन) नियम, १९८१",
                    subtitle = "महाराष्ट्र नागरी सेवा वेतन नियम — संपूर्ण पुस्तिका",
                ) { navController.navigate("mcsrpay") }
            }
        }
    }
}

@Composable
private fun BookHubItem(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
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
