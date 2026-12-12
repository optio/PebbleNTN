package com.pebblentn.app.update

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

/** Whether this phone has Google's Play Store, for the Google Play offer (REQ-ANDROID-026). */
object PlayStore {

    /** The Play Store's code namespace. microG's stand-in has the same package name, not this one. */
    private const val PLAY_STORE_NAMESPACE = "com.google.android.finsky."

    /**
     * True when [activityClass], the screen of the `com.android.vending` package that opens store
     * links, is Google's own; null means there is none (no Play Store, or it is disabled).
     */
    fun isGooglePlay(activityClass: String?): Boolean = activityClass?.startsWith(PLAY_STORE_NAMESPACE) == true

    /**
     * Look up the Play Store's link screen. Needs `com.android.vending` in the manifest's `<queries>`.
     * Reads no network; a failed lookup is logged and means no offer.
     */
    fun isAvailable(context: Context): Boolean = try {
        val link = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}"))
            .setPackage(InstallSources.PLAY_STORE_PACKAGE)
        isGooglePlay(context.packageManager.resolveActivity(link, 0)?.activityInfo?.name)
    } catch (e: Exception) {
        Timber.w(e, "Play Store lookup failed; not offering Google Play")
        false
    }
}

/**
 * Remembers "Don't ask about Google Play again" (REQ-ANDROID-026). Stored on the phone only, kept
 * across updates, and never reset by the app: a later version does not ask again either.
 */
class PlayOfferRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _declined = MutableStateFlow(prefs.getBoolean(KEY_DECLINED, false))

    /** True once the user asked not to be asked about Google Play again. */
    val declined: StateFlow<Boolean> = _declined.asStateFlow()

    fun declineForGood() {
        _declined.value = true
        prefs.edit().putBoolean(KEY_DECLINED, true).apply()
    }

    companion object {
        private const val PREFS_NAME = "pebblentn_play_offer"
        private const val KEY_DECLINED = "declined"
    }
}
