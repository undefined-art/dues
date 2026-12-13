@file:OptIn(ExperimentalMaterial3Api::class)

package app.dues.ui

import android.app.NotificationManager
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import app.dues.AppModel
import app.dues.R
import app.dues.Strings

private val action = Modifier.fillMaxWidth().heightIn(min = 52.dp)

@Composable
fun SettingsScreen(model: AppModel, t: Strings, onClose: () -> Unit) {
    val context = LocalContext.current
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) model.export(it)
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) model.import(it)
    }
    var blocked by remember { mutableStateOf(false) }
    var asked by remember { mutableStateOf(0) }
    val focused = LocalWindowInfo.current.isWindowFocused
    val askPermission = notificationRequest { asked++ }
    LaunchedEffect(model.settings.reminders) { if (model.settings.reminders) askPermission() }
    // Re-checked when returning from the system settings.
    LaunchedEffect(focused, asked) {
        blocked = !context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()
    }
    BackHandler(onBack = onClose)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t("settings")) },
                navigationIcon = { IconAction(R.drawable.ic_back, t("back"), onClose) },
            )
        },
    ) { insets ->
        Column(
            Modifier.padding(insets).verticalScroll(rememberScrollState()).padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            Group {
                LanguageRow(model, t)
                CurrencyRow(model, t, model.settings.currency) { model.update(model.settings.copy(currency = it)) }
                ThemeRow(model, t)
            }
            Group {
                ReminderRows(model, t)
                if (blocked && model.settings.reminders) {
                    BlockedNote(t) {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }
                }
            }
            Group {
                TextButton(
                    { export.launch("dues-${model.today}.json") }, action,
                    enabled = model.subscriptions.isNotEmpty(),
                ) { Labelled(R.drawable.ic_export, t("export")) }
                TextButton({ import.launch(arrayOf("application/json", "application/octet-stream")) }, action) {
                    Labelled(R.drawable.ic_import, t("import"))
                }
            }
            Text(
                t("privacy"),
                Modifier.padding(horizontal = Space.l),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BlockedNote(t: Strings, onOpen: () -> Unit) {
    val color = MaterialTheme.colorScheme.error
    Row(
        Modifier.fillMaxWidth().padding(start = Space.l, end = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.s),
    ) {
        Icon(painterResource(R.drawable.ic_bell), contentDescription = null, Modifier.size(16.dp), color)
        Text(t("notificationsBlocked"), Modifier.weight(1f), color = color, style = MaterialTheme.typography.bodySmall)
        TextButton(onOpen) { Text(t("openSystemSettings"), style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
private fun RowScope.Labelled(@DrawableRes icon: Int, label: String) {
    Icon(painterResource(icon), contentDescription = null, Modifier.padding(end = Space.m).size(22.dp))
    Text(label, Modifier.weight(1f))
}
