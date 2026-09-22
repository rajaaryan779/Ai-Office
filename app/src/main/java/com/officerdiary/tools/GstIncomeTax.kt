package com.officerdiary.tools

import kotlin.math.roundToLong

/**
 * GST-Income Tax — शासकीय कार्यालयाने (आहरण व संवितरण अधिकारी / DDO) देयकातून करावयाच्या
 * कपाती: वस्तू व सेवा कर स्रोतकपात (GST TDS) व आयकर स्रोतकपात (Income Tax TDS).
 *
 * आधार — केंद्रीय वस्तू व सेवा कर अधिनियम, २०१७ (CGST Act) कलम ५१ व २४(vi);
 * आयकर अधिनियम, १९६१ — कलम १९२, १९४क (194C), १९४ञ (194J), १९४झ (194I), २०६एए (206AA).
 *
 * टीप: कलम ५१ चा २% दर व ₹२,५०,००० ची मर्यादा सन २०१८ पासून स्थिर आहे. आयकराचे दर व
 * मर्यादा मात्र प्रत्येक वित्त अधिनियमाने बदलू शकतात — चालू वित्तीय वर्षाच्या दराने पडताळणी करावी.
 */
/** एक आयकर विवरणपत्र प्रपत्र (ITR form) — कोणासाठी, कोणासाठी नाही. */
data class ItrForm(
    val code: String,
    val aliasMr: String,
    val aliasEn: String,
    val whoMr: String,
    val whoEn: String,
    val notMr: String,
    val notEn: String,
    /** शासकीय वेतनधारक कर्मचाऱ्यास सामान्यतः लागू होणारे प्रपत्र. */
    val forGovtEmployee: Boolean = false,
)

/** स्रोतकपात विवरणपत्र — नमुना व त्याची कार्यपद्धती. */
data class TdsReturn(
    val code: String,
    val titleMr: String,
    val purposeMr: String,
    val whoMr: String,
    val whenMr: String,
    /** क्रमवार कार्यपद्धती — पडद्यावर क्रमांकासह दाखवली जाते. */
    val stepsMr: List<String>,
    val penaltyMr: String,
    val noteMr: String = "",
)

data class TdsSection(
    val code: String,
    val titleMr: String,
    val rateMr: String,
    val thresholdMr: String,
    val noteMr: String = "",
)

object GstIncomeTax {

    // ── GST TDS — CGST Act कलम ५१ ──────────────────────────────────────────
    const val GST_RATE = 0.02                 // एकूण २%
    const val GST_THRESHOLD = 250_000L        // करारमूल्य (कर वगळून)

    val GST_RULES: List<Pair<String, String>> = listOf(
        "कोण कपात करणार?" to
            "शासकीय विभाग/आस्थापना, स्थानिक प्राधिकरण, शासकीय अभिकरण व अधिसूचित व्यक्ती " +
            "(CGST कलम ५१(१)). अशा कपातकर्त्यास GST नोंदणी बंधनकारक — कलम २४(vi).",
        "कपातीचा दर" to
            "एकूण २% — राज्यांतर्गत पुरवठ्यासाठी १% CGST + १% SGST; आंतरराज्य पुरवठ्यासाठी २% IGST.",
        "मर्यादा" to
            "एका करारांतर्गत पुरवठ्याचे एकूण मूल्य ₹२,५०,००० पेक्षा अधिक असेल तरच कपात. " +
            "हे मूल्य CGST, SGST, IGST, UTGST व उपकर वगळून धरावे.",
        "कपात केव्हा करू नये?" to
            "पुरवठादाराचे ठिकाण व पुरवठ्याचे ठिकाण हे प्राप्तकर्त्याच्या नोंदणी राज्यापेक्षा " +
            "वेगळ्या राज्यात असेल तर कपात करू नये (कलम ५१(१) परंतुक).",
        "भरणा" to "कपात केलेली रक्कम पुढील महिन्याच्या १० तारखेपर्यंत शासनाकडे जमा करावी.",
        "विवरणपत्र" to "GSTR-7 — पुढील महिन्याच्या १० तारखेपर्यंत.",
        "प्रमाणपत्र" to "GSTR-7A — कपातीचे प्रमाणपत्र पुरवठादारास उपलब्ध होते.",
        "विलंब शुल्क" to
            "GSTR-7 विलंबाने भरल्यास प्रतिदिन ₹१०० CGST + ₹१०० SGST; कमाल प्रत्येकी ₹५,०००.",
    )

