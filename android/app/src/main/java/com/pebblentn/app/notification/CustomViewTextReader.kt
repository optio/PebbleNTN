package com.pebblentn.app.notification

import android.app.Notification
import android.content.Context
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import timber.log.Timber

/**
 * Reads the texts of a notification's custom layout (#128). Returns null when the notification has
 * no custom layout. Only called after the package passed the allowlist.
 */
fun interface CustomViewTextReader {
    fun read(packageName: String, notification: Notification): Map<String, String>?
}

/**
 * The device implementation: applies the notification's own RemoteViews off-screen, the way the
 * system shade does, and keeps only the texts of its text views, keyed by id name. The views are
 * dropped right after: no RemoteViews, image or action leaves this class (REQ-SEC-003).
 *
 * The collapsed layout ([Notification.contentView]) comes first, because it holds the current step;
 * the expanded one ([Notification.bigContentView]) only when the collapsed one has no text. Must run
 * on the main thread, where the listener's callbacks arrive: inflating views needs a looper.
 */
class RemoteViewsTextReader(private val context: Context) : CustomViewTextReader {

    @Suppress("DEPRECATION") // contentView / bigContentView are the only way to read a custom layout.
    override fun read(packageName: String, notification: Notification): Map<String, String>? {
        val layouts = listOfNotNull(notification.contentView, notification.bigContentView)
        if (layouts.isEmpty()) return null
        val start = SystemClock.elapsedRealtimeNanos()
        for (views in layouts) {
            val texts = runCatching { texts(views) }
                .onFailure { Timber.w("Custom layout of %s unreadable: %s", packageName, it.javaClass.simpleName) }
                .getOrNull()
            if (!texts.isNullOrEmpty()) {
                Timber.d("Custom layout of %s read in %d µs: %d texts", packageName, (SystemClock.elapsedRealtimeNanos() - start) / 1000, texts.size)
                return texts
            }
        }
        return null
    }

    private fun texts(views: RemoteViews): Map<String, String> {
        val root = views.apply(context, FrameLayout(context))
        val found = mutableListOf<Pair<String?, String>>()
        collect(root, found)
        return CustomViewTexts.keyed(found) { id -> runCatching { root.resources.getResourceEntryName(id) }.getOrNull() }
    }

    private fun collect(view: View, out: MutableList<Pair<String?, String>>) {
        if (view.visibility != View.VISIBLE) return
        if (view is TextView) {
            val text = view.text?.toString()
            if (!text.isNullOrBlank()) out.add((if (view.id != View.NO_ID) view.id.toString() else null) to text)
        }
        if (view is ViewGroup) for (i in 0 until view.childCount) collect(view.getChildAt(i), out)
    }
}

/** The pure part of [RemoteViewsTextReader]: naming, de-duplicating and capping the texts found. */
object CustomViewTexts {
    const val MAX_TEXTS = 24
    const val MAX_LENGTH = 200

    /**
     * [found] holds (view id as a decimal string, or null) to text, in layout order. Each text is
     * keyed by its id's name from [name]. A text without a resolvable id, or a repeated name, gets
     * `text<n>` (its position), so it is still in `customViewText`. At most [MAX_TEXTS] texts of
     * [MAX_LENGTH] characters each.
     */
    fun keyed(found: List<Pair<String?, String>>, name: (Int) -> String?): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for ((index, entry) in found.withIndex()) {
            if (out.size >= MAX_TEXTS) break
            val (id, text) = entry
            val resolved = id?.toIntOrNull()?.let(name)
            val key = resolved?.takeIf { it !in out } ?: "text$index"
            out[key] = text.trim().take(MAX_LENGTH)
        }
        return out
    }
}
