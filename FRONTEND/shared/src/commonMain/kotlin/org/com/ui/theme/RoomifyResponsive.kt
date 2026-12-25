package org.com.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared responsive width breakpoints for Compose Multiplatform
 * (Phones, Foldables, Tablets, Desktop, and Web).
 */
enum class RoomifyWindowWidthClass {
    /** Phones in portrait (< 600dp). */
    COMPACT,
    /** Large phones in landscape, foldables, and small tablets (600dp..839dp). */
    MEDIUM,
    /** Tablets in landscape, laptops, and desktop/web (>= 840dp). */
    EXPANDED
}

object RoomifyBreakpoints {
    val CompactMax: Dp = 600.dp
    val MediumMax: Dp = 840.dp
    val LargeDesktopMin: Dp = 1200.dp

    fun widthClass(maxWidth: Dp): RoomifyWindowWidthClass = when {
        maxWidth < CompactMax -> RoomifyWindowWidthClass.COMPACT
        maxWidth < MediumMax -> RoomifyWindowWidthClass.MEDIUM
        else -> RoomifyWindowWidthClass.EXPANDED
    }

    fun horizontalPadding(maxWidth: Dp): Dp = when {
        maxWidth < CompactMax -> 14.dp
        maxWidth < MediumMax -> 20.dp
        else -> 24.dp
    }

    fun contentMaxWidth(maxWidth: Dp): Dp = when {
        maxWidth < CompactMax -> maxWidth
        maxWidth < MediumMax -> 760.dp
        else -> 1280.dp
    }
}

/**
 * Places two sibling fields or blocks side-by-side on medium/expanded screens
 * and stacks them vertically on compact phones so text fields never crush.
 */
@Composable
fun ResponsiveTwoColumn(
    isCompact: Boolean,
    modifier: Modifier = Modifier,
    spacing: Dp = 10.dp,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit
) {
    if (isCompact) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(spacing)
        ) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            verticalAlignment = verticalAlignment
        ) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    }
}