    // ── आयकर TDS — आयकर अधिनियम, १९६१ ─────────────────────────────────────
    val IT_SECTIONS: List<TdsSection> = listOf(
        TdsSection("१९२", "वेतनावरील स्रोतकपात (Salary)",
            "सरासरी आयकर दराने", "करपात्र उत्पन्न मर्यादेपेक्षा अधिक असल्यास",
            "अंदाजित वार्षिक उत्पन्नावरील एकूण कराचे १२ समान हप्ते. विवरणपत्र — नमुना 24Q; " +
                "प्रमाणपत्र — नमुना १६."),
        TdsSection("१९४क (194C)", "कंत्राटदारास प्रदान (Contractors)",
            "१% — वैयक्तिक / हिं.अ.कु. (HUF)\n२% — कंपनी, भागीदारी संस्था व इतर",
            "एका प्रदानाची रक्कम ₹३०,००० पेक्षा अधिक, अथवा वर्षभरातील एकूण प्रदाने विहित मर्यादेपेक्षा अधिक",
            "शासकीय कार्यालयाच्या बांधकाम / पुरवठा / सेवा कंत्राटांच्या देयकांना हेच कलम लागू."),
        TdsSection("१९४ञ (194J)", "व्यावसायिक व तांत्रिक सेवा",
            "१०% — व्यावसायिक सेवा\n२% — तांत्रिक सेवा, कॉल सेंटर, रॉयल्टी (चित्रपट)",
            "वर्षभरात विहित मर्यादेपेक्षा अधिक प्रदान"),
        TdsSection("१९४झ (194I)", "भाडे (Rent)",
            "२% — यंत्रसामग्री / संयंत्र / उपकरणे\n१०% — जमीन, इमारत, फर्निचर",
            "वर्षभरात विहित मर्यादेपेक्षा अधिक भाडे"),
        TdsSection("२०६एए (206AA)", "स्थायी खाते क्रमांक (PAN) नसल्यास",
            "विहित दर किंवा २०% यापैकी जो अधिक असेल तो", "—",
            "पुरवठादाराचा PAN घेतल्याशिवाय देयक पारित करू नये."),
    )

    val IT_RULES: List<Pair<String, String>> = listOf(
        "भरणा" to
            "शासकीय कार्यालय — चलनाशिवाय (book adjustment) प्रदान असल्यास त्याच दिवशी; " +
            "अन्यथा पुढील महिन्याच्या ७ तारखेपर्यंत.",
        "त्रैमासिक विवरणपत्र" to
            "नमुना 24Q (वेतन) व 26Q (वेतनेतर) — तिमाही १: ३१ जुलै, तिमाही २: ३१ ऑक्टोबर, " +
            "तिमाही ३: ३१ जानेवारी, तिमाही ४: ३१ मे.",
        "प्रमाणपत्र" to "नमुना १६ (वेतन) — १५ जूनपर्यंत; नमुना १६अ (वेतनेतर) — तिमाही आधारावर.",
        "कलम ८९(१) सवलत" to "थकबाकी/आगाऊ वेतनावरील सवलतीसाठी नमुना १०ई भरणे आवश्यक.",
        "इतर उत्पन्न" to
            "कर्मचाऱ्याने कलम १९२(२ब) अन्वये इतर उत्पन्नाची घोषणा दिल्यास ते विचारात घ्यावे.",
    )

    // ── संयुक्त गणना — एकाच देयकावरील दोन्ही कपाती ─────────────────────────
    data class Deduction(
        val billAmount: Long,          // कर वगळून देयक रक्कम
        val gstApplicable: Boolean,
        val gstTds: Long,
        val cgst: Long,
        val sgst: Long,
        val igst: Long,
        val itRatePct: Double,
        val itTds: Long,
        val netPayable: Long,
    )

