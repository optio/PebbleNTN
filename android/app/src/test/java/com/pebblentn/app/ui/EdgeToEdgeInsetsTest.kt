package com.pebblentn.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Edge-to-edge (#153): from Android 15 the app draws behind the system bars (enforced at targetSdk
 * 35+; Android 12-14 keep opaque bars, [SystemBars]), and Android no longer resizes the window for
 * the keyboard. Every screen's Scaffold must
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
    fun theActivityNeverCallsEnableEdgeToEdge() {
        // On Android 12-14 it needs the bar colour APIs Android 15 deprecated, which Play flags (#153).
        val activity = sources.single { it.name == "MainActivity.kt" }.readText()
        assertFalse(activity.contains("enableEdgeToEdge()\n") || Regex("""^\s*enableEdgeToEdge\(\)""", RegexOption.MULTILINE).containsMatchIn(activity))
        assertTrue(activity.contains("SystemBars.applyAppearance("))
    }

    @Test
    fun onlyAndroid15AndLaterDrawEdgeToEdge() {
        assertFalse(SystemBars.drawsEdgeToEdge(31))
        assertFalse(SystemBars.drawsEdgeToEdge(34))
        assertTrue(SystemBars.drawsEdgeToEdge(35))
        assertTrue(SystemBars.drawsEdgeToEdge(37))
    }

    @Test
    fun noThemeSetsADeprecatedBarAttribute() {
        val themes = File("src/main/res").walkTopDown().filter { it.name == "themes.xml" }.toList()
        assertTrue(themes.isNotEmpty())
        val deprecated = listOf("statusBarColor", "navigationBarColor", "navigationBarDividerColor", "windowLayoutInDisplayCutoutMode", "enforceNavigationBarContrast", "enforceStatusBarContrast")
        for (file in themes) for (attr in deprecated) assertFalse("${file.path} sets $attr", file.readText().contains("android:$attr"))
    }
}
