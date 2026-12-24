package com.officerdiary.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.officerdiary.R
import com.officerdiary.auth.AppPreferences
import com.officerdiary.auth.AuthRepository
import com.officerdiary.ui.auth.LoginScreen
import com.officerdiary.ui.legal.PrivacyPolicyScreen
import com.officerdiary.ui.bookmarks.BookmarksScreen
import com.officerdiary.ui.chat.ChatScreen
import com.officerdiary.ui.dashboard.DashboardScreen
import com.officerdiary.ui.SavedFormsScreen
import com.officerdiary.ui.dept.DepartmentScreen
import com.officerdiary.ui.gr.GrDirectoryScreen
import com.officerdiary.ui.profile.ProfileScreen
import com.officerdiary.ui.search.SearchScreen
import com.officerdiary.ui.tools.DaCalculatorScreen
import com.officerdiary.ui.tools.DaHraTaScreen
import com.officerdiary.ui.tools.UgcCasProgressionScreen
import com.officerdiary.ui.tools.AbhilekhJatanScreen
import com.officerdiary.ui.tools.PensionGeneratorScreen
import com.officerdiary.ui.tools.NikalPatrakScreen
import com.officerdiary.ui.tools.LocalFundScreen
import com.officerdiary.ui.tools.LocalFundAuditScreen
import com.officerdiary.ui.tools.AasthapanaScreen
import com.officerdiary.ui.tools.SevaPustakScreen
import com.officerdiary.ui.tools.ArjitRajaScreen
import com.officerdiary.ui.tools.NirlekhanGhasaraScreen
import com.officerdiary.ui.tools.McsrLeaveRulesScreen
import com.officerdiary.ui.tools.McsrPayRulesScreen
import com.officerdiary.ui.tools.GstIncomeTaxScreen
import com.officerdiary.ui.tools.KharediPrakriyaScreen
import com.officerdiary.ui.tools.VittiyaAdhikarScreen
import com.officerdiary.ui.tools.VaRuleDetailScreen
import com.officerdiary.ui.tools.KoshagarAakshepScreen
import com.officerdiary.ui.tools.KoshagarNiyamScreen
import com.officerdiary.ui.tools.DigitalBooksScreen
import com.officerdiary.ui.tools.BooksGate
import com.officerdiary.ui.tools.EnquiryManualScreen
import com.officerdiary.ui.tools.GpfNiyamScreen
import com.officerdiary.ui.tools.AakasmikKharchScreen
import com.officerdiary.ui.tools.NagariSevaNiyamScreen
import com.officerdiary.ui.tools.McsSarvasadharanShartiScreen
import com.officerdiary.ui.tools.PadgrahanAvadhiScreen
import com.officerdiary.ui.tools.BalanceSheetScreen
import com.officerdiary.ui.tools.AakshepTopicScreen
import com.officerdiary.ui.tools.VibhagiyaChaukashiScreen
import com.officerdiary.ui.tools.AarakshanScreen
import com.officerdiary.ui.tools.BandhkamScreen
import com.officerdiary.ui.tools.SarvBandhkamPatrakScreen
import com.officerdiary.ui.tools.KrishiSahayakPatrakScreen
import com.officerdiary.ui.tools.LocalFundLawScreen
import com.officerdiary.ui.tools.GpfCalculatorScreen
import com.officerdiary.ui.tools.AnukampaChecklistScreen
import com.officerdiary.ui.tools.AuditChecklistScreen
import com.officerdiary.ui.tools.CollegeGrantChecklistScreen
import com.officerdiary.ui.tools.GratuityCalculatorScreen
import com.officerdiary.ui.tools.LeaveEncashmentScreen
import com.officerdiary.ui.tools.NonGovFixationScreen
import com.officerdiary.ui.tools.NpsUpsRnpsScreen
import com.officerdiary.ui.tools.UgcFixationScreen
import com.officerdiary.ui.tools.PayFixationScreen
import com.officerdiary.ui.tools.PensionCalculatorScreen
import com.officerdiary.ui.tools.RoyaltyCalculatorScreen
import com.officerdiary.ui.tools.TaxCalculatorScreen
import com.officerdiary.ui.tools.TransferTaScreen
import com.officerdiary.ui.tools.TribalFixationScreen
import com.officerdiary.ui.topics.TopicDetailScreen
import com.officerdiary.ui.websites.WebViewScreen
import com.officerdiary.ui.subscription.SubscriptionScreen

private data class Tab(
    val route: String,
    val labelResId: Int,
    val icon: ImageVector,
)

