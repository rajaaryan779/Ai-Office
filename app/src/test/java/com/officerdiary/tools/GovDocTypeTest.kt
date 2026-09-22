package com.officerdiary.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * शासकीय दस्तऐवजाचे मराठी नाव त्याच्याच मजकुरातून.
 *
 * The archive corpus is indexed in English, so anything the AI assistant is told about a
 * document had to come from its own Marathi body instead — otherwise the model cites an
 * English title and the GR shows up in English on screen. These pin that extraction, including
 * the OCR-damaged cases where it must give up rather than invent a name.
 */
class GovDocTypeTest {

    private val realGr = """
        महाराष्ट्र शासन
        वित्त विभाग
        शासन निर्णय क्रमांक : संकीर्ण-२०१५/प्र.क्र.३४/कोषा.प्रशा.५
        मंत्रालय, मुंबई ४०० ०३२
        दिनांक : २४ जुलै, २०१५

        विषय : कोषागारात देयके पारित करताना घ्यावयाची दक्षता

        वाचा : शासन परिपत्रक क्रमांक अर्थसं-२०१५/प्र.क्र.८५/अर्थ-३, दिनांक १७ एप्रिल, २०१५

        प्रस्तावना :
        महाराष्ट्र विनियोजन विधेयक, २०१५ नुसार सर्व मंत्रालयीन विभागांना निधी वितरण...
    """.trimIndent()

    // ── दस्तऐवजाचा प्रकार ────────────────────────────────────────────────────

    @Test
    fun `document kind is read from its own number line`() {
        assertEquals("शासन निर्णय", GovDocType.of(realGr))
    }

    @Test
    fun `a circular that merely cites a GR is still a circular`() {
        val circular = """
            शासन परिपत्रक क्रमांक : अर्थसं-२०१५/प्र.क्र.८५/अर्थ-३
            विषय : निधी वितरणाबाबत सूचना
            वाचा : शासन निर्णय क्रमांक संकीर्ण-२०१४/प्र.क्र.१२
        """.trimIndent()
        assertEquals("शासन परिपत्रक", GovDocType.of(circular))
    }

    @Test
    fun `an undeclared document is not labelled on a guess`() {
        assertNull(GovDocType.of("केवळ काही सामान्य मजकूर, कोणताही प्रकार नमूद नाही."))
        assertNull(GovDocType.of(null))
        assertNull(GovDocType.of(""))
    }

    // ── मराठी विषय ───────────────────────────────────────────────────────────

    @Test
    fun `subject is taken from the Marathi text`() {
        assertEquals(
            "कोषागारात देयके पारित करताना घ्यावयाची दक्षता",
            GovDocType.subjectOf(realGr),
        )
    }

    @Test
    fun `a subject running across lines is joined`() {
        val multi = """
            शासन निर्णय क्रमांक : अबक-२०२५/प्र.क्र.१
            विषय : शासकीय कर्मचाऱ्यांच्या अर्जित रजेचे
            रोखीकरण करण्याबाबत सुधारित सूचना

            वाचा : शासन निर्णय दिनांक १ जानेवारी २०२४
        """.trimIndent()
        assertEquals(
            "शासकीय कर्मचाऱ्यांच्या अर्जित रजेचे रोखीकरण करण्याबाबत सुधारित सूचना",
            GovDocType.subjectOf(multi),
        )
    }

    @Test
    fun `the subject stops at the next section`() {
        val subject = GovDocType.subjectOf(realGr)!!
        assertTrue("subject swallowed the वाचा section", !subject.contains("वाचा"))
        assertTrue("subject swallowed the प्रस्तावना", !subject.contains("प्रस्तावना"))
    }

    @Test
    fun `different subject punctuation is accepted`() {
        listOf("विषय :", "विषय:", "विषय :-", "विषय-", "विषय.-").forEach { marker ->
            val doc = "शासन निर्णय क्रमांक : क-१\n$marker वेतन निश्चितीबाबत\n\nवाचा : काही"
            assertEquals(
                "marker \"$marker\" was not recognised",
                "वेतन निश्चितीबाबत",
                GovDocType.subjectOf(doc),
            )
        }
    }

    @Test
    fun `no subject line yields null rather than a made-up name`() {
        assertNull(GovDocType.subjectOf("शासन निर्णय क्रमांक : क-१\nकाही मजकूर आहे."))
        assertNull(GovDocType.subjectOf(null))
        assertNull(GovDocType.subjectOf(""))
    }

    // ── क्रमांक ──────────────────────────────────────────────────────────────

