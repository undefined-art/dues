package app.dues.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.dues.AppModel
import app.dues.Strings

private const val HOME = "home"
private const val SETTINGS = "settings"
private const val EDITOR = "editor:"

@Composable
fun AppRoot(model: AppModel) {
    val context = LocalContext.current
    val t = remember(model.settings.language) { Strings(context, model.settings.language) }
    var screen by rememberSaveable { mutableStateOf(HOME) }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            if (!model.settings.onboarded) {
                WizardScreen(model, t)
            } else {
                AnimatedContent(screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { current ->
                    when {
                        current == SETTINGS -> SettingsScreen(model, t) { screen = HOME }
                        current.startsWith(EDITOR) -> {
                            val id = current.removePrefix(EDITOR)
                            EditorScreen(model, t, model.subscriptions.firstOrNull { it.id == id }) { screen = HOME }
                        }
                        else -> HomeScreen(model, t, onSettings = { screen = SETTINGS }) { screen = EDITOR + (it ?: "") }
                    }
                }
            }
        }
    }

    model.notice?.let { notice ->
        AlertDialog(
            onDismissRequest = { model.notice = null },
            text = { Text(t(notice.key, *notice.arguments)) },
            confirmButton = { TextButton({ model.notice = null }) { Text("OK") } },
        )
    }
}
