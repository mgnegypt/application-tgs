package com.mgneg.tgsstudio

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mgneg.tgsstudio.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val vm: TgsEditorViewModel = viewModel()
            val context = LocalContext.current
            val state by vm.uiState.collectAsState()

            LaunchedEffect(Unit) {
                vm.initializeAppPreferences(context)
            }

            // Update Android 15+ system bar icon contrast dynamically for Dark vs Light mode
            LaunchedEffect(state.themeMode) {
                if (state.themeMode.isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    )
                }
            }

            val palette = if (state.themeMode.isDark) DarkStudioPalette else LightStudioPalette
            val materialScheme = studioMaterialColorScheme(state.themeMode)

            MaterialTheme(colorScheme = materialScheme) {
                CompositionLocalProvider(
                    LocalLayoutDirection provides state.language.layoutDirection,
                    LocalStudioPalette provides palette,
                    LocalAppLanguage provides state.language
                ) {
                    TgsEditorScreen(vm = vm)
                }
            }
        }
    }
}
