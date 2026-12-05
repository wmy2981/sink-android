package cool.sink.mobile.ui.layout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material 3 window width classes based on screen width in dp:
 * - [COMPACT]: phones (< 600dp)
 * - [MEDIUM]: foldables and small tablets (600dp..839dp)
 * - [EXPANDED]: large tablets and landscape wide screens (>= 840dp)
 */
enum class AppWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED,
    ;

    val isWide: Boolean get() = this != COMPACT
    val isExpanded: Boolean get() = this == EXPANDED

    val horizontalPadding: Dp
        get() = when (this) {
            COMPACT -> 16.dp
            MEDIUM -> 24.dp
            EXPANDED -> 32.dp
        }
}

val LocalAppWidthClass = compositionLocalOf { AppWidthClass.COMPACT }

@Composable
fun rememberAppWidthClass(): AppWidthClass {
    val widthDp = LocalConfiguration.current.screenWidthDp
    return when {
        widthDp >= 840 -> AppWidthClass.EXPANDED
        widthDp >= 600 -> AppWidthClass.MEDIUM
        else -> AppWidthClass.COMPACT
    }
}

/** Centers single-column content on wide screens while staying full-width on phones. */
@Composable
fun CenteredContentBox(
    maxWidth: Dp = 840.dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            content = content,
        )
    }
}
