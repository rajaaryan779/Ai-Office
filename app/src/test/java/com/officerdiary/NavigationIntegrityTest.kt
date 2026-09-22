package com.officerdiary

import com.officerdiary.data.DashboardTools
import com.officerdiary.data.QuickShortcuts
import com.officerdiary.ui.tools.NG_CATEGORIES
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Home-tile to navigation-graph wiring.
 *
 * `navController.navigate("route")` for a route with no `composable("route")` behind it throws
 * IllegalArgumentException the moment the tile is tapped. Nothing at build time links the two,
 * and with 23 tiles a rename on one side is easy to miss, so the graph is parsed and compared.
 */
class NavigationIntegrityTest {

    private val navigationSource: String by lazy {
        val file = ProjectFiles.source("navigation/AppNavigation.kt")
        assertTrue("AppNavigation.kt not found at ${file.absolutePath}", file.isFile)
        file.readText()
    }

    /** Every route declared as a destination, with any argument placeholders left intact. */
    private val declaredRoutes: Set<String> by lazy {
        Regex("""composable\(\s*(?:route\s*=\s*)?"([^"]+)"""")
            .findAll(navigationSource)
            .map { it.groupValues[1] }
            .toSet()
    }

    /** Destination routes reduced to their fixed prefix, e.g. "dept/{deptId}" -> "dept". */
    private val declaredPrefixes: Set<String> by lazy {
        declaredRoutes.map { it.substringBefore("/{") }.toSet()
    }

    @Test
    fun `the navigation graph was parsed`() {
        assertTrue(
            "no composable destinations found — the parser no longer matches AppNavigation.kt",
            declaredRoutes.size > 20,
        )
    }

    @Test
    fun `every home tile leads to a real destination`() {
        val dangling = DashboardTools
            .filterNot { it.route in declaredRoutes || it.route in declaredPrefixes }
            .map { "${it.id} (\"${it.labelMr}\") -> ${it.route}" }

        if (dangling.isNotEmpty()) {
            fail(
                "home tile navigates to a route with no composable — tapping it crashes:\n" +
                    dangling.joinToString("\n")
            )
        }
    }

    @Test
    fun `every quick shortcut leads to a real destination`() {
        val dangling = QuickShortcuts
            .filterNot { it.route in declaredRoutes || it.route in declaredPrefixes }
            .map { "${it.id} -> ${it.route}" }

        if (dangling.isNotEmpty()) {
            fail("quick shortcut points at a missing destination:\n" + dangling.joinToString("\n"))
        }
    }

    // ── अशासकीय / निमशासकीय वेतन निश्चिती प्रवर्ग ───────────────────────────

    @Test
    fun `every pay-fixation category leads to a real destination`() {
        val dangling = NG_CATEGORIES
            .filterNot { it.route in declaredRoutes || it.route in declaredPrefixes }
            .map { "${it.labelMr} -> ${it.route}" }

        if (dangling.isNotEmpty()) {
            fail(
                "pay-fixation category hands off to a missing destination:\n" +
                    dangling.joinToString("\n")
            )
        }
    }

    @Test
    fun `pay-fixation category labels are unique`() {
        val duplicates = NG_CATEGORIES.groupBy { it.labelMr }.filterValues { it.size > 1 }.keys
        assertTrue("duplicate pay-fixation category: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun `every pay-fixation category explains which pay scale applies`() {
        NG_CATEGORIES.forEach {
            assertTrue("category \"${it.labelMr}\" has no label", it.labelMr.isNotBlank())
            assertTrue("category \"${it.labelMr}\" has no scale note", it.subtitleMr.isNotBlank())
        }
    }

    @Test
    fun `university categories are covered in the pay-fixation tool`() {
        val universities = NG_CATEGORIES.filter { it.labelMr.contains("विद्यापीठ") }
        assertTrue(
            "university categories dropped to ${universities.size}",
            universities.size >= 14,
        )
        // Teaching posts sit on the UGC academic levels, never on the state matrix.
        val teaching = universities.filter { it.labelMr.contains("अध्यापक") }
        assertEquals("expected exactly one teaching hand-off", 1, teaching.size)
        assertEquals("ugccas", teaching.single().route)
    }

    @Test
    fun `no destination is declared twice`() {
        val all = Regex("""composable\(\s*(?:route\s*=\s*)?"([^"]+)"""")
            .findAll(navigationSource)
            .map { it.groupValues[1] }
            .toList()

        val duplicates = all.groupBy { it }.filterValues { it.size > 1 }.keys
        assertTrue("duplicate composable() routes in the graph: $duplicates", duplicates.isEmpty())
    }

    @Test
    fun `the start destination exists in the graph`() {
        val start = Regex("""startDestination\s*=\s*"([^"]+)"""")
            .find(navigationSource)
            ?.groupValues
            ?.get(1)

        assertTrue("no startDestination found in AppNavigation.kt", start != null)
        assertTrue(
            "startDestination \"$start\" has no composable",
            start in declaredRoutes || start!!.substringBefore("/{") in declaredPrefixes,
        )
    }

    @Test
    fun `every route navigated to somewhere in the app exists in the graph`() {
        // Catches a renamed destination that a screen still navigates to by its old name.
        val navigated = ProjectFiles.sourceDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .flatMap { file ->
                Regex("""navigate\(\s*"([^"{}$]+)"""")
                    .findAll(file.readText())
                    .map { file.name to it.groupValues[1] }
            }
            .toList()

        val dangling = navigated
            .filterNot { (_, route) ->
                route in declaredRoutes || route.substringBefore("/") in declaredPrefixes
            }
            .map { (file, route) -> "$file -> $route" }
            .distinct()

        if (dangling.isNotEmpty()) {
            fail("navigate() targets a route with no composable:\n" + dangling.joinToString("\n"))
        }
    }
}
