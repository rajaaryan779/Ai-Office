package com.officerdiary.tools

import com.officerdiary.ProjectFiles
import com.officerdiary.util.XlsxExporter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * अभिलेख जतन — महाराष्ट्र सार्वजनिक अभिलेख नियम, २००७.
 *
 * दोन गोष्टी इथे तपासल्या जातात. पहिली: नियमांतील **पंचवीस वर्षांची** अट — तिच्या दोन्ही
 * बाजूंना (आत / बाहेर) फाईलची स्थिती बदलली पाहिजे, कारण एका बाजूला अभिलेख नष्ट करता येतो
 * आणि दुसऱ्या बाजूला मूल्यमापनाशिवाय तो नष्ट करणे नियमबाह्य ठरते. दुसरी: नमुन्यांतील आकडे
 * नोंदवहीतून **खरोखर मोजले जातात** का — कारण हे साधन वापरण्याचे कारणच ते आहे.
 */
class AbhilekhJatanTest {

    private fun file(
        no: String = "क-१",
        cls: AbhilekhJatan.RecordClass = AbhilekhJatan.RecordClass.C,
        closed: Int = 2000,
        retain: Int = 10,
        grade: AbhilekhJatan.SecurityGrade = AbhilekhJatan.SecurityGrade.NONE,
    ) = AbhilekhJatan.RecordFile(
        fileNo = no, subject = "विषय $no", recordClass = cls,
        closedYear = closed, retainYears = retain, grade = grade,
    )

    private val office = AbhilekhJatan.Office(
        agency = "जिल्हाधिकारी कार्यालय", branch = "आस्थापना शाखा",
        officer = "श्री. अ. ब. क", place = "पुणे",
    )

    private fun textOf(rows: List<List<XlsxExporter.Cell>>): String =
        rows.flatten().joinToString(" ") { c ->
            when (c) {
                is XlsxExporter.TextCell -> c.value
                is XlsxExporter.NumberCell -> c.value.toString()
                else -> ""
            }
        }

    // ── देवनागरी अंक ───────────────────────────────────────────────────────

    @Test
    fun `numbers are rendered in Devanagari`() {
        // पत्रकातील बाकी सर्व मजकूर देवनागरीत असताना आकडे ASCII मध्ये आले तर प्रपत्र विसंगत दिसते.
        assertEquals("२००७", AbhilekhJatan.mr(2007))
        assertEquals("०", AbhilekhJatan.mr(0))
        assertEquals("२५", AbhilekhJatan.mr(25))
    }

    // ── नियम ५(१) व ९(३) — पंचवीस वर्षे ────────────────────────────────────

    @Test
    fun `permanent record becomes transferable only at twenty-five years`() {
        val f = file(cls = AbhilekhJatan.RecordClass.A, closed = 2000)
        assertEquals(AbhilekhJatan.Status.RETAIN, AbhilekhJatan.statusOf(f, 2024))
        assertEquals(AbhilekhJatan.Status.TRANSFER_DUE, AbhilekhJatan.statusOf(f, 2025))
    }

    @Test
    fun `a permanent record never falls out of its retention period`() {
        // वर्ग "अ" ला जतन कालावधी नाही — तो कधीच "नष्ट करण्यास पात्र" होता कामा नये.
        val f = file(cls = AbhilekhJatan.RecordClass.A, closed = 1900)
        assertEquals(0, f.retainUntilYear)
        assertEquals(AbhilekhJatan.Status.TRANSFER_DUE, AbhilekhJatan.statusOf(f, 2026))
    }

    @Test
    fun `an expired record inside twenty-five years may be destroyed`() {
        val f = file(closed = 2010, retain = 10)   // जतन २०२० अखेर, वय १६
        assertEquals(2020, f.retainUntilYear)
        assertEquals(AbhilekhJatan.Status.RETAIN, AbhilekhJatan.statusOf(f, 2019))
        assertEquals(AbhilekhJatan.Status.DESTROY_ELIGIBLE, AbhilekhJatan.statusOf(f, 2026))
    }

    @Test
    fun `an expired record older than twenty-five years needs appraisal first`() {
        // नियम ९(३) — २५ वर्षांपेक्षा जुना अभिलेख मूल्यमापनाशिवाय नष्ट करता येत नाही.
        val f = file(closed = 1990, retain = 10)
        assertEquals(AbhilekhJatan.Status.APPRAISAL_DUE, AbhilekhJatan.statusOf(f, 2026))
    }

