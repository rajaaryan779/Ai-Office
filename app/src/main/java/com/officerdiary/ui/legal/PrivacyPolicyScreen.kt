package com.officerdiary.ui.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(navController: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "गोपनीयता धोरण · Privacy Policy",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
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
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { PolicySection("Disclaimer · अस्वीकरण",
                "This is a private / independent app and is NOT directly affiliated with, endorsed by, or representative of any government entity. All original rights belong to the Government of Maharashtra.\n\n" +
                "Only official public Government Resolutions (GRs) — meant for citizens and employees — are included, gathered from public domain sources for informational purposes only. While we strive for accuracy, users should verify the documents on the official portal maharashtra.gov.in before making any decisions.\n\n" +
                "The developer is not responsible for any errors or omissions in the content provided.\n\n" +
                "हे एक खाजगी / अंतर्गत अ‍ॅप असून याचा सरकारशी थेट संबंध नाही. मूळ हक्क शासनाचे आहेत. केवळ सामान्य जनतेसाठी व कर्मचाऱ्यांसाठी असलेल्या अधिकृत सार्वजनिक GR चाच समावेश केला आहे. कोणताही निर्णय घेण्यापूर्वी कृपया अधिकृत संकेतस्थळ maharashtra.gov.in वर पडताळणी करा."
            ) }

            item { PolicySection("Information We Collect · आम्ही गोळा करतो माहिती",
                "• Email address (used for login via Firebase Authentication)\n" +
                "• Name and department (entered voluntarily in your profile)\n" +
                "• Help requests posted within the app\n\n" +
                "We do not collect device identifiers, location data, or any personal information beyond what you provide."
            ) }

            item { PolicySection("How We Use Your Information · माहितीचा वापर",
                "• To authenticate your account and maintain your session\n" +
                "• To display your profile and help request history\n" +
                "• To allow other users to respond to your help requests\n\n" +
                "We do not sell, rent, or share your personal information with third parties for marketing purposes."
            ) }

            item { PolicySection("Data Storage · डेटा संग्रहण",
                "Your account and help request data is stored securely using Google Firebase (Firestore). Government Resolution PDFs are hosted on Cloudflare R2 object storage and are publicly accessible.\n\n" +
                "Downloaded PDFs are cached locally on your device and can be cleared by clearing the app cache."
            ) }

            item { PolicySection("AI Assistant · AI सहाय्यक",
                "The in-app AI assistant uses the NVIDIA Nemotron 3 Ultra API to answer your questions. Your queries are sent to NVIDIA's servers for processing. Please do not share sensitive personal or confidential information in the chat.\n\n" +
                "Chat history is stored locally on your device only and is not sent to our servers."
            ) }

            item { PolicySection("Third-Party Services · तृतीय-पक्ष सेवा",
                "This app uses the following third-party services:\n" +
                "• Google Firebase (Authentication, Firestore) — google.com/firebase\n" +
                "• NVIDIA Nemotron 3 Ultra API (AI responses) — build.nvidia.com\n" +
                "• Cloudflare R2 (PDF storage) — cloudflare.com\n\n" +
                "Each service has its own privacy policy. We recommend reviewing them."
            ) }

            item { PolicySection("Data Deletion · डेटा हटवणे",
                "You may delete your account and associated data at any time by contacting us. Help requests you have posted will be permanently removed.\n\n" +
                "To request deletion, email: aaryasharadvaidya.10@gmail.com"
            ) }

            item { PolicySection("Changes to This Policy · धोरणातील बदल",
                "We may update this Privacy Policy from time to time. Any changes will be reflected in the app. Continued use of the app after changes constitutes acceptance of the updated policy."
            ) }

            item { PolicySection("Contact · संपर्क",
                "For questions, concerns, or data requests:\n" +
                "Email: aaryasharadvaidya.10@gmail.com"
            ) }

            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Last updated: June 2026",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                )
            }
        }
    }
}

@Composable
private fun PolicySection(title: String, body: String) {
    androidx.compose.foundation.layout.Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
        )
    }
}
