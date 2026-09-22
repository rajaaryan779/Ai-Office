package com.officerdiary.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.runtime.Composable
import androidx.navigation.NavController

/**
 * निर्लेखन घसारा — write-off (निर्लेखन) valuation of government stores
 * (assets/nirlekhan_ghasara.html), hosted as-is in a WebView.
 *
 * Five tabs: निर्लेखन समिती व मंजुरी अधिकारी (with financial-limit check), साहित्य यादी with
 * reducing-balance depreciation, छायाचित्रे / ITI अहवाल, चलन भरणा, and the printable अंतिम अहवाल.
 *
 * Book value per unit = purchase price × (1 − घसारा दर)^वापर वर्षे, floored at the किमान अवशिष्ट
 * मूल्य %. साग/मूल्यवान लाकूड is valued at market rate and the higher of the two is carried;
 * संगणक sold to staff after 5 years carry the 500/100 (5%) concession price.
 *
 * Committee rows, material rows and uploaded scans stay on the device in this tool's own
 * IndexedDB store; nothing leaves the phone.
 */
@Composable
fun NirlekhanGhasaraScreen(navController: NavController) {
    WebToolScreen(
        navController = navController,
        titleMr = "निर्लेखन घसारा",
        icon = Icons.Filled.Inventory2,
        asset = "nirlekhan_ghasara.html",
        origin = "https://nirlekhan.local/",
        printJobName = "Nirlekhan_Ahwal",
        // दोन संदर्भ शासन निर्णय:
        //  १) सुधारित वित्तीय अधिकार, दि. ११.०८.२०२६ — निर्लेखनाचे वित्तीय अधिकार व मर्यादा
        //     (मुंबई वित्तीय नियम १९५९, नियम १४६ खालील अ.क्र. २० ते २७).
        //  २) शा.प. क्र. डीएफपी-१०१६/प्र.क्र.०७/१६/विनियम, दि. २२ जून २०१६ — निरुपयोगी भांडार
        //     वस्तू, यंत्रसामग्री व वाहनांच्या लिलावाने विक्रीची व्यवस्था.
        attachedPdfAssets = listOf("va_revised_2026.pdf", "nirlekhan_lilav_2016.pdf"),
    )
}