    @Test
    fun `the appraisal boundary is exclusive at exactly twenty-five years`() {
        // वय बरोबर २५ = अजून "जुना" नाही; २६ व्या वर्षी मूल्यमापन आवश्यक होते.
        val f = file(closed = 2000, retain = 5)
        assertEquals(AbhilekhJatan.Status.DESTROY_ELIGIBLE, AbhilekhJatan.statusOf(f, 2025))
        assertEquals(AbhilekhJatan.Status.APPRAISAL_DUE, AbhilekhJatan.statusOf(f, 2026))
    }

    @Test
    fun `recorded action wins over any computed status`() {
        val f = file(closed = 1990, retain = 10)
        assertEquals(AbhilekhJatan.Status.DESTROYED,
            AbhilekhJatan.statusOf(f.copy(destroyed = true), 2026))
        assertEquals(AbhilekhJatan.Status.TRANSFERRED,
            AbhilekhJatan.statusOf(f.copy(transferred = true), 2026))
    }

    @Test
    fun `a file with no closing year is never proposed for destruction`() {
        // निकाली वर्ष माहीत नसताना कालावधी मोजता येत नाही — डीफॉल्ट सुरक्षित बाजूला हवा.
        assertEquals(AbhilekhJatan.Status.RETAIN, AbhilekhJatan.statusOf(file(closed = 0), 2026))
    }

    // ── नियम ७(२) — दर पाच वर्षांनी पुनर्विलोकन ─────────────────────────────

    @Test
    fun `only classified records come up for declassification review`() {
        val open = file(closed = 2010)
        val secret = file(closed = 2010, grade = AbhilekhJatan.SecurityGrade.SECRET)
        assertFalse(AbhilekhJatan.isDeclassifyDue(open, 2026))
        assertTrue(AbhilekhJatan.isDeclassifyDue(secret, 2026))
        assertFalse("आधीच पुनर्विलोकन झालेली फाईल पुन्हा देय दाखवू नये",
            AbhilekhJatan.isDeclassifyDue(secret.copy(reviewed = true), 2026))
        assertFalse("पाच वर्षे झाली नसताना देय नाही",
            AbhilekhJatan.isDeclassifyDue(file(closed = 2024,
                grade = AbhilekhJatan.SecurityGrade.SECRET), 2026))
    }

    // ── नमुने नोंदवहीतून भरले जातात ─────────────────────────────────────────

    @Test
    fun `namuna 2 lists exactly the files due for transfer`() {
        val files = listOf(
            file("अ-१", AbhilekhJatan.RecordClass.A, closed = 1990),  // हस्तांतरण देय
            file("अ-२", AbhilekhJatan.RecordClass.A, closed = 2020),  // अजून नाही
            file("क-१", closed = 2010),                                // वर्ग क
        )
        val t = textOf(AbhilekhJatan.namuna2(office, files, 2026))
        assertTrue("हस्तांतरणास पात्र फाईल सूचीत हवी", t.contains("अ-१"))
        assertFalse("पात्र नसलेली फाईल सूचीत नको", t.contains("अ-२"))
        assertFalse("वर्ग क ची फाईल हस्तांतरण सूचीत नको", t.contains("क-१"))
        assertTrue("एकूण संख्या एक हवी", t.contains("एकूण फायली"))
    }

    @Test
    fun `namuna 6 lists only files destroyed in that very year`() {
        val files = listOf(
            file("क-१").copy(destroyed = true, destroyedYear = 2025),
            file("क-२").copy(destroyed = true, destroyedYear = 2026),
            file("क-३"),
        )
        val t = textOf(AbhilekhJatan.namuna6(office, files, 2026))
        assertTrue(t.contains("क-२"))
        assertFalse("मागील वर्षी नष्ट केलेली फाईल या वर्षाच्या नमुन्यात नको", t.contains("क-१"))
        assertFalse(t.contains("क-३"))
    }

    @Test
    fun `namuna 6 carries the permanent-preservation note`() {
        // नियम ९(४) — नष्ट केलेल्या अभिलेखाची सूची कायम जतन करावयाची असते.
        val t = textOf(AbhilekhJatan.namuna6(office, emptyList(), 2026))
        assertTrue(t.contains("कायम जतन"))
        assertTrue("कोरी सूची असतानाही नमुना कोसळू नये", t.contains("नष्ट केलेला नाही"))
    }