    /**
     * @param amount   देयकाची रक्कम (GST वगळून)
     * @param interState आंतरराज्य पुरवठा असल्यास true (२% IGST), अन्यथा १%+१%
     * @param itRatePct आयकर कपातीचा दर — १९४क साठी १% किंवा २%
     */
    fun compute(amount: Long, interState: Boolean, itRatePct: Double): Deduction {
        val gstApplies = amount > GST_THRESHOLD
        val gstTds = if (gstApplies) (amount * GST_RATE).roundToLong() else 0L
        val half = if (gstApplies) (amount * GST_RATE / 2).roundToLong() else 0L
        val itTds = (amount * itRatePct / 100.0).roundToLong()
        return Deduction(
            billAmount = amount,
            gstApplicable = gstApplies,
            gstTds = gstTds,
            cgst = if (gstApplies && !interState) half else 0L,
            sgst = if (gstApplies && !interState) half else 0L,
            igst = if (gstApplies && interState) gstTds else 0L,
            itRatePct = itRatePct,
            itTds = itTds,
            netPayable = amount - gstTds - itTds,
        )
    }

    // ── आयकर विवरणपत्र (ITR) प्रपत्रे ──────────────────────────────────────
    val ITR_FORMS: List<ItrForm> = listOf(
        ItrForm("ITR-1", "सहज", "Sahaj",
            whoMr = "निवासी (सामान्य निवासी) व्यक्ती — एकूण उत्पन्न ₹५० लाखांपर्यंत; वेतन/निवृत्तिवेतन, एक गृहमालमत्ता, इतर स्रोत (व्याज इ.) व शेती उत्पन्न ₹५,००० पर्यंत.",
            whoEn = "Resident individual with total income up to ₹50 lakh from salary/pension, one house property, other sources, and agricultural income up to ₹5,000.",
            notMr = "संचालक असल्यास; अनुक्रमित नसलेले समभाग धारण असल्यास; एकापेक्षा अधिक गृहमालमत्ता; व्यवसाय/धंदा उत्पन्न; भांडवली लाभ; परदेशी मालमत्ता/उत्पन्न; अनिवासी किंवा RNOR.",
            notEn = "Not for a company director, holder of unlisted equity shares, more than one house property, business/professional income, capital gains, foreign asset/income, or a non-resident / RNOR.",
            forGovtEmployee = true),
        ItrForm("ITR-2", "—", "—",
            whoMr = "व्यक्ती व हिंदू अविभक्त कुटुंब (HUF) — ज्यांना व्यवसाय किंवा धंद्यापासून उत्पन्न नाही. भांडवली लाभ, एकापेक्षा अधिक गृहमालमत्ता, परदेशी उत्पन्न/मालमत्ता, ₹५० लाखांवरील उत्पन्न, संचालकपद किंवा अनुक्रमित नसलेले समभाग असल्यास हेच प्रपत्र.",
            whoEn = "Individuals and HUFs not having income from business or profession — capital gains, more than one house property, foreign income/assets, income above ₹50 lakh, directorship or unlisted shares.",
            notMr = "व्यवसाय/धंद्यापासून उत्पन्न असल्यास वापरू नये.",
            notEn = "Not for those with business or professional income.",
            forGovtEmployee = true),
        ItrForm("ITR-3", "—", "—",
            whoMr = "व्यक्ती व HUF — ज्यांना मालकी/भागीदारी व्यवसाय किंवा व्यवसायापासून उत्पन्न आहे. वेतन, गृहमालमत्ता, भांडवली लाभ व इतर स्रोतांचे उत्पन्नही यात दाखविता येते.",
            whoEn = "Individuals and HUFs having income from a proprietary business or profession; may also include salary, house property, capital gains and other sources.",
            notMr = "व्यवसाय/धंदा नसल्यास ITR-1 किंवा ITR-2 वापरावे.",
            notEn = "Use ITR-1 or ITR-2 if there is no business or professional income."),
        ItrForm("ITR-4", "सुगम", "Sugam",
            whoMr = "निवासी व्यक्ती, HUF व भागीदारी संस्था (LLP वगळून) — अनुमानित उत्पन्न योजना कलम ४४एडी / ४४एडीए / ४४एई अंतर्गत; एकूण उत्पन्न ₹५० लाखांपर्यंत.",
            whoEn = "Resident individual, HUF and firm (other than LLP) opting for presumptive income under sections 44AD / 44ADA / 44AE, with total income up to ₹50 lakh.",
            notMr = "संचालक, अनुक्रमित नसलेले समभाग, परदेशी मालमत्ता/उत्पन्न, एकापेक्षा अधिक गृहमालमत्ता किंवा अनिवासी असल्यास वापरू नये.",
            notEn = "Not for a director, holder of unlisted shares, foreign asset/income, more than one house property, or a non-resident."),
        ItrForm("ITR-5", "—", "—",
            whoMr = "भागीदारी संस्था, मर्यादित दायित्व भागीदारी (LLP), व्यक्तिसंघ (AOP), व्यक्तिसमूह (BOI), सहकारी संस्था, स्थानिक प्राधिकरण व कृत्रिम विधिज्ञ व्यक्ती.",
            whoEn = "Firms, LLPs, AOPs, BOIs, co-operative societies, local authorities and artificial juridical persons.",
            notMr = "व्यक्ती, HUF, कंपनी व कलम १३९(४अ) ते (४ड) अंतर्गत विवरणपत्र भरणाऱ्यांनी वापरू नये.",
            notEn = "Not for individuals, HUFs, companies, or persons filing under sections 139(4A)-(4D)."),
        ItrForm("ITR-6", "—", "—",
            whoMr = "कंपन्या — कलम ११ अंतर्गत (धर्मादाय/धार्मिक प्रयोजनार्थ मालमत्तेपासूनचे उत्पन्न) सूट मागणाऱ्या कंपन्या वगळून. केवळ ई-फायलिंग, डिजिटल स्वाक्षरीसह.",
            whoEn = "Companies other than those claiming exemption under section 11; to be filed electronically with digital signature only.",
            notMr = "कलम ११ ची सूट मागणाऱ्या कंपन्यांनी ITR-7 वापरावे.",
            notEn = "Companies claiming section 11 exemption must use ITR-7."),
        ItrForm("ITR-7", "—", "—",
            whoMr = "कलम १३९(४अ), १३९(४ब), १३९(४क) व १३९(४ड) अंतर्गत विवरणपत्र भरणे बंधनकारक असलेल्या व्यक्ती/कंपन्या — विश्वस्त संस्था, राजकीय पक्ष, संशोधन संस्था, विद्यापीठे, महाविद्यालये इ.",
            whoEn = "Persons and companies required to file under sections 139(4A), (4B), (4C) and (4D) — trusts, political parties, research associations, universities and colleges.",
            notMr = "इतर करदात्यांनी वापरू नये.",
            notEn = "Not for other assessees."),
        ItrForm("ITR-V", "—", "—",
            whoMr = "पडताळणी प्रपत्र — विवरणपत्र डिजिटल स्वाक्षरीशिवाय भरले असल्यास, ई-फायलिंगच्या दिनांकापासून ३० दिवसांत ई-पडताळणी (आधार OTP / नेट बँकिंग / EVC) करावी किंवा स्वाक्षरीत ITR-V CPC, बेंगळुरू येथे पाठवावा.",
            whoEn = "Verification form — where the return is filed without a digital signature, e-verify (Aadhaar OTP / net banking / EVC) within 30 days of filing, or post the signed ITR-V to CPC, Bengaluru.",
            notMr = "पडताळणी न केल्यास विवरणपत्र दाखल न केल्यासारखे मानले जाते.",
            notEn = "An unverified return is treated as never having been filed.",
            forGovtEmployee = true),
        ItrForm("ITR-U", "अद्ययावत विवरणपत्र", "Updated Return",
            whoMr = "कलम १३९(८अ) अंतर्गत अद्ययावत विवरणपत्र — राहून गेलेले उत्पन्न दाखविण्यासाठी, अतिरिक्त कर भरून. तोटा वाढविण्यासाठी, कर दायित्व कमी करण्यासाठी किंवा परतावा वाढविण्यासाठी वापरता येत नाही.",
            whoEn = "Updated return under section 139(8A) to report omitted income on payment of additional tax. Cannot be used to increase a loss, reduce tax liability or increase a refund.",
            notMr = "शोध/जप्ती प्रकरणे व विहित अपवादांत वापरता येत नाही. मुदत व अतिरिक्त कराचे दर वित्त अधिनियमानुसार बदलतात — पडताळणी करावी.",
            notEn = "Not available in search/seizure and other prescribed cases. The time limit and additional-tax rates change with the Finance Act — verify."),
    )

