package com.officerdiary

import com.officerdiary.data.DashboardTools
import com.officerdiary.data.LocalTopics
import com.officerdiary.data.MaharashtraDepartments
import com.officerdiary.data.QuickShortcuts
import com.officerdiary.tools.AakshepChecklists
import com.officerdiary.tools.KoshagarAakshep
import com.officerdiary.tools.McsrLeaveRules
import com.officerdiary.tools.VittiyaAdhikar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Rule-table and catalogue integrity.
 *
 * Two failure modes are guarded here. A duplicate id in a list rendered by a LazyColumn with
 * `key = { it.id }` crashes Compose at runtime, not at build time. And a count printed in the
 * UI that disagrees with the rows behind it (the कोषागार आक्षेप totals) quietly misinforms an
 * officer preparing a case.
 */
class DataIntegrityTest {

    private fun <T> assertNoDuplicates(label: String, items: List<T>, key: (T) -> String) {
        val duplicates = items.groupBy(key).filterValues { it.size > 1 }.keys
        if (duplicates.isNotEmpty()) {
            fail("$label has duplicate keys (LazyColumn would crash): $duplicates")
        }
    }

    // ── विभाग ────────────────────────────────────────────────────────────────

    @Test
    fun `department ids are unique`() {
        assertNoDuplicates("MaharashtraDepartments", MaharashtraDepartments) { it.id }
    }

    @Test
    fun `department names are unique and non-blank`() {
        MaharashtraDepartments.forEach {
            assertTrue("department ${it.id} has a blank Marathi name", it.nameMr.isNotBlank())
            assertTrue("department ${it.id} has a blank English name", it.nameEn.isNotBlank())
        }
        assertNoDuplicates("department Marathi names", MaharashtraDepartments) { it.nameMr }
    }

    @Test
    fun `the department list is large enough to cover the bodies the app claims to serve`() {
        // Mantralaya departments plus ZP / महानगरपालिका / नगरपरिषद / महामंडळ / अनुदानित संस्था.
        assertTrue(
            "department list shrank to ${MaharashtraDepartments.size}",
            MaharashtraDepartments.size >= 60,
        )
    }

    // ── मुख्यपृष्ठ टाइल्स ────────────────────────────────────────────────────

    @Test
    fun `dashboard tile ids are unique`() {
        assertNoDuplicates("DashboardTools", DashboardTools) { it.id }
    }

    @Test
    fun `dashboard tile routes are unique`() {
        assertNoDuplicates("DashboardTools routes", DashboardTools) { it.route }
    }

    @Test
    fun `every dashboard tile has a label and a route`() {
        DashboardTools.forEach {
            assertTrue("tile ${it.id} has no label", it.labelMr.isNotBlank())
            assertTrue("tile ${it.id} has no route", it.route.isNotBlank())
        }
    }

    @Test
    fun `quick shortcut ids are unique`() {
        assertNoDuplicates("QuickShortcuts", QuickShortcuts) { it.id }
    }

    // ── म.ना.से. (रजा) नियम, १९८१ ────────────────────────────────────────────

    @Test
    fun `MCSR rule numbers are unique`() {
        assertNoDuplicates("McsrLeaveRules", McsrLeaveRules.RULES) { it.no }
    }

    @Test
    fun `every MCSR rule has a title and a body`() {
        McsrLeaveRules.RULES.forEach { rule ->
            assertTrue("नियम ${rule.no} has no title", rule.titleMr.isNotBlank())
            assertTrue("नियम ${rule.no} has an empty body", rule.bodyMr.isNotBlank())
        }
    }

    @Test
    fun `every MCSR rule carries a source page number`() {
        McsrLeaveRules.RULES.forEach { rule ->
            assertTrue("नियम ${rule.no} has a non-positive page (${rule.page})", rule.page > 0)
        }
    }

    @Test
    fun `the MCSR rule set has not shrunk`() {
        assertTrue(
            "MCSR rules dropped to ${McsrLeaveRules.RULES.size}",
            McsrLeaveRules.RULES.size >= 89,
        )
    }

    // ── वित्तीय अधिकार ───────────────────────────────────────────────────────

    @Test
    fun `financial power entry numbers are unique`() {
        assertNoDuplicates("VittiyaAdhikar.SUBDIV_ONE", VittiyaAdhikar.SUBDIV_ONE) { it.srNo }
    }

