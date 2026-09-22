package com.officerdiary.data

/**
 * Topics whose PDFs ship inside the APK (assets/pdfs/) instead of coming from Firestore.
 *
 * The विषय (Topics) tab is normally backed by Firestore — `topics/{id}/grs` documents whose files
 * are downloaded from `downloadUrl`. A bundled topic needs no server round-trip: it is merged into
 * the topic list by [GrRepository.getTopics] and served by [GrRepository.getGrs], and its rows open
 * straight from assets. That makes these folders work offline and on a fresh install.
 *
 * Ids are prefixed `local_` so [isLocal] can route lookups without touching the network.
 */
object LocalTopics {

    private const val PREFIX = "local_"

    fun isLocal(topicId: String): Boolean = topicId.startsWith(PREFIX)

    /** topicId -> the GRs bundled under it. */
    val grs: Map<String, List<RemoteGr>> = mapOf(
        "local_halchal" to listOf(
            RemoteGr(
                id = "local_halchal_nondvahi",
                name = "हालचाल नोंदवही — नमुना व कार्यालयीन सूचना",
                filename = "halchal_nondvahi.pdf",
                storagePath = "local/halchal_nondvahi.pdf",   // bookmark / cache key only
                sizeKb = 86,
                keywords = "हालचाल नोंदवही movement register कार्यालयीन सूचना नमुना",
                assetName = "halchal_nondvahi.pdf",
            ),
        ),
        "local_vimachatra" to listOf(
            RemoteGr(
                id = "local_vimachatra_2026",
                name = "विमाछत्र २०२६ — संपूर्ण पुस्तिका",
                filename = "vimachatra_2026.pdf",
                storagePath = "local/vimachatra_2026.pdf",
                sizeKb = 17925,
                keywords = "विमाछत्र insurance cover पुस्तिका २०२६ गट विमा",
                assetName = "vimachatra_2026.pdf",
            ),
        ),
        "local_kutumbnivrutti" to listOf(
            RemoteGr(
                id = "local_kutumb_nivruttivetan_2026",
                name = "कुटुंब निवृत्तिवेतन — शासन निर्णय दि. २२.०७.२०२६",
                filename = "kutumb_nivruttivetan_2026.pdf",
                storagePath = "local/kutumb_nivruttivetan_2026.pdf",
                sizeKb = 273,
                keywords = "कुटुंब निवृत्तिवेतन family pension शासन निर्णय २०२६",
                assetName = "kutumb_nivruttivetan_2026.pdf",
            ),
        ),
    )

    /**
     * GRs appended to a topic that already exists in Firestore, keyed by that topic's id.
     *
     * वेतनवाढ is an existing विषय (t_8abb4f3143); its काल्पनिक वेतनवाढ GR therefore joins that
     * folder instead of creating a second folder with the same name.
     */
    val extraGrs: Map<String, List<RemoteGr>> = mapOf(
        "t_8abb4f3143" to listOf(
            RemoteGr(
                id = "local_kalpanik_vetanvadh_2025",
                name = "काल्पनिक वेतनवाढ — शा.नि. दि. १९.१२.२०२५ (१ जानेवारी वेतनवाढ)",
                filename = "kalpanik_vetanvadh_1jan_2025.pdf",
                storagePath = "local/kalpanik_vetanvadh_1jan_2025.pdf",
                sizeKb = 190,
                keywords = "काल्पनिक वेतनवाढ notional increment ३१ डिसेंबर सेवानिवृत्त १ जानेवारी",
                assetName = "kalpanik_vetanvadh_1jan_2025.pdf",
            ),
        ),
        // "वर्ग 4 शिलाई व धुलाई भत्ता पोलिस गणवेश भत्ता" हा विषय आधीच अस्तित्वात आहे
        // (त्यात २ शासन निर्णय आहेत); DA HRA TA मधून काढलेला गणवेश धुलाई भत्ता त्याच
        // फोल्डरमध्ये जोडला आहे — त्याच नावाचे दुसरे फोल्डर तयार करण्याऐवजी.
        "t_9d27aac630" to listOf(
            RemoteGr(
                id = "local_ganvesh_dhulai_bhatta",
                name = "गणवेश धुलाई भत्ता — शासन निर्णय",
                filename = "ganvesh_dhulai_bhatta.pdf",
                storagePath = "local/ganvesh_dhulai_bhatta.pdf",
                sizeKb = 192,
                keywords = "वर्ग ४ चतुर्थश्रेणी शिलाई धुलाई गणवेश भत्ता शिपाई परिचर " +
                    "uniform stitching washing allowance class iv",
                assetName = "ganvesh_dhulai_bhatta.pdf",
            ),
        ),
    )

    /** The topic folders themselves, shown alongside the Firestore ones. */
    val topics: List<Topic> = listOf(
        Topic(
            id = "local_halchal",
            folder = "",
            labelMr = "हालचाल नोंदवही",
            labelEn = "Movement Register",
            pdfs = grs.getValue("local_halchal").map { it.toTopicPdf() },
        ),
        Topic(
            id = "local_vimachatra",
            folder = "",
            labelMr = "विमाछत्र",
            labelEn = "Vimachatra",
            pdfs = grs.getValue("local_vimachatra").map { it.toTopicPdf() },
        ),
        Topic(
            id = "local_kutumbnivrutti",
            folder = "",
            labelMr = "कुटुंब निवृत्तिवेतन",
            labelEn = "Family Pension",
            pdfs = grs.getValue("local_kutumbnivrutti").map { it.toTopicPdf() },
        ),
    )

    /** Every bundled GR flattened for app-wide search / AI context. */
    val entries: List<GrEntry> = topics.flatMap { t ->
        grs[t.id].orEmpty().map { GrEntry(it, t.id, t.labelMr) }
    } + extraGrs.flatMap { (topicId, list) -> list.map { GrEntry(it, topicId, "") } }
}
