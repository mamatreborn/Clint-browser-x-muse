package com.jhaiian.clint.browser.webview

import android.content.Context
import android.webkit.WebSettings
import androidx.preference.PreferenceManager
import androidx.webkit.UserAgentMetadata

object GenericUserAgent {

    private const val ANDROID_VERSION = "10"
    private const val PLATFORM_VERSION = "10.0.0"
    private const val MODEL = "K"
    private const val FALLBACK_MAJOR = "134"

    fun majorVersion(defaultUserAgent: String): String =
        Regex("Chrome/(\\d+)").find(defaultUserAgent)?.groupValues?.get(1) ?: FALLBACK_MAJOR

    /**
     * The previous implementation fabricated a User-Agent out of thin air:
     * Android 10, device model "K", Chrome "<major>.0.0.0". That triple is
     * internally inconsistent with the real device and with the real
     * client hints, and bot / abuse protection can spot it instantly.
     * Both UA modes then failed for opposite reasons (real UA carries the
     * `wv` WebView marker, fabricated UA carries a fake device/version),
     * which is why toggling "Gunakan User-Agent umum" changed nothing.
     *
     * The fix keeps the real WebView UA verbatim and strips only the two
     * WebView markers: `; wv` and ` Version/4.0`. What is sent is then
     * exactly the UA real Chrome Mobile would send on this device and
     * WebView version (e.g. Chrome/160.0.8195.6 on Android 14 / Pixel 8),
     * and metadata() below derives the client hints from the same string.
     */
    fun mobile(defaultUserAgent: String): String {
        var ua = defaultUserAgent
        ua = ua.replace("; wv", "")
        ua = ua.replace(" wv", "")
        ua = ua.replace(" Version/4.0", "")
        return ua
    }

    fun fullChromeVersion(defaultUserAgent: String): String =
        Regex("Chrome/([\\d.]+)").find(defaultUserAgent)?.groupValues?.get(1)
            ?: "${majorVersion(defaultUserAgent)}.0.0.0"

    fun androidVersion(defaultUserAgent: String): String =
        Regex("Android ([\\d.]+)").find(defaultUserAgent)?.groupValues?.get(1)
            ?: ANDROID_VERSION

    fun deviceModel(defaultUserAgent: String): String {
        val inside = Regex("\\(([^)]*)\\)").find(defaultUserAgent)?.groupValues?.get(1)
            ?: return MODEL
        // "(Linux; Android 14; Pixel 8 Build/AP1A...)" -> "Pixel 8"
        val parts = inside.split(";").map { it.trim() }
        val model = parts.firstOrNull { it.isNotEmpty() && !it.startsWith("Linux") && !it.startsWith("Android") }
            ?: return MODEL
        return model.substringBefore(" Build").trim().ifEmpty { MODEL }
    }

    private fun platformVersion(androidVersion: String): String {
        val parts = androidVersion.split(".").filter { it.isNotEmpty() }
        return (parts + listOf("0", "0")).take(3).joinToString(".")
    }

    fun resolve(context: Context): String {
        val defaultUserAgent = WebSettings.getDefaultUserAgent(context)
        val enabled = PreferenceManager.getDefaultSharedPreferences(context).getBoolean("custom_user_agent", true)
        return if (enabled) mobile(defaultUserAgent) else defaultUserAgent
    }

    fun metadata(defaultUserAgent: String): UserAgentMetadata {
        val major = majorVersion(defaultUserAgent)
        // Client hints must describe the same browser the UA string does.
        // The old code sent full version "<major>.0.0.0", platform
        // "10.0.0" and model "K" regardless of the real device -- a
        // fingerprint that does not match any real browser.
        val full = fullChromeVersion(defaultUserAgent)
        val brands = listOf(
            UserAgentMetadata.BrandVersion.Builder()
                .setBrand("Chromium").setMajorVersion(major).setFullVersion(full).build(),
            UserAgentMetadata.BrandVersion.Builder()
                .setBrand("Not-A.Brand").setMajorVersion("24").setFullVersion("24.0.0.0").build(),
            UserAgentMetadata.BrandVersion.Builder()
                .setBrand("Google Chrome").setMajorVersion(major).setFullVersion(full).build()
        )
        return UserAgentMetadata.Builder()
            .setBrandVersionList(brands)
            .setFullVersion(full)
            .setMobile(true)
            .setPlatform("Android")
            .setPlatformVersion(platformVersion(androidVersion(defaultUserAgent)))
            .setModel(deviceModel(defaultUserAgent))
            .build()
    }
}
