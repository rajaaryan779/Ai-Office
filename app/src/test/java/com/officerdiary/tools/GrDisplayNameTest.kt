package com.officerdiary.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * GR चे प्रदर्शन-नाव मराठीत.
 *
 * काही GR ची नावे इंग्रजीत साठवलेली आहेत ("Fire Prevention GR 13.1.09"). ती नावे AI च्या
 * संदर्भात गेली की मॉडेल तीच उद्धृत करते आणि "संदर्भ शा.नि." यादीत शासन निर्णय इंग्रजीत दिसतो.
 * GR चा मजकूर उपलब्ध असताना त्यातील "विषय :" ओळ हेच खरे मराठी नाव — हे इथे पक्के केले आहे.
 */
class GrDisplayNameTest {

    private val marathiBody = """
        महाराष्ट्र शासन
        ग्रामविकास विभाग
        शासन निर्णय क्रमांक : संकीर्ण-२०१६/प्र.क्र.४५/आस्था-१
        दिनांक : १३ जानेवारी, २००९

        विषय : जिल्हा परिषदांमधील अग्निशमन साधनसामग्री खरेदीबाबत

        वाचा : शासन परिपत्रक दिनांक २७ ऑक्टोबर, २००८
    """.trimIndent()

    @Test
    fun `an English stored name is replaced by the Marathi subject from the text`() {
        val shown = GovDocType.displayNameMr("Fire Prevention GR 13.1.09", marathiBody)
        assertEquals("जिल्हा परिषदांमधील अग्निशमन साधनसामग्री खरेदीबाबत", shown)
        assertTrue(
            "the displayed name still contains Latin characters: $shown",
            shown.none { it in 'A'..'Z' || it in 'a'..'z' },
        )
    }

    @Test
    fun `the Marathi subject wins even when the stored name is already Marathi`() {
        // The GR's own विषय is the authoritative title; a curated label may be abbreviated.
        val shown = GovDocType.displayNameMr("अग्निशमन", marathiBody)
        assertEquals("जिल्हा परिषदांमधील अग्निशमन साधनसामग्री खरेदीबाबत", shown)
    }

    @Test
    fun `with no text the stored name is kept unchanged`() {
        // Nothing to derive from — inventing a Marathi title would misname the GR.
        assertEquals("Fire Prevention GR 13.1.09",
            GovDocType.displayNameMr("Fire Prevention GR 13.1.09", null))
        assertEquals("Zp Fire Equipemnet  GR 27.10.08",
            GovDocType.displayNameMr("Zp Fire Equipemnet  GR 27.10.08", ""))
    }

    @Test
    fun `text with no subject line falls back to the stored name`() {
        val noSubject = "शासन निर्णय क्रमांक : अबक-२०२५\nकाही मजकूर, विषय ओळ नाही."
        assertEquals("CPF योजना", GovDocType.displayNameMr("CPF योजना", noSubject))
    }

    @Test
    fun `a very long subject is trimmed so it fits a citation row`() {
        val longSubject = "विषय : " + "अ".repeat(400)
        val shown = GovDocType.displayNameMr("x", "शासन निर्णय क्रमांक : क-१\n$longSubject\n\nवाचा : य")
        assertTrue("citation label too long: ${shown.length}", shown.length <= 140)
    }

    @Test
    fun `the derived name never carries the subject marker itself`() {
        val shown = GovDocType.displayNameMr("x", marathiBody)
        assertTrue("the 'विषय :' marker leaked into the name", !shown.startsWith("विषय"))
    }
}
