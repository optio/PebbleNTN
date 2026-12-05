package com.pebblentn.app.notification.icon

/**
 * Recognises a maneuver from a notification's small icon by its resource name (#156). HERE WeGo posts
 * no large icon: its turn card sets `Notification.icon` to its own `notification_<maneuver>`
 * drawable, and those names are the keys of its `maneuverMap`. A resource name is exact, so no pixel
 * comparison is needed.
 *
 * Only a drawable of the posting package (or of its rule family's root, [resourcePackagesToTry]) can
 * match, so an icon of another app that happens to share a name never becomes an arrow. The app's
 * logo (any name that is not a candidate) is a [IconMatch.NoMatch]. Pure.
 */
object SmallIconNames {
    /** Where a resource icon points: its package, type ("drawable", "mipmap", ...) and entry name. */
    data class ResourceName(val resourcePackage: String, val type: String, val entry: String)

    const val SOURCE = "small icon, by name"

    /**
     * @param candidates drawable name → maneuver ([IconCandidates]).
     * @param resourcePackages the packages the drawable may come from, in order.
     */
    fun match(name: ResourceName, candidates: Map<String, String>, resourcePackages: List<String>): IconMatch {
        val maneuver = candidates[name.entry]
        return when {
            name.type != "drawable" -> IconMatch.NoMatch("small icon is a ${name.type}")
            name.resourcePackage !in resourcePackages -> IconMatch.NoMatch("small icon from another package")
            maneuver == null -> IconMatch.NoMatch("small icon ${name.entry} is not a turn")
            else -> IconMatch.Matched(name.entry, maneuver, 0.0, null, SOURCE)
        }
    }
}