    /** विवरणपत्र दाखल करण्याच्या मुदती व दंड. */
    val ITR_DUE_DATES: List<Triple<String, String, String>> = listOf(
        Triple("३१ जुलै", "31 July",
            "लेखापरीक्षण आवश्यक नसलेले करदाते — वेतनधारक, निवृत्तिवेतनधारक इ. (कलम १३९(१))"),
        Triple("३१ ऑक्टोबर", "31 October",
            "ज्यांची खाती लेखापरीक्षणास पात्र आहेत असे करदाते व भागीदार"),
        Triple("३० नोव्हेंबर", "30 November",
            "आंतरराष्ट्रीय व्यवहार / विनिर्दिष्ट देशांतर्गत व्यवहार — कलम ९२ई अहवाल आवश्यक"),
        Triple("३१ डिसेंबर", "31 December",
            "विलंबित विवरणपत्र — कलम १३९(४); सुधारित विवरणपत्र — कलम १३९(५)"),
    )

    val ITR_PENALTIES: List<Pair<String, String>> = listOf(
        "कलम २३४फ — विलंब शुल्क" to
            "मुदतीनंतर विवरणपत्र भरल्यास ₹५,०००; एकूण उत्पन्न ₹५ लाखांपेक्षा अधिक नसल्यास ₹१,०००.",
        "कलम २३४अ — व्याज" to "विवरणपत्र विलंबाने भरल्यास थकीत करावर दरमहा १% व्याज.",
        "कलम २३४ब / २३४क — व्याज" to
            "आगाऊ कर न भरल्यास किंवा कमी भरल्यास दरमहा १% व्याज (२३४ब), " +
            "हप्त्यांमध्ये कमी भरल्यास २३४क.",
        "पडताळणीची मुदत" to
            "ई-फायलिंगनंतर ३० दिवसांत पडताळणी न केल्यास विवरणपत्र अवैध ठरते.",
    )

