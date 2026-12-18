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

package com.example.appstaterecipes.producestate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.appstaterecipes.ui.theme.AppStateRecipesTheme

class ProduceStateActivity : ComponentActivity() {
    private val viewModel: ProduceStateViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ProduceStateViewModel(
                    backend = DemoDependencies.backend,
                    connectivityMonitor = DemoDependencies.connectivityMonitor,
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppStateRecipesTheme {
                val isOnline by DemoDependencies.connectivityMonitor.isOnline.collectAsState(
                    initial = true,
                )
                var simulateError by rememberSaveable {
                    mutableStateOf(DemoDependencies.backend.shouldFail)
                }

                ProduceStateScreen(
                    viewModel = viewModel,
                    isOnline = isOnline,
                    onOnlineChange = { online ->
                        DemoDependencies.connectivityMonitor.setOnline(online)
                    },
                    simulateError = simulateError,
                    onSimulateErrorChange = { shouldFail ->
                        simulateError = shouldFail
                        DemoDependencies.backend.shouldFail = shouldFail
                        if (isOnline) {
                            viewModel.retry()
                        }
                    },
                )
            }
        }
    }

    private object DemoDependencies {
        val backend = FakeTopicBackend()
        val connectivityMonitor = FakeConnectivityMonitor()
    }
}
