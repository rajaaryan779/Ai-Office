package com.officerdiary.tools

/**
 * GPF नियम (भविष्य निर्वाह निधी) — Maharashtra Government Rules
 * Rules, Advances, Required Documents, and Proposal Format
 */

// ════════════════════════════════════════════════════════════════════════════
// GPF ADVANCES (GPF उपलब्धीतून अग्रिम)
// ════════════════════════════════════════════════════════════════════════════

enum class GpfAdvanceType(
    val labelMr: String,
    val maxPercentOfBalance: Int,
    val repaymentYears: Int,
    val reasonMr: String,
) {
    // आवास अग्रिम — Home advance for purchase/construction/repair
    HOME(
        labelMr = "आवास अग्रिम",
        maxPercentOfBalance = 50,
        repaymentYears = 15,
        reasonMr = "घर खरेदी, बांधकाम, दुरुस्ती हेतू",
    ),

    // शिक्षा अग्रिम — Educational advance for self/dependent
    EDUCATION(
        labelMr = "शिक्षा अग्रिम",
        maxPercentOfBalance = 25,
        repaymentYears = 5,
        reasonMr = "स्वतःसाठी किंवा आश्रित सदस्यासाठी शिक्षा खर्च",
    ),

    // चिकित्सा अग्रिम — Medical advance for self/dependent family
    MEDICAL(
        labelMr = "चिकित्सा अग्रिम",
        maxPercentOfBalance = 25,
        repaymentYears = 5,
        reasonMr = "स्वतःसाठी किंवा कुटुंबीयांसाठी गंभीर रोग उपचार",
    ),

    // विवाह अग्रिम — Marriage advance for self/child/sibling
    MARRIAGE(
        labelMr = "विवाह अग्रिम",
        maxPercentOfBalance = 20,
        repaymentYears = 3,
        reasonMr = "स्वतः, मुलीचा किंवा भावंडांचा विवाह",
    ),

    // वाहन अग्रिम — Vehicle purchase advance
    VEHICLE(
        labelMr = "वाहन अग्रिम",
        maxPercentOfBalance = 30,
        repaymentYears = 7,
        reasonMr = "वाहन खरेदी (दुचाकी, चारचाकी, मोटारसायकल)",
    ),

    // भूमि खरेदी अग्रिम — Land purchase advance
    LAND_PURCHASE(
        labelMr = "भूमि खरेदी अग्रिम",
        maxPercentOfBalance = 35,
        repaymentYears = 10,
        reasonMr = "नागरी/ग्रामीण भूमी खरेदी",
    ),

    // व्यक्तिगत अग्रिम — Personal emergency advance
    PERSONAL(
        labelMr = "व्यक्तिगत अग्रिम",
        maxPercentOfBalance = 15,
        repaymentYears = 2,
        reasonMr = "व्यक्तिगत आर्थिक कठिणाई, विवाह उपहार इ.",
    ),

    // परिवार कल्याण अग्रिम — Family welfare advance
    FAMILY_WELFARE(
        labelMr = "कुटुंब कल्याण अग्रिम",
        maxPercentOfBalance = 20,
        repaymentYears = 3,
        reasonMr = "कुटुंबीय सदस्याचे साहित्य क्रय, ईत्यादी",
    ),
}

data class GpfAdvance(
    val type: GpfAdvanceType,
    val requestDateMr: String,        // "15 जानेवारी 2025"
    val maxAllowedAmount: Long,
    val appliedAmount: Long,
    val approvedAmount: Long? = null,
    val sanctionedDateMr: String? = null,
    val repaymentSchedule: List<RepaymentInstallment> = emptyList(),
)

data class RepaymentInstallment(
    val monthMr: String,
    val monthIndex: Int,
    val principalAmount: Long,
    val interestRate: Double = 0.0,  // Usually 0% for GPF advances
    val installmentAmount: Long,
    val balanceAfter: Long,
)

// ════════════════════════════════════════════════════════════════════════════
// REQUIRED DOCUMENTS FOR EACH ADVANCE TYPE
// ════════════════════════════════════════════════════════════════════════════

data class RequiredDocument(
    val documentMr: String,           // "सारांश कार्य पत्र (एडी/डीओ द्वारा)"
    val descriptionMr: String,        // Purpose/why needed
    val isOriginal: Boolean = false,  // True if original needed, false if xerox
    val remarks: String? = null,      // Special notes
)

