package com.officerdiary.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.HelpOutline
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
import com.officerdiary.ui.books.BooksScreen
import com.officerdiary.ui.bookmarks.BookmarksScreen
import com.officerdiary.ui.chat.ChatScreen
import com.officerdiary.ui.dashboard.DashboardScreen
import com.officerdiary.ui.dept.DepartmentScreen
import com.officerdiary.ui.help.HelpScreen
import com.officerdiary.ui.profile.ProfileScreen
import com.officerdiary.ui.search.SearchScreen
import com.officerdiary.ui.tools.DaCalculatorScreen
import com.officerdiary.ui.tools.GisCalculatorScreen
import com.officerdiary.ui.tools.GpfCalculatorScreen
import com.officerdiary.ui.tools.GratuityCalculatorScreen
import com.officerdiary.ui.tools.PayFixationScreen
import com.officerdiary.ui.tools.PensionCalculatorScreen
import com.officerdiary.ui.tools.TaxCalculatorScreen
import com.officerdiary.ui.topics.TopicDetailScreen
import com.officerdiary.ui.topics.TopicsScreen
import com.officerdiary.ui.websites.WebViewScreen
import com.officerdiary.ui.websites.WebsitesScreen

private data class Tab(
    val route: String,
    val labelResId: Int,
    val icon: ImageVector,
)

private val tabs = listOf(
    Tab("dashboard", R.string.tab_dashboard, Icons.Filled.Dashboard),
    Tab("topics", R.string.tab_topics, Icons.Filled.Folder),
    Tab("chat", R.string.tab_chat, Icons.Filled.SmartToy),
    Tab("help", R.string.tab_help, Icons.Filled.HelpOutline),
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
    val disclaimerAccepted by disclaimerFlow.collectAsState(initial = true)

    if (user == null) {
        LoginScreen(onAuthenticated = { loginVersion++ })
        return
    }

    if (!disclaimerAccepted) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Disclaimer · अस्वीकरण") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "This is a private / independent app and is NOT directly affiliated with the Government. " +
                        "All original rights belong to the Government of Maharashtra. " +
                        "Only official public Government Resolutions (GRs) — meant for citizens and employees — are included, " +
                        "sourced from the public domain for informational purposes only. " +
                        "Please verify all documents on the official portal maharashtra.gov.in before making any decision. " +
                        "The developer is not responsible for any errors or omissions.\n\n" +
                        "हे एक खाजगी / अंतर्गत अ‍ॅप असून याचा सरकारशी थेट संबंध नाही. मूळ हक्क शासनाचे आहेत. " +
                        "केवळ सामान्य जनतेसाठी व कर्मचाऱ्यांसाठी असलेल्या अधिकृत सार्वजनिक GR चाच समावेश केला आहे. " +
                        "कोणताही निर्णय घेण्यापूर्वी कृपया अधिकृत संकेतस्थळ maharashtra.gov.in वर कागदपत्रांची पडताळणी करा.",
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
            composable("topics") { TopicsScreen(navController = navController) }
            composable("chat") { ChatScreen() }
            composable("websites") { WebsitesScreen(navController) }
            composable("help") { HelpScreen() }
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
            composable("books") { BooksScreen(navController) }
            composable("tax") { TaxCalculatorScreen(navController) }
            composable("payfix") { PayFixationScreen(navController) }
            composable("da") { DaCalculatorScreen(navController) }
            composable("gratuity") { GratuityCalculatorScreen(navController) }
            composable("pension") { PensionCalculatorScreen(navController) }
            composable("gpf") { GpfCalculatorScreen(navController) }
            composable("gis") { GisCalculatorScreen(navController) }
            composable("profile") { ProfileScreen(navController) }
            composable("privacy") { PrivacyPolicyScreen(navController) }
        }
    }
}
