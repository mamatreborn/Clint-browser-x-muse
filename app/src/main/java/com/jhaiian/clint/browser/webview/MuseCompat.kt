package com.jhaiian.clint.browser.webview

/**
 * Muse compatibility (muse.ai).
 *
 * Muse spaces (e.g. DLSTORY Studio) fail to load in Clint while they load
 * fine in Chrome, even with QuiverGuard, Website Blocker, Data Saver,
 * third-party-cookie blocking and HTTPS-only mode all off, on a modern
 * System WebView, in a normal (non-incognito) tab, with the generic
 * User-Agent both on and off.
 *
 * The remaining breakage comes from Clint behaviour that is always on and
 * has no settings toggle: document-start scripts injected into every
 * frame (which replace window.Notification, navigator.clipboard,
 * window.open and document.visibilityState, and hook HTMLMediaElement),
 * per-request interception in shouldInterceptRequest, URL rewriting in
 * shouldOverrideUrlLoading, and a fabricated User-Agent / client hints.
 *
 * For muse.ai (including subdomains, which host the spaces) Clint now
 * behaves like a plain WebView: no request interception, no URL
 * rewriting, no "open in app" diversion, and every injected script
 * no-ops (see the MuseCompat guard at the top of each script in
 * app/src/main/assets/JavaScript/).
 */
object MuseCompat {

    fun isMuseHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase().trimEnd('.')
        return h == "muse.ai" || h.endsWith(".muse.ai")
    }

    fun isMuseUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val host = runCatching { android.net.Uri.parse(url).host }.getOrNull()
        return isMuseHost(host)
    }
}
