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
public val ArrowForward: ImageVector
  get() {
    if (_ArrowForward != null) {
      return _ArrowForward!!
    }
    _ArrowForward =
      ImageVector.Builder(
          autoMirror = true,
          name = "arrow_forward",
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
            moveTo(16.18f, 13f)
            horizontalLineTo(5f)
            quadTo(4.58f, 13f, 4.29f, 12.71f)
            quadTo(4f, 12.43f, 4f, 12f)
            reflectiveQuadTo(4.29f, 11.29f)
            reflectiveQuadTo(5f, 11f)
            horizontalLineTo(16.18f)
            lineTo(11.28f, 6.1f)
            quadTo(10.98f, 5.8f, 10.99f, 5.4f)
            reflectiveQuadTo(11.3f, 4.7f)
            quadTo(11.6f, 4.42f, 12f, 4.41f)
            reflectiveQuadTo(12.7f, 4.7f)
            lineToRelative(6.6f, 6.6f)
            quadToRelative(0.15f, 0.15f, 0.21f, 0.33f)
            reflectiveQuadTo(19.58f, 12f)
            reflectiveQuadToRelative(-0.06f, 0.38f)
            reflectiveQuadTo(19.3f, 12.7f)
            lineToRelative(-6.6f, 6.6f)
            quadToRelative(-0.28f, 0.27f, -0.69f, 0.27f)
            reflectiveQuadTo(11.3f, 19.3f)
            quadTo(11f, 19f, 11f, 18.59f)
            quadToRelative(0f, -0.41f, 0.3f, -0.71f)
            lineTo(16.18f, 13f)
            close()
          }
        }
        .build()
    return _ArrowForward!!
  }

private var _ArrowForward: ImageVector? = null
