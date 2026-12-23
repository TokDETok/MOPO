package com.sentatsentut.mopo.domain.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

enum class ExternalLinkResult {
    OPENED,
    INVALID_URL,
    NO_BROWSER
}

object ExternalLinkHelper {

    /**
     * Strictly allows only https:// URLs and delegates opening to device browser/app via ACTION_VIEW.
     * MOPO never performs HTTP/API requests or requires INTERNET permission.
     */
    fun openHttpsLink(context: Context, rawUrl: String): ExternalLinkResult {
        val clean = rawUrl.trim()
        if (!InputValidators.isSafeHttpsUrl(clean)) {
            return ExternalLinkResult.INVALID_URL
        }
        val uri = runCatching { Uri.parse(clean) }.getOrNull()
        if (uri == null || !uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) {
            return ExternalLinkResult.INVALID_URL
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            ExternalLinkResult.OPENED
        } catch (_: ActivityNotFoundException) {
            ExternalLinkResult.NO_BROWSER
        } catch (_: SecurityException) {
            ExternalLinkResult.NO_BROWSER
        }
    }
}
