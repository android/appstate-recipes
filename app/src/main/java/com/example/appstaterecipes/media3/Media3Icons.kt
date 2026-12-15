/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.appstaterecipes.media3

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun materialIcon(
    name: String,
    autoMirror: Boolean = false,
    block: PathBuilder.() -> Unit,
): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
    autoMirror = autoMirror,
).apply {
    path(
        fill = SolidColor(Color.Black),
        fillAlpha = 1f,
        stroke = null,
        strokeAlpha = 1f,
        strokeLineWidth = 1f,
        strokeLineCap = StrokeCap.Butt,
        strokeLineJoin = StrokeJoin.Bevel,
        strokeLineMiter = 1f,
        pathFillType = PathFillType.NonZero,
        pathBuilder = block,
    )
}.build()

internal val PlayArrowIcon: ImageVector by lazy {
    materialIcon("play_arrow") {
        moveTo(8f, 5f)
        verticalLineToRelative(14f)
        lineToRelative(11f, -7f)
        close()
    }
}

internal val PauseIcon: ImageVector by lazy {
    materialIcon("pause") {
        moveTo(6f, 19f)
        horizontalLineToRelative(4f)
        verticalLineTo(5f)
        horizontalLineTo(6f)
        verticalLineToRelative(14f)
        close()
        moveTo(14f, 5f)
        verticalLineToRelative(14f)
        horizontalLineToRelative(4f)
        verticalLineTo(5f)
        horizontalLineToRelative(-4f)
        close()
    }
}

internal val SkipPreviousIcon: ImageVector by lazy {
    materialIcon("skip_previous", autoMirror = true) {
        moveTo(6f, 6f)
        horizontalLineToRelative(2f)
        verticalLineToRelative(12f)
        horizontalLineTo(6f)
        close()
        moveTo(9.5f, 12f)
        lineToRelative(8.5f, 6f)
        verticalLineTo(6f)
        close()
    }
}

internal val SkipNextIcon: ImageVector by lazy {
    materialIcon("skip_next", autoMirror = true) {
        moveTo(6f, 18f)
        lineToRelative(8.5f, -6f)
        lineTo(6f, 6f)
        verticalLineToRelative(12f)
        close()
        moveTo(16f, 6f)
        verticalLineToRelative(12f)
        horizontalLineToRelative(2f)
        verticalLineTo(6f)
        horizontalLineToRelative(-2f)
        close()
    }
}

internal val FavoriteIcon: ImageVector by lazy {
    materialIcon("favorite") {
        moveTo(12f, 21.35f)
        lineToRelative(-1.45f, -1.32f)
        curveTo(5.4f, 15.36f, 2f, 12.28f, 2f, 8.5f)
        curveTo(2f, 5.42f, 4.42f, 3f, 7.5f, 3f)
        curveToRelative(1.74f, 0f, 3.41f, 0.81f, 4.5f, 2.09f)
        curveTo(13.09f, 3.81f, 14.76f, 3f, 16.5f, 3f)
        curveTo(19.58f, 3f, 22f, 5.42f, 22f, 8.5f)
        curveToRelative(0f, 3.78f, -3.4f, 6.86f, -8.55f, 11.54f)
        lineTo(12f, 21.35f)
        close()
    }
}

internal val FavoriteBorderIcon: ImageVector by lazy {
    materialIcon("favorite_border") {
        moveTo(16.5f, 3f)
        curveToRelative(-1.74f, 0f, -3.41f, 0.81f, -4.5f, 2.09f)
        curveTo(10.91f, 3.81f, 9.24f, 3f, 7.5f, 3f)
        curveTo(4.42f, 3f, 2f, 5.42f, 2f, 8.5f)
        curveToRelative(0f, 3.78f, 3.4f, 6.86f, 8.55f, 11.54f)
        lineTo(12f, 21.35f)
        lineToRelative(1.45f, -1.32f)
        curveTo(18.6f, 15.36f, 22f, 12.28f, 22f, 8.5f)
        curveTo(22f, 5.42f, 19.58f, 3f, 16.5f, 3f)
        close()
        moveTo(12.1f, 18.55f)
        lineToRelative(-0.1f, 0.1f)
        lineToRelative(-0.1f, -0.1f)
        curveTo(7.14f, 14.24f, 4f, 11.39f, 4f, 8.5f)
        curveTo(4f, 6.5f, 5.5f, 5f, 7.5f, 5f)
        curveToRelative(1.54f, 0f, 3.04f, 0.99f, 3.57f, 2.36f)
        horizontalLineToRelative(1.87f)
        curveTo(13.46f, 5.99f, 14.96f, 5f, 16.5f, 5f)
        curveToRelative(2f, 0f, 3.5f, 1.5f, 3.5f, 3.5f)
        curveToRelative(0f, 2.89f, -3.14f, 5.74f, -7.9f, 10.05f)
        close()
    }
}

internal val MusicNoteIcon: ImageVector by lazy {
    materialIcon("music_note") {
        moveTo(12f, 3f)
        verticalLineToRelative(10.55f)
        curveToRelative(-0.59f, -0.34f, -1.27f, -0.55f, -2f, -0.55f)
        curveToRelative(-2.21f, 0f, -4f, 1.79f, -4f, 4f)
        reflectiveCurveToRelative(1.79f, 4f, 4f, 4f)
        reflectiveCurveToRelative(4f, -1.79f, 4f, -4f)
        verticalLineTo(7f)
        horizontalLineToRelative(4f)
        verticalLineTo(3f)
        horizontalLineToRelative(-6f)
        close()
    }
}
