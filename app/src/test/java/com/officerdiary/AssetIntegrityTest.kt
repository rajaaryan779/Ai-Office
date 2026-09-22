package com.officerdiary

import com.officerdiary.data.LocalTopics
import com.officerdiary.tools.KoshagarAakshep
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Bundled-asset manifest checks.
 *
 * `context.assets.open(...)` throws FileNotFoundException at the moment the user taps the tile —
 * there is no compile-time link between a Kotlin string and a file in `assets/`. Renaming or
 * dropping an asset is therefore invisible until a tool is opened on a real device. These tests
 * close that gap.
 */
class AssetIntegrityTest {

    // ── संदर्भित संचिका अस्तित्वात आहेत का ───────────────────────────────────

    @Test
    fun `every PDF referenced by a bundled GR exists in assets`() {
        val missing = LocalTopics.grs.values.flatten()
            .filter { it.assetName.isNotBlank() }
            .filterNot { ProjectFiles.asset("pdfs/${it.assetName}").isFile }
            .map { "${it.id} -> pdfs/${it.assetName}" }

        if (missing.isNotEmpty()) {
            fail("bundled GR points at a missing asset:\n" + missing.joinToString("\n"))
        }
    }

    @Test
    fun `the treasury objections circular exists in assets`() {
        val pdf = ProjectFiles.asset("pdfs/${KoshagarAakshep.PDF_CIRCULAR}")
        assertTrue("missing pdfs/${KoshagarAakshep.PDF_CIRCULAR}", pdf.isFile)
        assertTrue("pdfs/${KoshagarAakshep.PDF_CIRCULAR} is empty", pdf.length() > 0)
    }

    @Test
    fun `every asset string written in Kotlin resolves to a real file`() {
        // Asset paths are opened either from the assets root (HTML tools, spreadsheets,
        // presentations, JSON) or from assets/pdfs (every PdfOpener / GR path). A string that
        // matches neither is a broken reference.
        val referencePattern = Regex(""""([A-Za-z0-9_][A-Za-z0-9_-]*\.(?:html|pptx|json))"""")
        val pdfPattern = Regex(""""([A-Za-z0-9_][A-Za-z0-9_-]*\.pdf)"""")

        val broken = mutableListOf<String>()
        ProjectFiles.sourceDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val text = file.readText()
                referencePattern.findAll(text).forEach { match ->
                    val name = match.groupValues[1]
                    if (!ProjectFiles.asset(name).isFile) {
                        broken += "${file.name}: $name (expected assets/$name)"
                    }
                }
                pdfPattern.findAll(text).forEach { match ->
                    val name = match.groupValues[1]
                    if (!ProjectFiles.asset("pdfs/$name").isFile) {
                        broken += "${file.name}: $name (expected assets/pdfs/$name)"
                    }
                }
            }

        if (broken.isNotEmpty()) {
            fail("Kotlin references an asset that is not bundled:\n" + broken.joinToString("\n"))
        }
    }

    // ── बंडल केलेल्या संचिका वापरात आहेत का ─────────────────────────────────

    @Test
    fun `no bundled PDF is left unreferenced by any screen`() {
        val sources = ProjectFiles.sourceDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .joinToString("\n") { it.readText() }

        val orphans = (ProjectFiles.asset("pdfs").listFiles() ?: emptyArray())
            .filter { it.isFile }
            .map { it.name }
            .filterNot { sources.contains(it) }

        if (orphans.isNotEmpty()) {
            fail(
                "these PDFs ship in the APK but nothing opens them — delete them or wire them up:\n" +
                    orphans.joinToString("\n")
            )
        }
    }

    @Test
    fun `no bundled asset is empty`() {
        val empty = ProjectFiles.assetsDir.walkTopDown()
            .filter { it.isFile }
            .filter { it.length() == 0L }
            .map { it.relativeTo(ProjectFiles.assetsDir).path }
            .toList()

        if (empty.isNotEmpty()) {
            fail("zero-byte asset shipped in the APK:\n" + empty.joinToString("\n"))
        }
    }

    // ── GR निर्देशिका (department TSVs) ──────────────────────────────────────

    @Test
    fun `every department TSV named in the GR index exists`() {
        val index = ProjectFiles.asset("gr/departments.tsv")
        assertTrue("missing gr/departments.tsv", index.isFile)

        // No header row: every line is "<विभाग>\t<file>\t<count>", matching GrDirectoryRepository.
        val missing = index.readLines()
            .filter { it.isNotBlank() }
            .map { it.split('\t') }
            .filter { it.size >= 3 }
            .map { it[1].trim() }
            .filterNot { ProjectFiles.asset("gr/$it").isFile }

        if (missing.isNotEmpty()) {
            fail("gr/departments.tsv names a missing file:\n" + missing.joinToString("\n"))
        }
    }
}
