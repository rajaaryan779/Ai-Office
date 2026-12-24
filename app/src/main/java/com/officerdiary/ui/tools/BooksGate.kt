package com.officerdiary.ui.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.officerdiary.auth.AuthRepository
import com.officerdiary.auth.BooksAccess
import com.officerdiary.data.BookContentRepository

/**
 * डिजिटल पुस्तकांचे कुलूप. हब ("digitalbooks") व प्रत्येक पुस्तकाचा स्वतंत्र मार्ग
 * या दोन्हींवर लावले आहे, कारण पुस्तके शोध व जतन केलेल्या नोंदींतूनही थेट उघडतात.
 * परवानगी नसल्यास पुस्तकाऐवजी "बंद" संदेश दिसतो. खरे कुलूप storage.rules मध्ये आहे;
 * हा पडदा फक्त स्पष्ट संदेश दाखवतो.
 */
@Composable
fun BooksGate(navController: NavController, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val userFlow = remember { AuthRepository.userFlow() }
    val user by userFlow.collectAsState(initial = AuthRepository.currentUser)
    // null = अजून तपासत आहे
    var allowed by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(user?.uid) {
        val u = user
        val ok = if (u == null) false else BooksAccess.check(u)
        if (!ok) BookContentRepository.clearCache(context)
        allowed = ok
    }
    when (allowed) {
        null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        true -> content()
        false -> BooksLockedScreen(navController)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BooksLockedScreen(navController: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("डिजिटल पुस्तके",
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
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.Lock, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp))
            Spacer(Modifier.height(16.dp))
            Text("डिजिटल पुस्तके सध्या बंद आहेत",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("हा विभाग सध्या उपलब्ध नाही. कृपया नंतर पुन्हा पहा.\n" +
                "Digital books are locked for now.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            Button(onClick = { navController.popBackStack() }) { Text("मागे जा") }
        }
    }
}
