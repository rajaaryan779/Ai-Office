package com.officerdiary.ui.subscription

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.android.billingclient.api.ProductDetails
import com.officerdiary.data.BillingRepository
import com.officerdiary.data.UserSubscription
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Create repositories
    val billingRepository = remember { BillingRepository(context) }

    // Collect states
    val products by billingRepository.subscriptionProducts.collectAsState()
    val userSubscription by billingRepository.userSubscription.collectAsState()
    val isLoading by billingRepository.isLoading.collectAsState()
    val error by billingRepository.error.collectAsState()

    // Initialize on first load
    LaunchedEffect(Unit) {
        scope.launch {
            billingRepository.startBillingConnection()
        }
    }

    // Cleanup on dispose
    DisposableEffect(Unit) {
        onDispose {
            billingRepository.disconnect()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("सदस्यता",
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
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Column {
                    Text(
                        text = "Ai Office प्रो",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "सर्व प्रीमियम सुविधा अनलॉक करा",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Error message
            if (!error.isNullOrEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            text = error ?: "",
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Current subscription
            item {
                CurrentSubscriptionCard(userSubscription)
            }

            // Loading state
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                // Plans
                items(products.size) { index ->
                    SubscriptionPlanCard(
                        product = products[index],
                        isCurrentPlan = userSubscription?.productId == products[index].productId,
                        onSubscribe = {
                            context.findActivity()?.let { activity ->
                                billingRepository.launchBillingFlow(activity, products[index])
                            }
                        }
                    )
                }
            }

            // Cancel button
            if (userSubscription?.isActive == true) {
                item {
                    OutlinedButton(
                        onClick = {
                            // Google Play चे सदस्यता पान उघडते — रद्द करण्याचा
                            // अधिकार फक्त तिथेच आहे.
                            billingRepository.cancelSubscription(context)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("सदस्यता रद्द करा")
                    }
                }
            }

            // Features
            item {
                Text(
                    text = "प्रो सुविधा",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }

            items(getProFeatures().size) { index ->
                FeatureRow(getProFeatures()[index])
            }

            // Spacer at bottom
            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun CurrentSubscriptionCard(subscription: UserSubscription?) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (subscription?.isActive == true) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "सध्याची योजना",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (subscription?.isActive == true) {
                Text(
                    text = subscription.productName ?: subscription.tier.uppercase(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "सक्रिय",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                subscription.expiryDate?.let {
                    val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale("mr", "IN"))
                    Text(
                        "मुदत संपते: ${dateFormat.format(it)}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            } else {
                Text("मोफत", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "सर्व सुविधांसाठी प्रो घ्या",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
fun SubscriptionPlanCard(
    product: ProductDetails,
    isCurrentPlan: Boolean = false,
    onSubscribe: () -> Unit
) {
    val pricingPhase = product.subscriptionOfferDetails
        ?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()

    val price = pricingPhase?.formattedPrice ?: "संपर्क करा"

    /*
     * Google Play च्या Subscriptions धोरणानुसार किंमतीइतक्याच ठळकपणे
     * "किती काळासाठी" हेही दाखवणे बंधनकारक आहे. पूर्वी फक्त "₹४९९" दिसे —
     * महिन्याचे की वर्षाचे हे कळत नसे, आणि तीन वेगवेगळ्या मुदतीच्या योजना आहेत.
     * billingPeriod ISO-8601 मध्ये येतो (P1M, P6M, P1Y).
     */
    val periodMr = when (pricingPhase?.billingPeriod) {
        "P1M" -> "दरमहा"
        "P3M" -> "दर ३ महिन्यांनी"
        "P6M" -> "दर ६ महिन्यांनी"
        "P1Y" -> "दरवर्षी"
        else -> null
    }

    val features = when (product.productId) {
        "officer_diary_pro_monthly",
        "officer_diary_pro_6month",
        "officer_diary_pro_yearly" -> listOf(
            "सर्व २० कॅल्क्युलेटर साधने",
            "क्लाउड सिंक",
            "एक्सेल एक्सपोर्ट (मराठी)",
            "स्वयं-सेव्ह",
            "सेव केलेली नोंद",
            "ईमेल सहाय्य"
        )
        // "API प्रवेश" इथे जाहीर केले जात होते, पण तशी सुविधा ॲपमध्ये नाही.
        // सध्या हा फाटा अप्राप्य आहे, पण नवीन योजना जोडताच तो जिवंत होईल —
        // म्हणून न पाळता येणारे आश्वासन काढून टाकले.
        else -> listOf("प्रो मधील सर्व सुविधा", "प्राधान्य सहाय्य")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentPlan) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (isCurrentPlan) {
            androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
        } else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(product.name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (isCurrentPlan) {
                    Text(
                        "सध्याची",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    price,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                periodMr?.let {
                    Text(
                        "  $it",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            features.forEach { feature ->
                FeatureRow(feature)
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onSubscribe,
                modifier = Modifier
                    .fillMaxWidth()
                    // ४०dp हे स्पर्शासाठी किमान ४८dp पेक्षा कमी होते.
                    .height(48.dp),
                /*
                 * किंमत मिळाली नसेल तेव्हा कार्डावर "संपर्क करा" दिसते, पण बटण
                 * चालू राहत होते — म्हणजे वापरकर्ता किंमत माहीत नसताना खरेदी
                 * सुरू करू शकत होता. तशी परवानगी देऊ नये.
                 */
                enabled = !isCurrentPlan && pricingPhase != null
            ) {
                Text(if (isCurrentPlan) "सध्याची योजना" else "सदस्यता घ्या")
            }
        }
    }
}

@Composable
fun FeatureRow(feature: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        Text("✓", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(feature, fontSize = 12.sp)
    }
}

fun getProFeatures(): List<String> {
    return listOf(
        "सर्व २० कॅल्क्युलेटर साधनांचा वापर",
        "क्लाउड सिंक्रोनायझेशन",
        "मराठी लेबलसह एक्सेल एक्सपोर्ट",
        "फॉर्म आपोआप सेव्ह",
        "क्लाउडवर अमर्याद फॉर्म साठवा",
        "क्लाउड फाइल स्टोरेज",
        "ईमेल सहाय्य",
        "प्राधान्याने अपडेट्स"
    )
}

// Google Play Billing requires a real Activity to launch the purchase flow.
// LocalContext.current is typed as Context but is an Activity at runtime,
// possibly wrapped in one or more ContextWrapper layers (e.g. by theming).
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
