package com.officerdiary.tools

/**
 * Audit checklist for civil works — measurement book, estimate, curing and the
 * technical/financial audit of cement-concrete roads, other roads and general
 * construction. This is practitioner guidance for auditors/engineers, not an
 * exhaustive statutory code; verify against the sanctioned estimate, the relevant
 * IS/IRC codes, the DSR and the current PWD specifications for the actual work.
 */

data class ChecklistSection(
    val id: String,
    val titleMr: String,
    val items: List<String>,
)

object AuditChecklist {

    val SECTIONS: List<ChecklistSection> = listOf(
        ChecklistSection(
            "estimate", "अंदाजपत्रक व मंजुरी (Estimate & Sanction)",
            listOf(
                "प्रशासकीय मान्यता (A.A.) व तांत्रिक मान्यता (T.S.) घेतली आहे का — रकमेच्या मर्यादेत?",
                "अंदाजपत्रकातील दर चालू जिल्हा दरसूची (DSR) नुसार आहेत का?",
                "कामाची निविदा प्रक्रिया (e-tender) नियमानुसार व स्पर्धात्मक आहे का?",
                "कामाचे प्रमाण (quantities) व तपशील प्रत्यक्ष स्थळाशी जुळतात का?",
                "अंदाजपत्रकाबाहेरील/जादा बाबींसाठी सुधारित मंजुरी घेतली आहे का?",
                "भूसंपादन, वृक्षतोड परवानगी, उपयुक्तता स्थलांतर (utility shifting) पूर्ण आहे का?",
            ),
        ),
        ChecklistSection(
            "mb", "मोजमाप पुस्तक (Measurement Book — MB)",
            listOf(
                "MB क्रमांकित व नोंदणीकृत आहे का; पाने फाटलेली/कोरी सोडलेली नाहीत ना?",
                "मोजमापे शाई ने, खाडाखोड न करता नोंदवली आहेत का (दुरुस्ती आद्याक्षरांसह)?",
                "प्रत्येक नोंदीस दिनांक, स्थळ व कामाचे वर्णन आहे का?",
                "गोषवारा (abstract) व देयकातील रक्कम MB मधील मोजमापाशी जुळते का?",
                "वरिष्ठ अधिकाऱ्याने विहित प्रमाणात चाचणी-तपासणी (test check) केली आहे का?",
                "लपणाऱ्या कामांची (foundation, sub-base) नोंद झाकण्यापूर्वी घेतली आहे का?",
                "एकाच बाबीचे दुबार प्रदान (double payment) होत नाही ना — मागील देयकाशी ताळमेळ?",
            ),
        ),
        ChecklistSection(
            "materials", "साहित्य व चाचण्या (Materials & Tests)",
            listOf(
                "सिमेंट/पोलाद अधिकृत स्रोताकडून; उत्पादक चाचणी प्रमाणपत्रे (test certificates) आहेत का?",
                "गौण खनिजांवर (खडी, मुरूम, रेती, वाळू) स्वामित्वधन (royalty) भरल्याच्या पावत्या आहेत का?",
                "काँक्रीट घनमूल्य चाचणी — घनमापन (cube) ७ व २८ दिवस — अहवाल संचिकेत आहेत का?",
                "साहित्य चाचणी शुल्क (testing charges) देयकातून वसूल केले आहे का?",
                "एकत्रीकरण (aggregate) श्रेणी, पाणी-सिमेंट गुणोत्तर व स्लंप विहित मर्यादेत आहे का?",
            ),
        ),
        ChecklistSection(
            "cc_road", "सिमेंट काँक्रीट रस्ता (Cement Concrete Road)",
            listOf(
                "थरांची रचना — GSB → DLC → PQC — व प्रत्येक थराची जाडी विहित आहे का?",
                "PQC काँक्रीट श्रेणी (साधारण M30/M40) व मिश्रण अभिकल्प (mix design) मंजूर आहे का?",
                "घनमापन सामर्थ्य (cube strength) ७ दिवस व २८ दिवस विहित मूल्याइतके आहे का?",
                "सांधे — आकुंचन (contraction), प्रसरण (expansion) व बांधणी (construction) सांधे योग्य अंतरावर?",
                "डॉवेल बार व टाय बार आकार, अंतर व संरेखन (alignment) रेखाचित्रानुसार आहेत का?",
                "पृष्ठभाग पोत (texturing) व सांध्यांचे सीलिंग (joint sealing) केले आहे का?",
                "जाडी (thickness) व समतलता (level) core/level नोंदींनी तपासली आहे का?",
            ),
        ),
        ChecklistSection(
            "curing", "क्युरिंग कालावधी (Curing Period)",
            listOf(
                "सिमेंट काँक्रीट रस्ता (PQC): किमान १४ दिवस सतत ओले क्युरिंग / क्युरिंग कंपाऊंड.",
                "RCC / काँक्रीट बांधकाम: किमान ७ दिवस (OPC) ओले क्युरिंग; पाणी साचवून/ओल्या गोणपाटाने.",
                "क्युरिंग नोंदी (दिनांक, पद्धत) कार्यस्थळ नोंदवहीत आहेत का?",
                "क्युरिंग पूर्ण होईपर्यंत वाहतूक/भार दिलेला नाही ना?",
                "पाणी क्युरिंगसाठी स्वच्छ व पुरेसे उपलब्ध होते का?",
            ),
        ),
        ChecklistSection(
            "other_road", "इतर रस्ते (Bituminous / WBM / खडी रस्ता)",
            listOf(
                "थर — sub-grade, GSB, WMM/WBM, DBM, bituminous surfacing — जाडीसह विहित आहेत का?",
                "संकोचन (compaction) घनता व field density चाचणी अहवाल आहेत का?",
                "डांबर (bitumen) प्रमाण व श्रेणी विहित आहे का; तापमान नियंत्रण नोंदी?",
                "camber, super-elevation व रस्ता रुंदी रेखाचित्रानुसार आहे का?",
                "बाजूपट्टी (shoulder), गटार व cross-drainage कामे पूर्ण आहेत का?",
            ),
        ),
        ChecklistSection(
            "general", "सर्वसाधारण बांधकाम (General Construction / RCC)",
            listOf(
                "RCC श्रेणी (M20/M25 इ.) व मिश्रण अभिकल्प रेखाचित्रानुसार आहे का?",
                "लोखंड (reinforcement) व्यास, संख्या, अंतर व आच्छादन (cover) रेखाचित्रानुसार आहे का?",
                "फॉर्मवर्क (शटरिंग) संरेखन, आधार व काढण्याचा कालावधी योग्य आहे का?",
                "विटकाम/गिलावा जाडी, ओळंबा (plumb) व सांधे विहित आहेत का?",
                "जलरोधन (water-proofing), plinth protection व anti-termite उपचार केले का?",
                "पूर्णत्व प्रमाणपत्र (completion certificate) व as-built रेखाचित्रे आहेत का?",
            ),
        ),
        ChecklistSection(
            "financial", "वित्तीय / अभिलेख लेखापरीक्षण (Financial & Record Audit)",
            listOf(
                "देयकातील दर मंजूर अंदाजपत्रक/DSR नुसार आहेत का — जादा दर नाहीत ना?",
                "अंदाजपत्रकापेक्षा जादा खर्चासाठी विचलन विवरण (deviation statement) व मंजुरी आहे का?",
                "सुरक्षा अनामत (security deposit) व अनामत रक्कम (retention) योग्य वसूल/परत केली का?",
                "आयकर, GST, रॉयल्टी, कामगार उपकर (labour cess) कपाती नियमानुसार केल्या का?",
                "मुदतवाढ/दंड (delay penalty / LD) लागू व नोंदवला आहे का?",
                "देयक क्रम — प्रथम/चालू/अंतिम — व मागील देयकांशी ताळमेळ योग्य आहे का?",
            ),
        ),
    )
}