    /**
     * स्वयंचलित निवड — उत्तरांवरून लागू ITR प्रपत्र सुचविते.
     * (शासकीय कर्मचाऱ्यांसाठी सामान्यतः ITR-1 किंवा ITR-2 लागू होते.)
     */
    fun suggestItr(
        hasBusiness: Boolean,
        presumptive: Boolean,
        capitalGains: Boolean,
        multipleHouses: Boolean,
        foreignAssets: Boolean,
        incomeAbove50L: Boolean,
        directorOrUnlisted: Boolean,
        nonResident: Boolean,
    ): Pair<String, String> {
        if (hasBusiness) {
            return if (presumptive && !capitalGains && !foreignAssets &&
                !incomeAbove50L && !directorOrUnlisted && !nonResident && !multipleHouses
            ) "ITR-4" to "अनुमानित उत्पन्न योजना (कलम ४४एडी/४४एडीए/४४एई) लागू असल्याने ITR-4 (सुगम)."
            else "ITR-3" to "व्यवसाय किंवा धंद्यापासून उत्पन्न असल्याने ITR-3."
        }
        val blockers = capitalGains || multipleHouses || foreignAssets ||
            incomeAbove50L || directorOrUnlisted || nonResident
        return if (blockers) "ITR-2" to
            "भांडवली लाभ / एकाहून अधिक गृहमालमत्ता / परदेशी मालमत्ता / ₹५० लाखांवरील उत्पन्न / " +
            "संचालकपद / अनिवासी यापैकी बाब लागू असल्याने ITR-1 वापरता येत नाही — ITR-2."
        else "ITR-1" to
            "वेतन/निवृत्तिवेतन, एक गृहमालमत्ता व इतर स्रोत; एकूण उत्पन्न ₹५० लाखांपर्यंत — ITR-1 (सहज)."
    }