private val tabs = listOf(
    Tab("dashboard", R.string.tab_dashboard, Icons.Filled.Dashboard),
    // "विषय" (GR) टॅब काढला. GR विषय शोध (search), AI सहाय्यक व जतन केलेल्या नोंदींतून
    // अजूनही उघडतात; TopicsScreen विभाग (dept) पडद्यासाठी वापरात आहे.
    Tab("chat", R.string.tab_chat, Icons.Filled.SmartToy),
    Tab("bookmarks", R.string.tab_bookmarks, Icons.Filled.Bookmark),
)

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

    val userFlow = remember { AuthRepository.userFlow() }
    val user by userFlow.collectAsState(initial = AuthRepository.currentUser)
    var loginVersion by remember { mutableStateOf(0) }

    val disclaimerFlow = remember { AppPreferences.disclaimerAcceptedFlow(context) }
    // DataStore चे डीफॉल्ट false आहे; इथे initial = true ठेवल्याने पहिल्या वेळी
    // अस्वीकरण न दाखवताच डॅशबोर्ड दिसत होता. म्हणून initial = false.
    val disclaimerAccepted by disclaimerFlow.collectAsState(initial = false)

    if (user == null) {
        LoginScreen(onAuthenticated = { loginVersion++ })
        return
    }

    // Note: subscription status is NOT a hard gate here — free tools stay free.
    // Users reach the subscription screen via the Profile "Upgrade" card (route "subscription"),
    // and individual premium features should check BillingRepository.userSubscription themselves.

    if (!disclaimerAccepted) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Disclaimer · अस्वीकरण") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "This is a private / independent app and is NOT affiliated with, endorsed by, or connected to the Government. " +
                        "All original rights belong to the Government of Maharashtra. " +
                        "Only official public Government Resolutions (GRs) — meant for citizens and employees — are included, " +
                        "sourced from the public domain for informational purposes only. " +
                        "Please verify all documents on the official portal maharashtra.gov.in before making any decision. " +
                        "The developer is not responsible for any errors or omissions.\n\n" +
                        "हे एक खाजगी व स्वतंत्र अ‍ॅप असून याचा सरकारशी थेट संबंध नाही. मूळ हक्क शासनाचे आहेत. " +
                        "केवळ सामान्य जनतेसाठी व कर्मचाऱ्यांसाठी असलेल्या अधिकृत सार्वजनिक GR चाच समावेश केला आहे. " +
                        "कोणताही निर्णय घेण्यापूर्वी कृपया अधिकृत संकेतस्थळ maharashtra.gov.in वर कागदपत्रांची पडताळणी करा.\n\n" +
                        "ऍप मधील माहिती ही आपआपल्या विभागाचे शासन निर्णयानुसार पडताळणी करून पहावी. " +
                        "ऍप मधील आकडेवारी अचूक असल्याचा कुठलाही दावा करण्यात येत नाही. " +
                        "आपले स्तरावर प्रत्येक बाबीची पडताळणी करावी.",
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { scope.launch { AppPreferences.acceptDisclaimer(context) } }) {
                    Text("मान्य आहे · I Agree")
                }
            },
        )
        return
    }

    MainContent()
}

