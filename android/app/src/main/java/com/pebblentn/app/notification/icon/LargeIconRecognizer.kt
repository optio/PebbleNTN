package com.pebblentn.app.notification.icon

import android.app.Notification
import android.content.Context
import android.graphics.drawable.Icon
import android.os.SystemClock
import com.pebblentn.app.catalog.RuleFamilies
import com.pebblentn.app.rules.LayeredRules
import timber.log.Timber

/**
 * Recognises the maneuver drawn in a notification's icon: the large icon (#74), else the small icon
 * (#156). Returns null when the package has no rule that maps icons, in which case no icon is read.
 */
fun interface LargeIconRecognizer {
    fun recognize(packageName: String, notification: Notification): IconMatch?
}

/**
 * Looks up where a resource small icon points; null when it is not a resource of an installed app.
 * Replaceable in tests.
 */
fun interface SmallIconResources {
    fun name(icon: Icon): SmallIconNames.ResourceName?
}

/**
 * The device implementation: candidates from the active rules ([IconCandidates]), references from
 * the navigation app itself ([AppIconReferences]), and [IconMatcher]. The icon is read only here,
 * transiently: nothing but the matched drawable's name and a short diagnostic leaves this class
 * (REQ-SEC-003).
 *
 * The large icon comes first (CoMaps, Organic Maps, Google Maps). When it is missing or does not
 * match, the small icon is tried (#156): a resource icon by its name ([SmallIconNames]), as HERE
 * WeGo sets its turn drawable as the small icon; any other small icon by pixels, like a large icon.
 */
class RuleDrivenLargeIconRecognizer(
    private val context: Context,
    private val rules: () -> LayeredRules,
    private val references: AppIconReferences = AppIconReferences(context),
    /**
     * Packages that share rules (#113); the icon itself is always read from the posting package. Give
     * [references] the same families so it can retry a name under the family's root package.
     */
    private val families: RuleFamilies = RuleFamilies.NONE,
    private val smallIconResources: SmallIconResources = SystemSmallIconResources(context),
) : LargeIconRecognizer {

    override fun recognize(packageName: String, notification: Notification): IconMatch? {
        val candidates = IconCandidates.forPackage(rules(), packageName, families)
        if (candidates.isEmpty()) return null
        val start = SystemClock.elapsedRealtimeNanos()
        val large = AppIconReferences.largeIconAlpha(context, notification)
            ?.let { IconMatcher.match(it, references.references(packageName, candidates)) }
        val match = if (large is IconMatch.Matched) {
            large
        } else {
            val small = smallIconMatch(packageName, notification, candidates)
            when {
                small is IconMatch.Matched -> small
                large != null -> large
                small != null -> IconMatch.NoMatch("no large icon; ${(small as IconMatch.NoMatch).reason}")
                else -> IconMatch.NoMatch("no large icon")
            }
        }
        // The cost per notification (#74 acceptance); the first call per app version also renders the references.
        Timber.d("Icon match for %s in %d µs: %s", packageName, (SystemClock.elapsedRealtimeNanos() - start) / 1000, match.diagnostic)
        return match
    }

    /** The small icon's result, or null when the notification has none. */
    private fun smallIconMatch(packageName: String, notification: Notification, candidates: Map<String, String>): IconMatch? {
        val icon = notification.smallIcon ?: return null
        if (icon.type == Icon.TYPE_RESOURCE) {
            val name = smallIconResources.name(icon) ?: return IconMatch.NoMatch("small icon not found")
            return SmallIconNames.match(name, candidates, resourcePackagesToTry(packageName, families))
        }
        val alpha = AppIconReferences.iconAlpha(context, icon) ?: return IconMatch.NoMatch("small icon not loaded")
        return when (val m = IconMatcher.match(alpha, references.references(packageName, candidates))) {
            is IconMatch.Matched -> m.copy(source = "small icon")
            is IconMatch.NoMatch -> IconMatch.NoMatch("small icon: ${m.reason}")
        }
    }
}

/**
 * Reads a resource icon's package, type and entry name from the resources of the app it names. Only
 * names are read; the drawable itself is not loaded.
 */
class SystemSmallIconResources(private val context: Context) : SmallIconResources {
    override fun name(icon: Icon): SmallIconNames.ResourceName? = runCatching {
        val id = icon.resId
        if (id == 0) return null
        val resources = context.packageManager.getResourcesForApplication(icon.resPackage)
        SmallIconNames.ResourceName(
            resources.getResourcePackageName(id),
            resources.getResourceTypeName(id),
            resources.getResourceEntryName(id),
        )
    }.getOrNull()
}
