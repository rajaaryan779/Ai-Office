package com.officerdiary.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DirectionsBoat
import androidx.compose.material.icons.filled.EmojiPeople
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Factory
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Hiking
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RequestPage
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector

data class Department(
    val id: String,
    val nameMr: String,
    val nameEn: String,
    val icon: ImageVector,
)

val MaharashtraDepartments: List<Department> = listOf(
    Department("gad", "सामान्य प्रशासन विभाग", "General Administration", Icons.Filled.AccountBalance),
    Department("home", "गृह विभाग", "Home", Icons.Filled.LocalPolice),
    Department("finance", "वित्त विभाग", "Finance", Icons.Filled.RequestPage),
    Department("planning", "नियोजन विभाग", "Planning", Icons.Filled.MenuBook),
    Department("revenue", "महसूल विभाग", "Revenue", Icons.Filled.Landscape),
    Department("forests", "वने विभाग", "Forests", Icons.Filled.Forest),
    Department("rural", "ग्रामविकास विभाग", "Rural Development", Icons.Filled.Home),
    Department("panchayat", "पंचायत राज विभाग", "Panchayat Raj", Icons.Filled.Groups),
    Department("urban", "नगर विकास विभाग", "Urban Development", Icons.Filled.Apartment),
    Department("pwd", "सार्वजनिक बांधकाम विभाग", "Public Works", Icons.Filled.Engineering),
    Department("water_res", "जलसंपदा विभाग", "Water Resources", Icons.Filled.WaterDrop),
    Department("water_supply", "पाणीपुरवठा व स्वच्छता विभाग", "Water Supply & Sanitation", Icons.Filled.Build),
    Department("agri", "कृषी विभाग", "Agriculture", Icons.Filled.Agriculture),
    Department("animal", "पशुसंवर्धन, दुग्ध व मत्स्यविकास विभाग", "Animal Husbandry, Dairy & Fisheries", Icons.Filled.Pets),
    Department("coop", "सहकार, पणन व वस्त्रोद्योग विभाग", "Cooperation, Marketing & Textiles", Icons.Filled.Handshake),
    Department("industry", "उद्योग विभाग", "Industries", Icons.Filled.Factory),
    Department("energy", "ऊर्जा विभाग", "Energy", Icons.Filled.Bolt),
    Department("labour", "कामगार विभाग", "Labour", Icons.Filled.Work),
    Department("school_edu", "शालेय शिक्षण व क्रीडा विभाग", "School Education & Sports", Icons.Filled.SportsCricket),
    Department("higher_edu", "उच्च व तंत्र शिक्षण विभाग", "Higher & Technical Education", Icons.Filled.School),
    Department("med_edu", "वैद्यकीय शिक्षण व औषधी द्रव्ये विभाग", "Medical Education & Drugs", Icons.Filled.Science),
    Department("health", "सार्वजनिक आरोग्य विभाग", "Public Health", Icons.Filled.LocalHospital),
    Department("wcd", "महिला व बाल विकास विभाग", "Women & Child Development", Icons.Filled.ChildCare),
    Department("sjsa", "सामाजिक न्याय व विशेष सहाय्य विभाग", "Social Justice", Icons.Filled.Balance),
    Department("tribal", "आदिवासी विकास विभाग", "Tribal Development", Icons.Filled.EmojiPeople),
    Department("obc", "इतर मागास बहुजन कल्याण विभाग", "OBC, SBC, VJNT Welfare", Icons.Filled.HealthAndSafety),
    Department("minority", "अल्पसंख्याक विकास विभाग", "Minority Development", Icons.Filled.Public),
    Department("tourism", "पर्यटन विभाग", "Tourism", Icons.Filled.TravelExplore),
    Department("culture", "सांस्कृतिक कार्य विभाग", "Cultural Affairs", Icons.Filled.MenuBook),
    Department("env", "पर्यावरण व वातावरणीय बदल विभाग", "Environment & Climate Change", Icons.Filled.Park),
    Department("transport", "परिवहन व बंदरे विभाग", "Transport & Ports", Icons.Filled.DirectionsBoat),
    Department("food", "अन्न, नागरी पुरवठा व ग्राहक संरक्षण विभाग", "Food, Civil Supplies", Icons.Filled.Restaurant),
    Department("law", "विधि व न्याय विभाग", "Law & Judiciary", Icons.Filled.Gavel),
    Department("skill", "कौशल्य, रोजगार व उद्योजकता विभाग", "Skill Dev & Employment", Icons.Filled.Hiking),
    Department("info", "माहिती व जनसंपर्क महासंचालनालय", "Information & Public Relations", Icons.Filled.Campaign),
    Department("marathi", "मराठी भाषा विभाग", "Marathi Language", Icons.Filled.Translate),
)