@Composable
private fun MainContent() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in tabs.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = backStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != tab.route) {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(stringResource(tab.labelResId)) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(padding),
        ) {
            composable("dashboard") { DashboardScreen(navController) }
            composable("savedforms") { SavedFormsScreen(navController) }
            composable("chat") { ChatScreen(navController) }
            composable(
                route = "grdir/{deptIndex}",
                arguments = listOf(navArgument("deptIndex") { type = NavType.IntType }),
            ) { entry ->
                val idx = entry.arguments?.getInt("deptIndex") ?: 0
                GrDirectoryScreen(navController, idx)
            }
            composable("bookmarks") { BookmarksScreen(navController) }
            composable(
                route = "webview/{url}/{title}",
                arguments = listOf(
                    navArgument("url") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType },
                ),
            ) { entry ->
                val url = entry.arguments?.getString("url").orEmpty()
                val title = entry.arguments?.getString("title").orEmpty()
                WebViewScreen(navController, url, title)
            }
            composable(
                route = "dept/{deptId}",
                arguments = listOf(navArgument("deptId") { type = NavType.StringType }),
            ) { entry ->
                val deptId = entry.arguments?.getString("deptId").orEmpty()
                DepartmentScreen(navController, deptId)
            }
            composable(
                route = "topic/{topicId}",
                arguments = listOf(navArgument("topicId") { type = NavType.StringType }),
            ) { entry ->
                val topicId = entry.arguments?.getString("topicId").orEmpty()
                TopicDetailScreen(navController, topicId)
            }
            composable("search") { SearchScreen(navController) }
            composable(
                route = "tax?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> TaxCalculatorScreen(navController, entry.arguments?.getString("formId")) }
            composable(
                route = "payfix?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> PayFixationScreen(navController, entry.arguments?.getString("formId")) }
            composable(
                route = "tribal?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> TribalFixationScreen(navController, entry.arguments?.getString("formId")) }
            composable(
                route = "leave?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> LeaveEncashmentScreen(navController, entry.arguments?.getString("formId")) }
            composable(
                route = "royalty?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> RoyaltyCalculatorScreen(navController, entry.arguments?.getString("formId")) }
            composable(
                route = "transferta?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> TransferTaScreen(navController, entry.arguments?.getString("formId")) }
            composable("audit") { AuditChecklistScreen(navController) }
            composable("anukampa") { AnukampaChecklistScreen(navController) }
            composable("abhilekhjatan") { AbhilekhJatanScreen(navController) }
            composable("collegegrant") { CollegeGrantChecklistScreen(navController) }
            composable("nongovfix") { NonGovFixationScreen(navController) }
            composable("npsppt") { NpsUpsRnpsScreen(navController) }
            composable(
                route = "ugcfix?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> UgcFixationScreen(navController, entry.arguments?.getString("formId")) }
            composable(
                route = "da?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> DaCalculatorScreen(navController, entry.arguments?.getString("formId")) }
            composable("dahrata") { DaHraTaScreen(navController) }
            composable("ugccas") { UgcCasProgressionScreen(navController) }
            composable("pensiongen") { PensionGeneratorScreen(navController) }
            composable("nikalpatrak") { NikalPatrakScreen(navController) }
            composable("localfund") { LocalFundScreen(navController) }
            composable("localfundaudit") { LocalFundAuditScreen(navController) }
            composable("aasthapana") { AasthapanaScreen(navController) }
            composable("sevapustak") { SevaPustakScreen(navController) }
            composable("arjitraja") { ArjitRajaScreen(navController) }
            composable("nirlekhan") { NirlekhanGhasaraScreen(navController) }
            composable("mcsrleave") { McsrLeaveRulesScreen(navController) }
            composable("mcsrpay") { BooksGate(navController) { McsrPayRulesScreen(navController) } }
            composable("gstincometax") { GstIncomeTaxScreen(navController) }
            composable("kharedi") { KharediPrakriyaScreen(navController) }
            composable("vittiyaadhikar") { VittiyaAdhikarScreen(navController) }
            composable(
                "varule/{idx}",
                arguments = listOf(navArgument("idx") { type = NavType.IntType }),
            ) { entry ->
                VaRuleDetailScreen(navController, entry.arguments?.getInt("idx") ?: 0)
            }
            composable("koshagar") { KoshagarAakshepScreen(navController) }
            composable("koshagarniyam") { BooksGate(navController) { KoshagarNiyamScreen(navController) } }
            composable("digitalbooks") { BooksGate(navController) { DigitalBooksScreen(navController) } }
            composable("gpfniyam") { BooksGate(navController) { GpfNiyamScreen(navController) } }
            composable("enquirymanual") { BooksGate(navController) { EnquiryManualScreen(navController) } }
            composable("aakasmikkharch") { BooksGate(navController) { AakasmikKharchScreen(navController) } }
            composable("nagarisevaniyam") { BooksGate(navController) { NagariSevaNiyamScreen(navController) } }
            composable("mcssharti") { BooksGate(navController) { McsSarvasadharanShartiScreen(navController) } }
            composable("padgrahan") { PadgrahanAvadhiScreen(navController) }
            composable("balancesheet") { BalanceSheetScreen(navController) }
            composable(
                "aakshep/{idx}",
                arguments = listOf(navArgument("idx") { type = NavType.IntType }),
            ) { entry ->
                AakshepTopicScreen(navController, entry.arguments?.getInt("idx") ?: 0)
            }
            composable("vibhagiyachaukashi") { VibhagiyaChaukashiScreen(navController) }
            composable("aarakshan") { AarakshanScreen(navController) }
            composable("bandhkam") { BandhkamScreen(navController) }
            composable("bandhkampatrak") { SarvBandhkamPatrakScreen(navController) }
            composable("krishipatrak") { KrishiSahayakPatrakScreen(navController) }
            composable("localfundlaw") { LocalFundLawScreen(navController) }
            composable(
                route = "gratuity?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> GratuityCalculatorScreen(navController, entry.arguments?.getString("formId")) }
            composable(
                route = "pension?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> PensionCalculatorScreen(navController, entry.arguments?.getString("formId")) }
            composable(
                route = "gpf?formId={formId}",
                arguments = listOf(navArgument("formId") {
                    type = NavType.StringType; nullable = true; defaultValue = null
                }),
            ) { entry -> GpfCalculatorScreen(navController, entry.arguments?.getString("formId")) }
            composable("profile") { ProfileScreen(navController) }
            composable("privacy") { PrivacyPolicyScreen(navController) }
            composable("subscription") { SubscriptionScreen(navController) }
        }
    }
}