    @Test
    fun `every financial power entry cites a rule and names an authority`() {
        VittiyaAdhikar.SUBDIV_ONE.forEach { rule ->
            assertTrue("अ.क्र. ${rule.srNo} has no rule number", rule.ruleNo.isNotBlank())
            assertTrue("अ.क्र. ${rule.srNo} has no title", rule.titleMr.isNotBlank())
            assertTrue("अ.क्र. ${rule.srNo} has no authority", rule.authorities.isNotEmpty())
            rule.authorities.forEach { authority ->
                assertTrue(
                    "अ.क्र. ${rule.srNo} has an unnamed authority",
                    authority.authorityMr.isNotBlank(),
                )
                assertTrue(
                    "अ.क्र. ${rule.srNo} has an authority with no limit",
                    authority.limitMr.isNotBlank(),
                )
            }
        }
    }

    @Test
    fun `the rule-wise grouping loses no financial power entry`() {
        val grouped = VittiyaAdhikar.BY_RULE.sumOf { (_, rules) -> rules.size }
        assertEquals(
            "grouping by rule dropped entries",
            VittiyaAdhikar.SUBDIV_ONE.size,
            grouped,
        )
    }

    @Test
    fun `the operative GR is the 2026 revision`() {
        assertTrue(
            "the operative GR citation lost its date",
            VittiyaAdhikar.GR_2026.contains("११ ऑगस्ट २०२६"),
        )
        assertTrue(VittiyaAdhikar.SUPERSESSION_NOTE.isNotBlank())
    }

    // ── कोषागार-उपकोषागार आक्षेप ─────────────────────────────────────────────

    @Test
    fun `treasury objection topic numbers are unique`() {
        assertNoDuplicates("KoshagarAakshep.TOPICS", KoshagarAakshep.TOPICS) { it.srNo.toString() }
    }

    @Test
    fun `the per-type objection counts reconcile with the printed total`() {
        assertEquals(
            "page-1 total no longer matches the sum of the per-type counts",
            KoshagarAakshep.TOTAL_OBJECTIONS,
            KoshagarAakshep.countedTotal,
        )
    }

    @Test
    fun `every treasury objection topic has a sane page range`() {
        KoshagarAakshep.TOPICS.forEach { topic ->
            assertTrue("topic ${topic.srNo} has no title", topic.titleMr.isNotBlank())
            assertTrue("topic ${topic.srNo} has a non-positive count", topic.count > 0)
            assertTrue("topic ${topic.srNo} starts before page 1", topic.firstPage >= 1)
            assertTrue(
                "topic ${topic.srNo} ends (${topic.lastPage}) before it starts (${topic.firstPage})",
                topic.lastPage >= topic.firstPage,
            )
            assertTrue("topic ${topic.srNo} has a non-positive page count", topic.pageCount > 0)
        }
    }

    @Test
    fun `every treasury objection topic has a transcribed checklist`() {
        val missing = KoshagarAakshep.TOPICS
            .filter { AakshepChecklists.BY_TOPIC[it.srNo].isNullOrEmpty() }
            .map { "${it.srNo}. ${it.titleMr}" }

        if (missing.isNotEmpty()) {
            fail(
                "the scan was replaced by text, so every topic needs rows:\n" +
                    missing.joinToString("\n")
            )
        }
    }

    @Test
    fun `no checklist exists for a topic that was removed`() {
        val topicNumbers = KoshagarAakshep.TOPICS.map { it.srNo }.toSet()
        val orphans = AakshepChecklists.BY_TOPIC.keys.filterNot { it in topicNumbers }
        assertTrue("checklist rows for unknown topics: $orphans", orphans.isEmpty())
    }

    @Test
    fun `every checklist row states what is being checked`() {
        AakshepChecklists.BY_TOPIC.forEach { (topic, checks) ->
            checks.forEach { check ->
                assertTrue(
                    "topic $topic अ.क्र. ${check.srNo} has an empty check",
                    check.itemMr.isNotBlank(),
                )
            }
        }
    }

    // ── बंडल केलेले विषय ─────────────────────────────────────────────────────

    @Test
    fun `bundled topic ids carry the local prefix`() {
        LocalTopics.grs.keys.forEach { topicId ->
            assertTrue(
                "$topicId is served from assets but is not recognised as local",
                LocalTopics.isLocal(topicId),
            )
        }
    }

    @Test
    fun `bundled GR ids are unique across every topic`() {
        val all = LocalTopics.grs.values.flatten()
        assertNoDuplicates("LocalTopics GRs", all) { it.id }
    }

    @Test
    fun `every bundled GR is marked as bundled and is searchable`() {
        LocalTopics.grs.values.flatten().forEach { gr ->
            assertTrue("${gr.id} is not marked bundled", gr.isBundled)
            assertTrue("${gr.id} has no name", gr.name.isNotBlank())
            assertTrue("${gr.id} has no search keywords", gr.keywords.isNotBlank())
        }
    }
}
