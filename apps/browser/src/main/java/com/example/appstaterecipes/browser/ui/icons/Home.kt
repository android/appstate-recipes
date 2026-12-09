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

package com.example.appstaterecipes.browser.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("CheckReturnValue")
public val Home: ImageVector
  get() {
    if (_Home != null) {
      return _Home!!
    }
    _Home =
      ImageVector.Builder(
          name = "home",
          defaultWidth = 24.dp,
          defaultHeight = 24.dp,
          viewportWidth = 24f,
          viewportHeight = 24f,
        )
        .apply {
          path(
            fill = SolidColor(Color.Black),
            fillAlpha = 1f,
            stroke = null,
            strokeAlpha = 1f,
            strokeLineWidth = 1f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Bevel,
            strokeLineMiter = 1f,
            pathFillType = PathFillType.Companion.NonZero,
          ) {
            moveTo(4f, 19f)
            verticalLineTo(10f)
            quadTo(4f, 9.52f, 4.21f, 9.1f)
            quadTo(4.43f, 8.67f, 4.8f, 8.4f)
            lineToRelative(6f, -4.5f)
            quadTo(11.33f, 3.5f, 12f, 3.5f)
            reflectiveQuadToRelative(1.2f, 0.4f)
            lineToRelative(6f, 4.5f)
            quadToRelative(0.38f, 0.28f, 0.59f, 0.7f)
            quadTo(20f, 9.52f, 20f, 10f)
            verticalLineToRelative(9f)
            quadToRelative(0f, 0.82f, -0.59f, 1.41f)
            reflectiveQuadTo(18f, 21f)
            horizontalLineTo(15f)
            quadToRelative(-0.42f, 0f, -0.71f, -0.29f)
            quadTo(14f, 20.43f, 14f, 20f)
            verticalLineTo(15f)
            quadToRelative(0f, -0.43f, -0.29f, -0.71f)
            reflectiveQuadTo(13f, 14f)
            horizontalLineTo(11f)
            quadToRelative(-0.42f, 0f, -0.71f, 0.29f)
            reflectiveQuadTo(10f, 15f)
            verticalLineToRelative(5f)
            quadToRelative(0f, 0.43f, -0.29f, 0.71f)
            reflectiveQuadTo(9f, 21f)
            horizontalLineTo(6f)
            quadTo(5.18f, 21f, 4.59f, 20.41f)
            reflectiveQuadTo(4f, 19f)
            close()
          }
        }
        .build()
    return _Home!!
  }

private var _Home: ImageVector? = null
