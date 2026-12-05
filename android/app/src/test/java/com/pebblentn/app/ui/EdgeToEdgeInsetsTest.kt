package com.pebblentn.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Edge-to-edge (#153): the app draws behind the system bars (enforced from Android 15 at targetSdk
 * 35+), and Android no longer resizes the window for the keyboard. Every screen's Scaffold must
 * therefore inset its content by [androidx.compose.foundation.layout.WindowInsets.safeDrawing]:
 * system bars, display cutout and keyboard. A screen added without it would draw under a bar or
 * have its text fields covered by the keyboard.
 */
class EdgeToEdgeInsetsTest {

    private val sources = File("src/main/java").walkTopDown().filter { it.extension == "kt" }.toList()

    @Test
    fun everyScaffoldInsetsItsContentBySafeDrawing() {
        val scaffolds = sources.flatMap { file ->
            Regex("""\bScaffold\(""").findAll(file.readText()).map { file to it.range.first }.toList()
        }
        assertTrue("no Scaffold found: is the working directory the app module?", scaffolds.isNotEmpty())
        val missing = scaffolds.filterNot { (file, at) ->
            // The parameter sits in the call's first lines (after modifier, before the slots).
            file.readText().substring(at).take(400).contains("contentWindowInsets = WindowInsets.safeDrawing")
        }.map { (file, _) -> file.name }
        assertEquals("Scaffolds without safeDrawing content insets", emptyList<String>(), missing)
    }

    @Test
    fun theActivityGoesEdgeToEdge() {
        val activity = sources.single { it.name == "MainActivity.kt" }.readText()
        assertTrue(activity.contains("enableEdgeToEdge()"))
    }
}