object GpfDocumentRequirements {
    /**
     * आवास अग्रिम — Home Advance Documents
     */
    val HOME_ADVANCE_DOCS = listOf(
        RequiredDocument(
            documentMr = "आवेदन पत्र",
            descriptionMr = "संबंधित ग्रामीण/नगर मुख्यालयास सादर",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "सारांश कार्य पत्र",
            descriptionMr = "एडी/डीओ द्वारे प्रमाणित",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "मालमत्तेचे कागदपत्र",
            descriptionMr = "7-12, रजिस्ट्रार रेकॉर्ड किंवा खरेदी करारनामा",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "मूल्यांकन प्रमाणपत्र",
            descriptionMr = "प्राधिकृत मूल्यांकक/डीओ द्वारे",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "GPF खाते विवरण",
            descriptionMr = "शेवटचे 6 महिने",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "वेतन पत्र",
            descriptionMr = "शेवटचे 2 महिने",
            isOriginal = false,
        ),
    )

    /**
     * शिक्षा अग्रिम — Education Advance Documents
     */
    val EDUCATION_ADVANCE_DOCS = listOf(
        RequiredDocument(
            documentMr = "आवेदन पत्र",
            descriptionMr = "संबंधित ग्रामीण/नगर मुख्यालयास सादर",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "शिक्षा संस्थेचे प्रवेश पत्र",
            descriptionMr = "कोर्स विवरण सह",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "अनुमोदित शुल्क संरचना",
            descriptionMr = "संस्थेतून मुद्रांकित",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "अधिकृत मूल्यांकन प्रमाणपत्र",
            descriptionMr = "डीओ किंवा प्रशासकीय अधिकार्यांचे",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "GPF खाते विवरण",
            descriptionMr = "शेवटचे 3 महिने",
            isOriginal = false,
        ),
    )

    /**
     * चिकित्सा अग्रिम — Medical Advance Documents
     */
    val MEDICAL_ADVANCE_DOCS = listOf(
        RequiredDocument(
            documentMr = "आवेदन पत्र",
            descriptionMr = "चिकित्सा विवरण सह",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "रोग निदान प्रमाणपत्र",
            descriptionMr = "सरकारी/मान्यता प्राप्त रुग्णालयाचे",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "उपचार योजना",
            descriptionMr = "डाक्टर/रुग्णालयाचा अनुमान",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "आर्थिक अक्षमता प्रमाणपत्र",
            descriptionMr = "पोलीस तहसीलदार/तलाठीचे",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "GPF खाते विवरण",
            descriptionMr = "शेवटचे 2 महिने",
            isOriginal = false,
        ),
    )

    /**
     * विवाह अग्रिम — Marriage Advance Documents
     */
    val MARRIAGE_ADVANCE_DOCS = listOf(
        RequiredDocument(
            documentMr = "आवेदन पत्र",
            descriptionMr = "विवाह तारीख आणि संबंधांची माहिती सह",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "जन्म प्रमाणपत्र",
            descriptionMr = "विवाह होणाऱ्या व्यक्तीचे",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "विवाह कार्ड/निमंत्रण",
            descriptionMr = "तारीख आणि स्थानाचे पुरावे",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "खर्चाचा अनुमान",
            descriptionMr = "विस्तृत तुकडावारी खर्च",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "सारांश कार्य पत्र",
            descriptionMr = "एडी/डीओ द्वारे प्रमाणित",
            isOriginal = false,
        ),
    )

    /**
     * वाहन अग्रिम — Vehicle Advance Documents
     */
    val VEHICLE_ADVANCE_DOCS = listOf(
        RequiredDocument(
            documentMr = "आवेदन पत्र",
            descriptionMr = "वाहन विवरण (प्रकार, मॉडेल) सह",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "वाहन विक्रय करार",
            descriptionMr = "खरेदी करारनामा/चेलान",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "मूल्य प्रमाणपत्र",
            descriptionMr = "अधिकृत डीलर/मूल्यांकक द्वारे",
            isOriginal = true,
        ),
        RequiredDocument(
            documentMr = "ऋण/एक्सचेंज प्रस्ताव",
            descriptionMr = "बँक ऋणाचा मागणी पत्र (जर लागू असेल)",
            isOriginal = false,
        ),
        RequiredDocument(
            documentMr = "GPF खाते विवरण",
            descriptionMr = "शेवटचे 3 महिने",
            isOriginal = false,
        ),
    )

