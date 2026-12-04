package app.aloft

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.aloft.data.Settings
import app.aloft.ui.AloftRoot
import app.aloft.ui.theme.AloftTheme
import app.aloft.ui.theme.C
import androidx.compose.runtime.DisposableEffect

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings: Settings? by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
            // Wait for settings so the welcome pages don't flash for someone already here.
            settings?.let { s ->
                AloftTheme(s.theme) {
                    // Dark icons on the light theme's paper, light ones in the dark.
                    val dark = C.dark
                    DisposableEffect(dark) {
                        val t = android.graphics.Color.TRANSPARENT
                        val style = if (dark) SystemBarStyle.dark(t) else SystemBarStyle.light(t, t)
                        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                        onDispose { }
                    }
                    AloftRoot(s)
                }
            }
        }
    }
}