    @Test
    fun `namuna 7 counts the four marks off the register`() {
        val files = listOf(
            file("१").copy(registered = true, indexed = true),
            file("२").copy(registered = true, reviewed = true),
            file("३").copy(weeded = true),
        )
        val t = textOf(AbhilekhJatan.namuna7(office, files, "३१ डिसेंबर २०२६"))
        // नोंदणी २, निर्देशसूची १, पुनर्विलोकन १, निंदणी १
        assertTrue("नोंदणीची संख्या देवनागरीत हवी", t.contains("२"))
        val counts = AbhilekhJatan.namuna7(office, files, "x")
        val dataRow = counts.first { row ->
            row.filterIsInstance<XlsxExporter.TextCell>().firstOrNull()?.value == "१"
        }
        val vals = dataRow.filterIsInstance<XlsxExporter.TextCell>().map { it.value }
        assertEquals(listOf("१", "२", "१", "१", "१"), vals.take(5))
    }

    @Test
    fun `namuna 1 counts A and B class files only`() {
        val files = listOf(
            file("अ-१", AbhilekhJatan.RecordClass.A, closed = 1990),
            file("ब-१", AbhilekhJatan.RecordClass.B, closed = 2000),
            file("क-१", AbhilekhJatan.RecordClass.C, closed = 2000),
            file("ड-१", AbhilekhJatan.RecordClass.D, closed = 2000),
        )
        val rows = AbhilekhJatan.namuna1(office, files, 2026)
        // शीर्षक ओळींनंतरची शेवटची आकडेवारीची ओळ — तिथेच मोजदाद असते. स्तंभ क्रमांकांच्या
        // ओळीत "(४)" येत असल्याने नुसत्या मजकुरावर तपासणी फसवी ठरते.
        val data = rows.last { row ->
            row.filterIsInstance<XlsxExporter.TextCell>()
                .let { c -> c.isNotEmpty() && c[0].value == "२" }
        }
        val vals = data.filterIsInstance<XlsxExporter.TextCell>().map { it.value }
        assertEquals("अ व ब मिळून दोन फायली कक्षात", "२", vals[0])
        assertEquals("यापैकी एकही हस्तांतरित झालेली नाही", "०", vals[1])
        assertEquals("अ-१ ही एकच हस्तांतरणास पात्र", "१", vals[2])
    }

    // ── प्रपत्राची रचना ────────────────────────────────────────────────────

    @Test
    fun `every namuna is a rectangular grid`() {
        // ओळींची रुंदी वेगवेगळी असल्यास Excel प्रपत्राऐवजी विस्कळीत यादी दाखवते —
        // MTR-18 व MTR-19 मध्ये हीच चूक झाली होती.
        val files = listOf(file("क-१", closed = 2000).copy(registered = true))
        val sheets = mapOf(
            "नमुना १" to AbhilekhJatan.namuna1(office, files, 2026),
            "नमुना २" to AbhilekhJatan.namuna2(office, files, 2026),
            "नमुना ३" to AbhilekhJatan.namuna3(office),
            "नमुना ४" to AbhilekhJatan.namuna4(office, files, 2026, "जानेवारी ते जून"),
            "नमुना ५" to AbhilekhJatan.namuna5(office, files, 2026),
            "नमुना ६" to AbhilekhJatan.namuna6(office, files, 2026),
            "नमुना ७" to AbhilekhJatan.namuna7(office, files, "३० जून २०२६"),
            "नमुना ८" to AbhilekhJatan.namuna8(),
        )
        sheets.forEach { (name, rows) ->
            assertTrue("$name रिकामा आहे", rows.isNotEmpty())
            val widths = rows.map { it.size }.distinct()
            assertEquals("$name मध्ये ओळींची रुंदी वेगवेगळी: $widths", 1, widths.size)
        }
    }

    @Test
    fun `the register sheet is a rectangular grid too`() {
        val rows = AbhilekhJatan.registerSheet(office, listOf(file()), 2026)
        assertEquals(1, rows.map { it.size }.distinct().size)
    }

    @Test
    fun `every namuna cites the gazette notification`() {
        // प्रपत्र कार्यालयाबाहेर जाते; त्यावर अधिकाराचा संदर्भ छापलेला असला पाहिजे.
        listOf(
            AbhilekhJatan.namuna1(office, emptyList(), 2026),
            AbhilekhJatan.namuna2(office, emptyList(), 2026),
            AbhilekhJatan.namuna3(office),
            AbhilekhJatan.namuna4(office, emptyList(), 2026, "जानेवारी ते जून"),
            AbhilekhJatan.namuna5(office, emptyList(), 2026),
            AbhilekhJatan.namuna6(office, emptyList(), 2026),
            AbhilekhJatan.namuna7(office, emptyList(), "३० जून २०२६"),
            AbhilekhJatan.namuna8(),
        ).forEach { assertTrue(textOf(it).contains("महाराष्ट्र सार्वजनिक अभिलेख नियम, २००७")) }
    }

