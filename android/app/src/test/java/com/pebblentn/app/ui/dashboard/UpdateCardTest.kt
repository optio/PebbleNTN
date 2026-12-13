package com.pebblentn.app.ui.dashboard

import com.pebblentn.app.update.InstallSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * REQ-ANDROID-020 (FR5.2, FR5.4) and REQ-ANDROID-022: the update card's main source, "Other sources"
 * and the delay line.
 */
class UpdateCardTest {

    @Test
    fun fdroidCardShowsTheDelayAndOffersGitHubAndObtainium() {
        val model = updateCardModel(InstallSource.FDROID)
        assertEquals(InstallSource.FDROID, model.main)
        assertEquals(listOf(InstallSource.GITHUB, InstallSource.OBTAINIUM), model.others)
        assertTrue(model.showFdroidDelay)
    }

    @Test
    fun gitHubCardHasNoDelayAndOffersFdroidAndObtainium() {
        val model = updateCardModel(InstallSource.GITHUB)
        assertEquals(InstallSource.GITHUB, model.main)
        assertEquals(listOf(InstallSource.FDROID, InstallSource.OBTAINIUM), model.others)
        assertFalse(model.showFdroidDelay)
    }

    /** REQ-ANDROID-022 (FR2c): only the Play button, the Play delay line, no uninstall hint. */
    @Test
    fun playCardHasOnlyPlayWithItsDelayAndNoUninstallHint() {
        val model = updateCardModel(InstallSource.PLAY)
        assertEquals(InstallSource.PLAY, model.main)
        assertEquals(emptyList<InstallSource>(), model.others)
        assertFalse(model.offersOtherSources)
        assertTrue(model.showPlayDelay)
        assertFalse(model.showFdroidDelay)
        assertFalse(model.showUninstallHint)
    }

    /** REQ-ANDROID-026: Google Play is an extra, last in the list, and asked about until declined. */
    @Test
    fun withAPlayStoreEveryOtherSourceListsPlayLastAndAsksUntilDeclined() {
        for (source in listOf(InstallSource.GITHUB, InstallSource.FDROID, InstallSource.OBTAINIUM)) {
            val asks = updateCardModel(source, playStoreAvailable = true)
            assertEquals("$source stays the main source", source, asks.main)
            assertEquals("$source", InstallSource.PLAY, asks.others.last())
            assertEquals("$source", 3, asks.others.size)
            assertTrue("$source", asks.asksAboutPlay)

            val declined = updateCardModel(source, playStoreAvailable = true, playOfferDeclined = true)
            assertFalse("$source", declined.asksAboutPlay)
            assertEquals("$source still lists it", InstallSource.PLAY, declined.others.last())

            assertFalse("$source without a Play Store", updateCardModel(source).asksAboutPlay)
        }
    }

    @Test
    fun aPlayInstallIsNeverAskedAboutPlay() {
        val model = updateCardModel(InstallSource.PLAY, playStoreAvailable = true)
        assertFalse(model.asksAboutPlay)
        assertEquals(emptyList<InstallSource>(), model.others)
    }

    @Test
    fun withoutAPlayStorePlayIsNeverListedAndTheUninstallHintStays() {
        for (source in listOf(InstallSource.GITHUB, InstallSource.FDROID, InstallSource.OBTAINIUM)) {
            val model = updateCardModel(source)
            assertFalse("$source", InstallSource.PLAY in model.others)
            assertTrue("$source", model.offersOtherSources)
            assertTrue("$source", model.showUninstallHint)
            assertFalse("$source", model.showPlayDelay)
        }
    }

    @Test
    fun obtainiumCardHasNoDelayAndOffersGitHubAndFdroid() {
        val model = updateCardModel(InstallSource.OBTAINIUM)
        assertEquals(InstallSource.OBTAINIUM, model.main)
        assertEquals(listOf(InstallSource.GITHUB, InstallSource.FDROID), model.others)
        assertFalse(model.showFdroidDelay)
    }
}
