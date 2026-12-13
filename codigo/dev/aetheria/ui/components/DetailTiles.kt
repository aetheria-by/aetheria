package dev.aetheria.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Corner shape shared by the day screen's detail tiles.
 *
 * The old tiles grid that used to live here was removed in the 13.8.11
 * cleanup: DayScreen and MetricScreen render their tiles directly now,
 * and only this shape survives as a shared token.
 */
val LocalTileShape = staticCompositionLocalOf<Shape> { RoundedCornerShape(32.dp) }