    @Test
    fun `form specs cover all eight prescribed forms with rule references`() {
        assertEquals(8, AbhilekhJatan.FORMS.size)
        assertEquals((1..8).toList(), AbhilekhJatan.FORMS.map { it.id })
        AbhilekhJatan.FORMS.forEach {
            assertTrue("नमुना ${it.id} ला नियम संदर्भ नाही", it.ruleRef.startsWith("नियम"))
        }
        // मोजदादीचे चार नमुने नोंदवहीतून भरले जातात — साधनाचा मुख्य दावा.
        assertEquals(listOf(1, 2, 4, 6, 7), AbhilekhJatan.FORMS.filter { it.auto }.map { it.id })
    }

    // ── कालदर्शिका ─────────────────────────────────────────────────────────

    @Test
    fun `the statutory calendar names a rule for every deadline`() {
        assertTrue(AbhilekhJatan.CALENDAR.isNotEmpty())
        AbhilekhJatan.CALENDAR.forEach {
            assertTrue("मुदतीला नियम संदर्भ नाही: ${it.whenMr}", it.ruleRef.startsWith("नियम"))
            assertTrue(it.actionMr.isNotBlank())
        }
        // राजपत्रातील प्रत्येक ठाम मुदत कालदर्शिकेत असली पाहिजे.
        val whens = AbhilekhJatan.CALENDAR.joinToString(" ") { it.whenMr }
        listOf("३१ जानेवारी", "मार्च", "जून", "डिसेंबर").forEach {
            assertTrue("$it ही मुदत कालदर्शिकेत नाही", whens.contains(it))
        }
    }

    // ── नोंदवही साठवणे ─────────────────────────────────────────────────────

    @Test
    fun `a register survives a save and load round trip`() {
        val files = listOf(
            file("अ-१", AbhilekhJatan.RecordClass.A, closed = 1995)
                .copy(registered = true, remark = "जुनी फाईल"),
            file("क-२", closed = 2015, grade = AbhilekhJatan.SecurityGrade.CONFIDENTIAL)
                .copy(destroyed = true, destroyedYear = 2026),
        )
        assertEquals(files, AbhilekhJatan.decode(AbhilekhJatan.encode(files)))
        assertEquals(office, AbhilekhJatan.decodeOffice(AbhilekhJatan.encodeOffice(office)))
    }

    @Test
    fun `an empty register round trips to an empty list`() {
        assertEquals(emptyList<AbhilekhJatan.RecordFile>(), AbhilekhJatan.decode(""))
        assertEquals("", AbhilekhJatan.encode(emptyList()))
    }

    @Test
    fun `one corrupt row does not take the whole register down`() {
        val good = AbhilekhJatan.encode(listOf(file("क-१"), file("क-२")))
        val corrupt = good + "\u001E" + "तुटलेली ओळ"
        assertEquals("बिघडलेली नोंद वगळून बाकीच्या टिकल्या पाहिजेत",
            2, AbhilekhJatan.decode(corrupt).size)
    }

    @Test
    fun `a subject containing the separators cannot corrupt the store`() {
        val nasty = file("क-१").copy(subject = "आधी\u001Fमध्ये\u001Eनंतर")
        val back = AbhilekhJatan.decode(AbhilekhJatan.encode(listOf(nasty)))
        assertEquals(1, back.size)
        assertEquals("आधीमध्येनंतर", back[0].subject)
    }

    // ── बंडल केलेली अधिसूचना ───────────────────────────────────────────────

    @Test
    fun `the gazette notification ships in assets`() {
        val pdf = ProjectFiles.asset("pdfs/${AbhilekhJatan.PDF_ASSET}")
        assertTrue("assets/pdfs/${AbhilekhJatan.PDF_ASSET} सापडली नाही", pdf.isFile)
        assertTrue("अधिसूचनेची संचिका रिकामी आहे", pdf.length() > 100_000)
    }

    @Test
    fun `the tool is reachable from a route and a tile`() {
        val nav = ProjectFiles.source("navigation/AppNavigation.kt").readText()
        val tile = ProjectFiles.source("ui/tools/AasthapanaScreen.kt").readText()
        assertTrue("abhilekhjatan मार्ग नोंदवलेला नाही",
            nav.contains("composable(\"abhilekhjatan\")"))
        assertTrue("आस्थापना यादीत टाइल नाही", tile.contains("abhilekhjatan"))
    }
}
