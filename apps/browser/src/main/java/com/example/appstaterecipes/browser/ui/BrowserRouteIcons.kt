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

package com.example.appstaterecipes.browser.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import com.example.appstaterecipes.browser.R
import com.example.appstaterecipes.browser.model.BrowserRoute

/**
 * Returns the corresponding Material icon for this [BrowserRoute].
 */
internal val BrowserRoute.icon: ImageVector
    @Composable
    get() = when (this) {
        is BrowserRoute.Home -> Icons.Rounded.Home
        is BrowserRoute.Search -> Icons.Rounded.Search
        is BrowserRoute.Article -> ImageVector.vectorResource(R.drawable.ic_description_24)
    }