    @Test
    fun `the document number is extracted`() {
        assertEquals(
            "संकीर्ण-२०१५/प्र.क्र.३४/कोषा.प्रशा.५",
            GovDocType.numberOf(realGr),
        )
    }

    @Test
    fun `no number line yields null`() {
        assertNull(GovDocType.numberOf("विषय : काहीतरी\nमजकूर."))
        assertNull(GovDocType.numberOf(null))
    }

    // ── पडद्यावरचे पूर्ण मराठी नाव ───────────────────────────────────────────

    @Test
    fun `the display label is entirely Marathi`() {
        val label = GovDocType.marathiLabel(realGr, "२४.०७.२०१५")
        assertTrue("kind missing from label", label.contains("शासन निर्णय"))
        assertTrue("date missing from label", label.contains("२४.०७.२०१५"))
        assertTrue("subject missing from label", label.contains("कोषागारात देयके"))
        assertTrue(
            "label leaked Latin characters: $label",
            label.none { it in 'A'..'Z' || it in 'a'..'z' },
        )
    }

    @Test
    fun `an unreadable document still gets a Marathi label`() {
        val label = GovDocType.marathiLabel("", "०१.०४.२०२५")
        assertEquals("${GovDocType.GENERIC} (०१.०४.२०२५)", label)
        assertTrue(label.none { it in 'A'..'Z' || it in 'a'..'z' })
    }

    @Test
    fun `a label with no date at all is still Marathi`() {
        val label = GovDocType.marathiLabel(null)
        assertEquals(GovDocType.GENERIC, label)
    }

    // ── संग्रहातील OCR मजकूर — "विषय :" ओळ नसते ────────────────────────────

    /**
     * archive.org वरील खऱ्या मजकुराची रचना: शीर्षक सुरुवातीच्या ओळींत, नंतर "महाराष्ट्र शासन",
     * विभाग व क्रमांक. पहिल्या आवृत्तीत फक्त "विषय :" ओळ शोधली जात होती, त्यामुळे या सर्व
     * दस्तऐवजांचे शीर्षक इंग्रजीच राहत असे.
     */
    private val archiveBody = """
        तहसिलदार संवर्गातील अधिका-यांची
        बदलीने पदस्थापना
        महाराष्ट्र शासन
        महसूल विभाग
        शासन आदेश क्र.बदली-२०२६/प्र.क्र.२१४/आस्था-३
        मादाम कामा मार्ग, हुतात्मा राजगुरु चौक, मुंबई
    """.trimIndent()

    @Test
    fun `archive text with no subject line still yields a Marathi title`() {
        assertEquals(
            "तहसिलदार संवर्गातील अधिका-यांची बदलीने पदस्थापना",
            GovDocType.titleOf(archiveBody),
        )
    }

    @Test
    fun `the title stops at the first structural line`() {
        val t = GovDocType.titleOf(archiveBody)!!
        assertTrue("title swallowed the शासन header", !t.contains("महाराष्ट्र शासन"))
        assertTrue("title swallowed the department line", !t.contains("महसूल विभाग"))
        assertTrue("title swallowed the number line", !t.contains("शासन आदेश क्र"))
    }

    @Test
    fun `a title that itself mentions a department is not truncated`() {
        // "भूमि अभिलेख विभागातील…" is the real title, not a header line.
        val body = """
            भूमि अभिलेख विभागातील उप अधीक्षक, गट-ब संवर्गातील
            अधिकाऱ्यांच्या बदल्या
            महाराष्ट्र शासन
            महसूल व वन विभाग
        """.trimIndent()
        val t = GovDocType.titleOf(body)!!
        assertTrue("real title was cut at 'विभाग': $t", t.startsWith("भूमि अभिलेख विभागातील"))
        assertTrue(t.contains("बदल्या"))
    }

    @Test
    fun `an explicit subject line still wins over the leading block`() {
        // Curated GRs do carry "विषय :" — that must take priority.
        assertEquals(
            "कोषागारात देयके पारित करताना घ्यावयाची दक्षता",
            GovDocType.titleOf(realGr),
        )
    }

    @Test
    fun `titleOf gives up rather than inventing a name`() {
        assertNull(GovDocType.titleOf(null))
        assertNull(GovDocType.titleOf(""))
        assertNull(GovDocType.titleOf("महाराष्ट्र शासन\nमहसूल विभाग"))
    }

    @Test
    fun `an archive title is trimmed to a citation-sized label`() {
        val long = "अ".repeat(400) + "\nमहाराष्ट्र शासन"
        assertTrue(GovDocType.titleOf(long)!!.length <= 200)
    }
}
