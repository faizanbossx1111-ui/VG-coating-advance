package com.vg.aistudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vg.aistudio.core.designsystem.theme.GlassEngineConfig
import com.vg.aistudio.core.designsystem.theme.GlassPreferencesStore
import com.vg.aistudio.core.designsystem.theme.VgAiStudioTheme
import com.vg.aistudio.navigation.VgStudioShell
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var glassPreferencesStore: GlassPreferencesStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val glassConfig by glassPreferencesStore.configFlow.collectAsStateWithLifecycle(
                initialValue = GlassEngineConfig()
            )
            VgAiStudioTheme(glassConfig = glassConfig) {
                VgStudioShell()
            }
        }
    }
}
