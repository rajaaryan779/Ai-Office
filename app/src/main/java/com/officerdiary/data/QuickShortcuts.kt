package com.officerdiary.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Elderly
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RequestPage
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SwapVerticalCircle
import androidx.compose.material.icons.filled.WorkHistory
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Grading
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.ui.graphics.vector.ImageVector

data class QuickShortcut(
    val id: String,
    val labelMr: String,
    val icon: ImageVector,
    val route: String,
)

val QuickShortcuts: List<QuickShortcut> = listOf(
    QuickShortcut("ai", "AI सहाय्यक", Icons.Filled.SmartToy, "chat"),
)

data class ToolShortcut(
    val id: String,
    val labelMr: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val route: String,
)

/*
 * मुख्यपृष्ठावरील साधनांचा क्रम — वापरकर्त्याने ठरवून दिलेला.
 *
 * क्र. १ ते २० हा वापरकर्त्याने दिलेला क्रम आहे. त्यानंतरची साधने त्या यादीत नव्हती, पण ती
 * काढून टाकलेली नाहीत — "एकस्तर (आदिवासी)" ला दुसरा कोणताही मार्ग नाही, आणि "वेतन निश्चिती
 * फरक" कडे "जिल्हा परिषद महानगरपालिका" मधून हस्तांतरण होते.
 */
val DashboardTools: List<ToolShortcut> = listOf(
    // ── वापरकर्त्याने ठरवलेला क्रम ──────────────────────────────────────────
    // 1
    ToolShortcut("aasthapana", "आस्थापना", Icons.Filled.Badge, "aasthapana"),
    // 2
    ToolShortcut("tax", "Income Tax Form No. 16", Icons.Filled.Calculate, "tax"),
    // 3
    ToolShortcut("vittiyaadhikar", "वित्तीय अधिकार", Icons.Filled.AccountBalanceWallet, "vittiyaadhikar"),
    // 4
    ToolShortcut("kharedi", "खरेदी प्रक्रिया", Icons.Filled.ShoppingCart, "kharedi"),
    // 5
    ToolShortcut("nirlekhan", "निर्लेखन घसारा", Icons.Filled.Inventory2, "nirlekhan"),
    // 6
    ToolShortcut("koshagar", "कोषागार-उपकोषागार आक्षेप", Icons.Filled.FactCheck, "koshagar"),
    // 7
    ToolShortcut("localfund", "लोकल फंड", Icons.Filled.AccountBalance, "localfund"),
    // 8
    ToolShortcut("pensiongen", "Pension Case Generator", Icons.Filled.Description, "pensiongen"),
    /*
     * निवृत्तिवेतन गणक ("pension") हा मार्ग नकाशात होता, पण त्याकडे नेणारी कोणतीही
     * टाइल नव्हती — त्यामुळे आधी जतन केलेली नोंद असल्याशिवाय हे पूर्ण तयार साधन
     * कोणालाही उघडताच येत नव्हते. वरील "pensiongen" हे वेगळे साधन आहे.
     */
    ToolShortcut("pension", "निवृत्तिवेतन गणक", Icons.Filled.Calculate, "pension"),
    // 9
    ToolShortcut("bandhkam", "कृषी-PWD बांधकाम", Icons.Filled.Engineering, "bandhkam"),
    // 10
    ToolShortcut("ugccas", "प्राध्यापक CAS fixation", Icons.Filled.Timeline, "ugccas"),
    // 11
    ToolShortcut("nongovfix", "जिल्हा परिषद महानगरपालिका", Icons.Filled.Diversity3, "nongovfix"),
    // 12
    ToolShortcut("nikalpatrak", "प्राथमिक शिक्षक निकाल पत्रक", Icons.Filled.Grading, "nikalpatrak"),
    // 13
    ToolShortcut("leave", "रजा रोखीकरण", Icons.Filled.CalendarMonth, "leave"),
    // 14
    ToolShortcut("transferta", "बदली प्रवास भत्ता", Icons.Filled.RequestPage, "transferta"),
    // 15
    ToolShortcut("gpf", "GPF व्याज", Icons.Filled.Savings, "gpf"),
    // 16
    ToolShortcut("balancesheet", "Balance Sheet", Icons.Filled.Balance, "balancesheet"),
    // 17
    ToolShortcut("npsppt", "NPS vs UPS vs RNPS", Icons.Filled.Slideshow, "npsppt"),
    // 18
    // पदग्रहण अवधी आता आस्थापना संचात आहे (AasthapanaScreen) — इथून काढले,
    // नाहीतर तेच साधन दोन ठिकाणी दिसेल. मार्ग ("padgrahan") कायम आहे.
    // 19
    ToolShortcut("dahrata", "DA HRA TA", Icons.Filled.TableChart, "dahrata"),
    // 20
    ToolShortcut("gratuity", "Gratuity", Icons.Filled.WorkHistory, "gratuity"),

    // ── यादीत नसलेली, पण कायम ठेवलेली साधने ─────────────────────────────────
    // 21
    ToolShortcut("payfix", "वेतन निश्चिती", Icons.Filled.SwapVerticalCircle, "payfix"),
    // 22
    ToolShortcut("tribal", "एकस्तर (आदिवासी)", Icons.Filled.SwapVerticalCircle, "tribal"),
    // 23
    ToolShortcut("gstincometax", "GST-Income Tax", Icons.Filled.ReceiptLong, "gstincometax"),
    // 25
    // 26
    /*
     * 26 — डिजिटल पुस्तके: संपूर्ण नियमपुस्तिकांचा संच. "mcsrpay" व "koshagarniyam"
     * ही दोन्ही साधने आता याच्या आत आहेत; त्यांचे स्वतंत्र मार्ग (routes) कायम आहेत,
     * त्यामुळे शोधातून व जतन केलेल्या नोंदींतून ती थेट उघडता येतात.
     */
    ToolShortcut("digitalbooks", "डिजिटल पुस्तके", Icons.Filled.LibraryBooks, "digitalbooks"),
)

// विमाछत्र, कुटुंब निवृत्तिवेतन व काल्पनिक वेतनवाढ ही आता विषय (Topics) मध्ये आहेत — पहा LocalTopics.
