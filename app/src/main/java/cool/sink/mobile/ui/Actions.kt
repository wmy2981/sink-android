package cool.sink.mobile.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import cool.sink.mobile.R

fun copyToClipboard(context: Context, label: String, text: String) {
    val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    manager.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun openUrl(
    context: Context,
    url: String,
    useInAppBrowser: Boolean = true,
    toolbarColor: Int? = null,
): Boolean {
    val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
    val scheme = uri.scheme?.lowercase()
    if (useInAppBrowser && (scheme == "http" || scheme == "https")) {
        val launchedCustomTab = try {
            val builder = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .setUrlBarHidingEnabled(true)
            if (toolbarColor != null) {
                val colorParams = CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(toolbarColor)
                    .build()
                builder.setDefaultColorSchemeParams(colorParams)
            }
            builder.build().launchUrl(context, uri)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
        if (launchedCustomTab) return true
    }
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}

@Composable
fun rememberOpenUrl(): (String) -> Boolean {
    val context = LocalContext.current
    val useInAppBrowser = LocalSettings.current.openLinksInAppBrowser
    val toolbarColor = MaterialTheme.colorScheme.surface.toArgb()
    return remember(context, useInAppBrowser, toolbarColor) {
        { url ->
            openUrl(
                context = context,
                url = url,
                useInAppBrowser = useInAppBrowser,
                toolbarColor = toolbarColor,
            )
        }
    }
}

fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_short_link)))
}

fun buildShortUrl(baseUrl: String, slug: String): String = baseUrl.trimEnd('/') + "/" + slug
