package com.pebblentn.app.update

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** REQ-ANDROID-026 (#165): who is offered Google Play, and that a "no" is kept. */
@RunWith(RobolectricTestRunner::class)
class PlayOfferTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun installStore(activityClass: String) {
        val packageManager = shadowOf(context.packageManager)
        val component = ComponentName("com.android.vending", activityClass)
        packageManager.addActivityIfNotPresent(component)
        packageManager.addIntentFilterForActivity(
            component,
            IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataScheme("market")
            },
        )
    }

    @Test
    fun aPhoneWithoutAPlayStoreIsNotOfferedIt() {
        assertFalse(PlayStore.isAvailable(context))
    }

    /** The class an Android 17 Google Play image resolves a market:// link to. */
    @Test
    fun googlesPlayStoreIsRecognised() {
        installStore("com.google.android.finsky.activities.MarketDeepLinkHandlerActivity")
        assertTrue(PlayStore.isAvailable(context))
    }

    /** microG's stand-in has the same package name, so the package alone proves nothing. */
    @Test
    fun microgsStandInIsNotThePlayStore() {
        installStore("org.microg.vending.ui.MainActivity")
        assertFalse(PlayStore.isAvailable(context))
    }

    @Test
    fun onlyTheStoresOwnNamespaceCounts() {
        assertFalse(PlayStore.isGooglePlay(null))
        assertFalse(PlayStore.isGooglePlay("com.google.android.finskyfake.Main"))
    }

    @Test
    fun askingIsTheDefaultAndANoSurvivesARestart() {
        assertFalse(PlayOfferRepository(context).declined.value)
        val repository = PlayOfferRepository(context)
        repository.declineForGood()
        assertTrue(repository.declined.value)
        assertTrue("a new instance, as after a restart or an update", PlayOfferRepository(context).declined.value)
    }
}