    fun documentsFor(advanceType: GpfAdvanceType): List<RequiredDocument> = when (advanceType) {
        GpfAdvanceType.HOME -> HOME_ADVANCE_DOCS
        GpfAdvanceType.EDUCATION -> EDUCATION_ADVANCE_DOCS
        GpfAdvanceType.MEDICAL -> MEDICAL_ADVANCE_DOCS
        GpfAdvanceType.MARRIAGE -> MARRIAGE_ADVANCE_DOCS
        GpfAdvanceType.VEHICLE -> VEHICLE_ADVANCE_DOCS
        GpfAdvanceType.LAND_PURCHASE -> HOME_ADVANCE_DOCS // Similar to home
        GpfAdvanceType.PERSONAL -> listOf(
            RequiredDocument(
                documentMr = "आवेदन पत्र",
                descriptionMr = "व्यक्तिगत कठिणाई विवरण सह",
                isOriginal = true,
            ),
            RequiredDocument(
                documentMr = "सारांश कार्य पत्र",
                descriptionMr = "एडी/डीओ द्वारे",
                isOriginal = false,
            ),
        )
        GpfAdvanceType.FAMILY_WELFARE -> listOf(
            RequiredDocument(
                documentMr = "आवेदन पत्र",
                descriptionMr = "वस्तूचा विवरण सह",
                isOriginal = true,
            ),
            RequiredDocument(
                documentMr = "खरेदी बिल/अनुमान",
                descriptionMr = "खरेदीची योजना सह",
                isOriginal = false,
            ),
        )
    }
}

// ════════════════════════════════════════════════════════════════════════════
// GPF ADVANCE PROPOSAL FORMAT (स्वरूप)
// ════════════════════════════════════════════════════════════════════════════

data class GpfAdvanceProposal(
    // उपस्थिति विवरण
    val employeeNameMr: String,
    val designationMr: String,
    val departmentMr: String,
    val gpfAccountNo: String,
    val currentBalanceLakhs: String,  // "₹ 5,50,000"

    // अग्रिमाचा विवरण
    val advanceType: GpfAdvanceType,
    val purposeMr: String,            // विस्तृत उद्देश्य
    val requestedAmountStr: String,   // "₹ 2,50,000"
    val maxAllowedStr: String,        // "₹ 2,75,000 (50% of balance)"

    // परिस्थिती विवरण
    val reasonForAdvanceMr: String,   // "घर खरेदीसाठी आर्थिक मदत आवश्यक आहे..."
    val urgencyMr: String,            // "तत्काल", "सामान्य", "वर्षाचे अंत"

    // अनुमोदन मार्ग
    val recommendedBy: String,        // "विभाग अधिकारी"
    val approverName: String,         // "डायरेक्टर / जिल्हा अधिकारी"

    // अपेक्षित परिणाम
    val expectedSanctionDate: String, // "30 दिवसांमध्ये"
    val repaymentTermsMonths: Int,
    val monthlyInstallmentEstimate: String,
)

object GpfProposalTemplate {
    /**
     * Generate a formatted Marathi proposal string for GPF Advance Request
     */
    fun formatProposal(proposal: GpfAdvanceProposal): String {
        return buildString {
            appendLine("═══════════════════════════════════════════════════════════════════════════")
            appendLine("          भविष्य निर्वाह निधी (GPF) अग्रिम अर्ज")
            appendLine("═══════════════════════════════════════════════════════════════════════════")
            appendLine()
            appendLine("१. कर्मचारी विवरण")
            appendLine("─────────────────────────────────────────────────────────────────────────")
            appendLine("नाव                    : ${proposal.employeeNameMr}")
            appendLine("पद / पोस्ट              : ${proposal.designationMr}")
            appendLine("विभाग / कार्यालय      : ${proposal.departmentMr}")
            appendLine("GPF खाता क्रमांक       : ${proposal.gpfAccountNo}")
            appendLine("सद्य शिल्लक            : ${proposal.currentBalanceLakhs}")
            appendLine()
            appendLine("२. अग्रिमाचा विवरण")
            appendLine("─────────────────────────────────────────────────────────────────────────")
            appendLine("अग्रिमाचा प्रकार        : ${proposal.advanceType.labelMr}")
            appendLine("अधिकृत कारण            : ${proposal.advanceType.reasonMr}")
            appendLine("विस्तृत उद्देश्य        : ${proposal.purposeMr}")
            appendLine()
            appendLine("३. आर्थिक विवरण")
            appendLine("─────────────────────────────────────────────────────────────────────────")
            appendLine("मागितलेली रक्कम        : ${proposal.requestedAmountStr}")
            appendLine("अधिकृत कमाल रक्कम      : ${proposal.maxAllowedStr}")
            appendLine("परिस्थिती              : ${proposal.reasonForAdvanceMr}")
            appendLine("तातकाळीपणा             : ${proposal.urgencyMr}")
            appendLine()
            appendLine("४. अनुमोदन प्रक्रिया")
            appendLine("─────────────────────────────────────────────────────────────────────────")
            appendLine("शिफारश करणारे          : ${proposal.recommendedBy}")
            appendLine("अनुमोदन अधिकारी        : ${proposal.approverName}")
            appendLine("अपेक्षित निर्णय        : ${proposal.expectedSanctionDate}")
            appendLine()
            appendLine("५. परिशोधन अटी")
            appendLine("─────────────────────────────────────────────────────────────────────────")
            appendLine("कालावधी                : ${proposal.repaymentTermsMonths} महिने")
            appendLine("मासिक हप्ता (अंदाजे)   : ${proposal.monthlyInstallmentEstimate}")
            appendLine("व्याज दर              : ०% (GPF अग्रिमांवर सामान्यतः ०%)")
            appendLine()
            appendLine("६. आवश्यक कागदपत्रे")
            appendLine("─────────────────────────────────────────────────────────────────────────")
            val docs = GpfDocumentRequirements.documentsFor(proposal.advanceType)
            docs.forEachIndexed { idx, doc ->
                appendLine("${idx + 1}. ${doc.documentMr}")
                appendLine("   → ${doc.descriptionMr} ${if (doc.isOriginal) "(मूळ)" else "(प्रत)"}")
            }
            appendLine()
            appendLine("═══════════════════════════════════════════════════════════════════════════")
            appendLine("नोंद: हा प्रस्ताव अजूनही अनुमोदनाअधीन आहे. अंतिम मंजूरी विभाग अधिकारींद्वारे")
            appendLine("═══════════════════════════════════════════════════════════════════════════")
        }
    }
}

