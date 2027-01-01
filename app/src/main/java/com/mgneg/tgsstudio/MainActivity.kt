package com.mgneg.tgsstudio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.mgneg.tgsstudio.ui.TgsEditorScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val neoBentoDark = darkColorScheme(
                primary = Color(0xFFBAFA2E),       // Electric Acid Lime
                onPrimary = Color(0xFF121218),     // Crisp Black on Lime
                secondary = Color(0xFF6C47FF),     // Royal Electric Purple
                onSecondary = Color.White,
                tertiary = Color(0xFF66F0E3),      // Mint Cyan Accent
                background = Color(0xFF14141C),    // Deep Obsidian Charcoal
                surface = Color(0xFF1F1F2B),       // Dark Bento Card
                surfaceVariant = Color(0xFF292938),
                onBackground = Color.White,
                onSurface = Color.White,
                onSurfaceVariant = Color(0xFFB4B4C7)
            )
            MaterialTheme(colorScheme = neoBentoDark) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    TgsEditorScreen()
                }
            }
        }
    }
}
