package com.officerdiary.tools

/**
 * अशासकीय (अनुदानित) महाविद्यालय — अनुदान निर्धारण तपासणी सूची.
 *
 * Verification checklist an audit/administrative officer works through when
 * determining (fixing) the grant-in-aid payable to a college: recognition and
 * sanction, sanctioned posts, individually-approved staff, salary and non-salary
 * grant, enrolment and fee income, accounts/audit, and the final grant computation.
 *
 * This is practitioner guidance, not an exhaustive statutory code — verify each
 * item against the sanction orders, the current Higher & Technical Education
 * Department GRs, the approved staffing pattern and the college's audited accounts.
 */
object CollegeGrantChecklist {

    val SECTIONS: List<ChecklistSection> = listOf(
        ChecklistSection(
            "sanction", "संस्था व मान्यता (Institution & Sanction)",
            listOf(
                "महाविद्यालयास सक्षम प्राधिकाऱ्याची (शासन / विद्यापीठ / UGC / AICTE) मान्यता असून ती चालू आहे का?",
                "अनुदान तत्त्वावरील मान्यता आदेश व अनुदानाचा टप्पा (१००% / अंशतः) संचिकेत आहे का?",
                "संस्थेची नोंदणी (धर्मादाय आयुक्त / संस्था नोंदणी) व घटना (constitution) वैध आहे का?",
                "मान्यताप्राप्त अभ्यासक्रम, तुकड्या (divisions) व प्रवेश क्षमता (intake) आदेशाशी जुळतात का?",
                "स्थानिक व्यवस्थापन समिती (LMC) / नियामक मंडळ विहित रचनेनुसार कार्यरत आहे का?",
            ),
        ),
        ChecklistSection(
            "posts", "मंजूर पदे व आकृतिबंध (Sanctioned Posts & Staffing Pattern)",
            listOf(
                "शिक्षक व शिक्षकेतर पदांचा मंजूर आकृतिबंध शासन आदेशानुसार आहे का?",
                "विद्यार्थी–शिक्षक प्रमाण व तुकडीनिहाय पदे विहित निकषात आहेत का?",
                "कार्यरत पदे मंजूर पदांपेक्षा जास्त नाहीत ना; अतिरिक्त (surplus) पदे स्वतंत्र दर्शवली का?",
                "रिक्त पदांवर वेतन अनुदान मागितलेले नाही ना (रिक्त पदांचे वेतन अपात्र)?",
                "पदभरतीस विहित मान्यता — बिंदुनामावली / रोस्टर व आरक्षण — घेतली आहे का?",
            ),
        ),
        ChecklistSection(
            "staff", "कर्मचारी मान्यता व सेवा अभिलेख (Staff Approval & Records)",
            listOf(
                "प्रत्येक कर्मचाऱ्याची वैयक्तिक मान्यता (individual approval) सक्षम प्राधिकाऱ्याकडून आहे का?",
                "शैक्षणिक अर्हता, NET / SET / Ph.D. व नियुक्ती निकष पूर्ण करतात का?",
                "सेवापुस्तक (service book) अद्ययावत, पडताळलेले व वेतननिश्चिती नोंदींसह आहे का?",
                "वेतननिश्चिती (pay fixation) विहित नियमांनुसार व पडताळणीसह आहे का?",
                "रजा, वेतनवाढ, निलंबन / गैरहजेरी कालावधीच्या नोंदी अचूक आहेत का?",
            ),
        ),
        ChecklistSection(
            "salary", "वेतन अनुदान व देयके (Salary Grant & Pay Bills)",
            listOf(
                "वेतन देयके मंजूर वेतनश्रेणी, महागाई भत्ता व अनुज्ञेय भत्त्यांनुसार तयार आहेत का?",
                "प्रत्यक्ष कार्यरत कालावधीसाठीच वेतन अनुदान मागितले आहे का (गैरहजेरी वजा)?",
                "भ.नि.नि. / DCPS-NPS वर्गणी व शासन हिस्सा योग्य कपात व जमा झाला आहे का?",
                "आयकर, व्यवसाय कर व इतर वैध कपाती केल्या आहेत का?",
                "मागील अनुदानाशी ताळमेळ (reconciliation) करून दुबार प्रदान टाळले आहे का?",
            ),
        ),
        ChecklistSection(
            "nonsalary", "वेतनेतर अनुदान (Non-Salary / Maintenance Grant)",
            listOf(
                "वेतनेतर अनुदान मंजूर निकष / सूत्रानुसार (विद्यार्थी संख्या आधारित) मागितले आहे का?",
                "खर्चाची देयके, कोटेशन / निविदा व भांडार नोंदी (stock register) उपलब्ध आहेत का?",
                "ग्रंथालय, प्रयोगशाळा साहित्य व नियतकालिक खर्च नियमानुसार आहे का?",
                "अनुदानाचा विनियोग विहित बाबींवरच झाला असून उपयोगिता प्रमाणपत्र (UC) आहे का?",
                "शिल्लक / न वापरलेले अनुदान परत अथवा पुढील वर्षी समायोजित केले आहे का?",
            ),
        ),
        ChecklistSection(
            "enrolment", "विद्यार्थी संख्या व शुल्क (Enrolment & Fees)",
            listOf(
                "मान्य विद्यार्थी संख्या (approved strength) पटपडताळणी / नोंदणीशी जुळते का?",
                "वर्ग / तुकडीनिहाय हजेरी व नोंदणी अभिलेख उपलब्ध व अचूक आहेत का?",
                "विहित शुल्क आकारणी, पावत्या व शुल्क जमा (fee receipts) नोंदवले आहेत का?",
                "शिष्यवृत्ती / फ्रीशिप / EBC लाभार्थी याद्या व प्रतिपूर्ती ताळमेळात आहेत का?",
                "शुल्करूपी व इतर उत्पन्न अनुदान गणनेतून वजा (deducted) केले आहे का?",
            ),
        ),
        ChecklistSection(
            "accounts", "लेखे, लेखापरीक्षण व अभिलेख (Accounts, Audit & Records)",
            listOf(
                "स्वतंत्र बँक खाते, कॅशबुक व लेजर अद्ययावत आहेत का?",
                "वार्षिक लेखे लेखापरीक्षित असून लेखापरीक्षण आक्षेपांची पूर्तता केली आहे का?",
                "उत्पन्न-खर्च विवरण व ताळेबंद (balance sheet) संचिकेत आहेत का?",
                "मालमत्ता / जडवस्तू नोंदवही (dead stock register) व भौतिक पडताळणी झाली आहे का?",
                "मागील निरीक्षण / चौकशी अहवालातील आक्षेप निकाली काढले आहेत का?",
            ),
        ),
        ChecklistSection(
            "determination", "अनुदान निर्धारण व प्रमाणपत्र (Grant Determination & Certification)",
            listOf(
                "अनुदान गणना पत्रक (grant computation statement) सूत्र / निकषानुसार अचूक आहे का?",
                "एकूण मान्य खर्च वजा संस्थेचे उत्पन्न = देय अनुदान — हे गणित तपासले आहे का?",
                "अतिप्रदान / कमी प्रदान (excess / short) ओळखून समायोजन प्रस्तावित केले आहे का?",
                "देय अनुदानाचे प्रमाणपत्र व शिफारस सक्षम स्तरावर स्वाक्षरीत आहे का?",
                "अनुदान वितरण BEAMS / कोषागार प्रणालीद्वारे विहित लेखाशीर्षकाखाली आहे का?",
            ),
        ),
    )
}
