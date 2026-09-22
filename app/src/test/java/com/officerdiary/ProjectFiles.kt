package com.officerdiary

import java.io.File

/**
 * Locates the app module's source tree from the unit-test working directory.
 *
 * Gradle normally runs unit tests with the module directory as the working directory, but that
 * is not contractual — Android Studio and the CLI have differed. Walking up until the layout is
 * recognised keeps the manifest tests running from either.
 */
object ProjectFiles {

    val moduleDir: File by lazy {
        generateSequence(File("").absoluteFile) { it.parentFile }
            .firstOrNull { File(it, "src/main/assets").isDirectory }
            ?: error(
                "could not locate the app module from ${File("").absolutePath} — " +
                    "no ancestor contains src/main/assets"
            )
    }

    val assetsDir: File get() = File(moduleDir, "src/main/assets")

    val sourceDir: File get() = File(moduleDir, "src/main/java/com/officerdiary")

    fun asset(relativePath: String): File = File(assetsDir, relativePath)

    fun source(relativePath: String): File = File(sourceDir, relativePath)
}
