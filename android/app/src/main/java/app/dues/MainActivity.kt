package app.dues

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import app.dues.ui.AppRoot
import app.dues.ui.DuesTheme

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()
    private lateinit var language: String

    override fun attachBaseContext(base: Context) {
        val settings = Settings.load(base)
        language = settings.language
        val configuration = Configuration(base.resources.configuration).apply { setLocale(settings.locale) }
        super.attachBaseContext(base.createConfigurationContext(configuration))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val settings = model.settings
            val dark = when (settings.theme) {
                ThemeChoice.system -> isSystemInDarkTheme()
                ThemeChoice.light -> false
                ThemeChoice.dark -> true
            }
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(style, style)
            }
            // System pickers and dialogs take their language from the activity context.
            LaunchedEffect(settings.language) {
                if (settings.language != language) recreate()
            }
            LaunchedEffect(settings.theme) {
                if (Build.VERSION.SDK_INT >= 31) {
                    getSystemService(UiModeManager::class.java).setApplicationNightMode(
                        when (settings.theme) {
                            ThemeChoice.system -> UiModeManager.MODE_NIGHT_AUTO
                            ThemeChoice.light -> UiModeManager.MODE_NIGHT_NO
                            ThemeChoice.dark -> UiModeManager.MODE_NIGHT_YES
                        },
                    )
                }
            }
            DuesTheme(dark) { AppRoot(model) }
        }
    }

    override fun onResume() {
        super.onResume()
        model.refresh()
    }
}