// ════════════════════════════════════════════════════════════════════════════
// GPF RULES & GUIDELINES (GPF नियम)
// ════════════════════════════════════════════════════════════════════════════

object GpfRulesDb {
    val RULES_MARATHI = listOf(
        RuleMr(
            ruleMr = "₹5,00,000 वार्षिक मर्यादा",
            descriptionMr = "GPF खात्यात वर्षी ₹5,00,000 पर्यंत जमा केलेल्या रक्कमेवर व्याज मिळतो. या रक्कमेपेक्षा अधिक जमा केलेली रक्कम खाते शिल्लकमध्ये जमा होते परंतु व्याज मिळत नाही.",
        ),
        RuleMr(
            ruleMr = "आवास अग्रिमावर 50% मर्यादा",
            descriptionMr = "आवास अग्रिमांसाठी GPF शिल्लकच्या 50% पर्यंत अग्रिम घेता येते. उदा. ₹10 लक्ष शिल्लक असेल तर ₹5 लक्ष अग्रिम.",
        ),
        RuleMr(
            ruleMr = "शिक्षा व चिकित्सा अग्रिम - 25% मर्यादा",
            descriptionMr = "शिक्षा व चिकित्सा अग्रिमांसाठी GPF शिल्लकच्या 25% पर्यंत अग्रिम घेता येते.",
        ),
        RuleMr(
            ruleMr = "विवाह अग्रिमावर 20% मर्यादा",
            descriptionMr = "विवाह अग्रिमांसाठी GPF शिल्लकच्या 20% पर्यंत अग्रिम घेता येते. कार्यकर्तेचा, मुलीचा किंवा भावंडांचा विवाह या सर्वांसाठी लागू.",
        ),
        RuleMr(
            ruleMr = "परिशोधन कालावधी",
            descriptionMr = "आवास अग्रिम: 15 वर्ष; शिक्षा/चिकित्सा: 5 वर्ष; विवाह: 3 वर्ष; व्यक्तिगत: 2 वर्ष.",
        ),
        RuleMr(
            ruleMr = "शून्य व्याज दर",
            descriptionMr = "GPF अग्रिमांवर सामान्यतः कोणताही व्याज लागू होत नाही. परिशोधन केवळ मूळ रक्कमेचे होते.",
        ),
        RuleMr(
            ruleMr = "एकाच वेळी एक अग्रिम",
            descriptionMr = "कर्मचारी एकाच वेळी एकच प्रकारचे अग्रिम घेऊ शकतात. दुसरे अग्रिम घेण्यापूर्वी मागील अग्रिमचा परिशोधन पूर्ण केला पाहिजे.",
        ),
        RuleMr(
            ruleMr = "कार्यकाळाची अट",
            descriptionMr = "GPF अग्रिम घेण्यासाठी किमान ५ वर्ष सेवा काळ आवश्यक आहे.",
        ),
        RuleMr(
            ruleMr = "सेवानिवृत्तीपूर्वी परिशोधन",
            descriptionMr = "सेवानिवृत्तीच्या ६ महिन्यापूर्वी सर्व अग्रिमचा संपूर्ण परिशोधन केला पाहिजे.",
        ),
        RuleMr(
            ruleMr = "परिशोधन शिल्लकातून",
            descriptionMr = "अग्रिमचा परिशोधन वेतनातून थकबाकी म्हणून कापला जातो किंवा कार्यकर्ता स्वेच्छेने कोणताही वेळी परिशोधन करू शकतात.",
        ),
    )
}

data class RuleMr(
    val ruleMr: String,               // नियम शीर्षक
    val descriptionMr: String,        // नियमाचे विस्तृत विवरण
)
