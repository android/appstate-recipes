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

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.appstaterecipes.browser.model.BrowserRoute
import com.example.appstaterecipes.browser.ui.icons.Description
import com.example.appstaterecipes.browser.ui.icons.Home
import com.example.appstaterecipes.browser.ui.icons.Search

/**
 * Returns the corresponding Material icon for this [BrowserRoute].
 */
internal val BrowserRoute.icon: ImageVector
    get() = when (this) {
        is BrowserRoute.Home -> Home
        is BrowserRoute.Search -> Search
        is BrowserRoute.Article -> Description
    }