    // ── TDS विवरणपत्रे — नमुना 24Q व 27A ──────────────────────────────────

    /**
     * स्रोतकपात विवरणपत्राची कार्यपद्धती.
     *
     * आहरण व संवितरण अधिकाऱ्याच्या दृष्टीने 24Q व 27A ही जोडी आहे: 24Q हे प्रत्यक्ष त्रैमासिक
     * विवरणपत्र, तर 27A हे त्यासोबत जोडावयाचे स्वाक्षरीत नियंत्रण-पत्रक. दोन्हींतील एकूण रकमा
     * तंतोतंत जुळल्या नाहीत तर विवरणपत्र नाकारले जाते — म्हणून दोन्ही एकत्रच ठेवली आहेत.
     */
    val TDS_RETURNS: List<TdsReturn> = listOf(
        TdsReturn(
            code = "नमुना 24Q",
            titleMr = "वेतनावरील स्रोतकपातीचे त्रैमासिक विवरणपत्र",
            purposeMr = "आयकर अधिनियम कलम १९२ अन्वये वेतनातून कापलेल्या कराचा त्रैमासिक तपशील " +
                "प्राप्तिकर विभागाला कळविण्यासाठी.",
            whoMr = "वेतन आहरित करणारा प्रत्येक आहरण व संवितरण अधिकारी — कर कापला नसला तरीही " +
                "TAN धारकाने विवरणपत्र भरणे अपेक्षित आहे.",
            whenMr = "तिमाही १ (एप्रिल–जून): ३१ जुलै · तिमाही २ (जुलै–सप्टें.): ३१ ऑक्टोबर · " +
                "तिमाही ३ (ऑक्टो.–डिसें.): ३१ जानेवारी · तिमाही ४ (जाने.–मार्च): ३१ मे",
            stepsMr = listOf(
                "प्रत्येक महिन्याची कपात व भरण्याची नोंद (BIN / CIN) एकत्र करा. शासकीय " +
                    "कार्यालयाचा भरणा पुस्तकी समायोजनाने होत असल्यास कोषागाराकडून BIN मिळवा.",
                "NSDL चे Return Preparation Utility (RPU) उघडून त्रैमासिक तपशील भरा.",
                "जोडपत्र-I — प्रत्येक कर्मचाऱ्याची कपात व चलननिहाय तपशील. हे चारही तिमाहीत भरावे.",
                "जोडपत्र-II — प्रत्येक कर्मचाऱ्याचा वार्षिक वेतन तपशील, वजावटी व एकूण कर. " +
                    "हे फक्त तिमाही ४ मध्येच भरावे.",
                "File Validation Utility (FVU) मधून पडताळणी करा; त्रुटी नसल्यास .fvu संचिका तयार होते.",
                "याच वेळी नमुना 27A तयार होते — ते छापून स्वाक्षरी करा.",
                "TIN सुविधा केंद्रात .fvu संचिका व स्वाक्षरीत 27A सादर करा, अथवा डिजिटल " +
                    "स्वाक्षरीने संकेतस्थळावरून थेट अपलोड करा (तेव्हा 27A लागत नाही).",
                "पावती क्रमांक (Provisional Receipt) जपून ठेवा — नमुना १६ तयार करताना लागतो.",
            ),
            penaltyMr = "विलंब शुल्क — कलम २३४ई अन्वये प्रतिदिन ₹२००, मात्र कापलेल्या कराच्या " +
                "रकमेपेक्षा अधिक नाही. कलम २७१ह अन्वये ₹१०,००० ते ₹१,००,००० पर्यंत शास्ती.",
            noteMr = "तिमाही ४ चे 24Q भरल्यानंतरच TRACES वरून नमुना १६ डाउनलोड करता येते; " +
                "ते १५ जूनपर्यंत कर्मचाऱ्यांना द्यावे.",
        ),
        TdsReturn(
            code = "नमुना 27A",
            titleMr = "विवरणपत्रासोबतचे नियंत्रण-पत्रक",
            purposeMr = "ई-विवरणपत्रातील (24Q / 26Q) एकूण नोंदी व एकूण रकमांचा सारांश देणारे " +
                "स्वाक्षरीत पत्रक — विवरणपत्र खरे व पूर्ण असल्याची कपातकर्त्याची हमी.",
            whoMr = "तेच कपातकर्ता / आहरण व संवितरण अधिकारी. पत्रकावर अधिकाऱ्याची स्वतःची " +
                "स्वाक्षरी आवश्यक — केवळ शिक्का पुरेसा नाही.",
            whenMr = "ज्या वेळी .fvu संचिका TIN सुविधा केंद्रात सादर केली जाते, त्याच वेळी सोबत. " +
                "डिजिटल स्वाक्षरीने ऑनलाइन अपलोड करत असल्यास 27A लागत नाही.",
            stepsMr = listOf(
                "FVU पडताळणी यशस्वी झाल्यावर तयार होणारे 27A छापून घ्या — ते स्वतंत्रपणे " +
                    "हाताने भरायचे नसते.",
                "पत्रकातील तीन नियंत्रण-संख्या तपासा: एकूण कपातदारांची संख्या, एकूण कापलेला कर " +
                    "आणि एकूण भरणा केलेला कर.",
                "या तिन्ही संख्या .fvu संचिकेतील संख्यांशी तंतोतंत जुळल्या पाहिजेत — एक रुपयाचा " +
                    "फरक असला तरी विवरणपत्र नाकारले जाते.",
                "TAN, कपातकर्त्याचे नाव व पत्ता, कालावधी व नमुना क्रमांक बरोबर असल्याची खात्री करा.",
                "जबाबदार अधिकाऱ्याने स्वाक्षरी करून .fvu संचिकेसोबत सादर करा.",
            ),
            penaltyMr = "27A नसल्यास किंवा त्यातील रकमा न जुळल्यास विवरणपत्र स्वीकारले जात नाही; " +
                "पुन्हा सादर करेपर्यंत विलंब झाल्यास कलम २३४ई चे विलंब शुल्क लागू होते.",
            noteMr = "27A हे स्वतंत्र विवरणपत्र नाही — ते 24Q / 26Q सोबतचे आवरण-पत्रक आहे. " +
                "प्रत्येक विवरणपत्रासाठी स्वतंत्र 27A लागते.",
        ),
    )

    const val TDS_RETURN_NOTE =
        "टीप: मुदती, शुल्क व सादरीकरणाची पद्धत CBDT अधिसूचनांनी बदलू शकते. सादर करण्यापूर्वी " +
            "TRACES / प्राप्तिकर संकेतस्थळावरील चालू सूचना पडताळून घ्याव्यात."

    const val ITR_VERIFY_NOTE =
        "टीप: ITR प्रपत्रांची व्याप्ती व मुदती दरवर्षी वित्त अधिनियम व CBDT अधिसूचनांनी बदलू शकतात. " +
            "संबंधित निर्धारण वर्षाच्या (Assessment Year) अधिसूचित प्रपत्र व सूचनांनुसार पडताळणी करावी."

    const val VERIFY_NOTE =
        "टीप: GST स्रोतकपातीचा २% दर व ₹२,५०,००० ची मर्यादा कलम ५१ अन्वये स्थिर आहे. " +
            "आयकराचे दर व वार्षिक मर्यादा मात्र प्रत्येक वित्त अधिनियमाने बदलू शकतात — " +
            "चालू वित्तीय वर्षाच्या तरतुदींनुसार पडताळणी करावी."
}
