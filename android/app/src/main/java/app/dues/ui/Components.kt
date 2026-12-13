@file:OptIn(ExperimentalMaterial3Api::class)

package app.dues.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.dues.AppModel
import app.dues.R
import app.dues.Strings
import app.dues.ThemeChoice
import app.dues.core.Limits

@Composable
fun IconAction(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(icon), contentDescription = label) }
}

/** A titled surface holding related rows. */
@Composable
fun Group(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
        if (title != null) {
            Text(
                title,
                Modifier.padding(horizontal = Space.l),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(content = content)
        }
    }
}

private val rowModifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)

@Composable
private fun RowIcon(@DrawableRes icon: Int?) {
    if (icon != null) {
        Icon(
            painterResource(icon), contentDescription = null,
            Modifier.padding(end = Space.m).size(22.dp), MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, @DrawableRes icon: Int? = null, onChange: (Boolean) -> Unit) {
    Row(
        rowModifier.toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(horizontal = Space.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(icon)
        Text(label, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null)
    }
}

/** A row that shows the current value and opens a menu of alternatives. */
@Composable
fun <T> PickerRow(
    label: String, options: List<T>, selected: T, name: (T) -> String, @DrawableRes icon: Int? = null,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(
        rowModifier.clickable { open = true }.padding(horizontal = Space.l, vertical = Space.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        RowIcon(icon)
        Text(label, Modifier.weight(1f))
        Text(name(selected), color = MaterialTheme.colorScheme.primary, maxLines = 1)
        DropdownMenu(open, onDismissRequest = { open = false }) {
            for (option in options) {
                DropdownMenuItem(
                    text = { Text(name(option)) },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
fun <T> Segments(options: List<T>, selected: T, name: (T) -> String, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(Space.m)) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {},
            ) {
                Text(name(option), maxLines = 1)
            }
        }
    }
}

// The rows below are shared by the first-launch wizard and the settings screen.

@Composable
fun LanguageRow(model: AppModel, t: Strings) {
    PickerRow(
        t("language"), Strings.languages.map { it.first }, model.settings.language,
        { code -> Strings.languages.first { it.first == code }.second }, R.drawable.ic_globe,
    ) { model.update(model.settings.copy(language = it)) }
}

@Composable
fun CurrencyRow(model: AppModel, t: Strings, selected: String, onSelect: (String) -> Unit) {
    PickerRow(t("currency"), Limits.currencies, selected, ::currencyLabel, R.drawable.ic_money, onSelect)
}

@Composable
fun ThemeRow(model: AppModel, t: Strings) {
    PickerRow(
        t("theme"), ThemeChoice.entries, model.settings.theme,
        { t("theme" + it.name.replaceFirstChar(Char::uppercase)) }, R.drawable.ic_half,
    ) { model.update(model.settings.copy(theme = it)) }
}

/** Returns a callback that asks for notification permission where the system requires it. */
@Composable
fun notificationRequest(onResult: () -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onResult() }
    return {
        if (Build.VERSION.SDK_INT >= 33) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else onResult()
    }
}

@Composable
fun ReminderRows(model: AppModel, t: Strings) {
    val settings = model.settings
    SwitchRow(t("reminders"), settings.reminders, R.drawable.ic_bell) { model.update(settings.copy(reminders = it)) }
    if (settings.reminders) {
        PickerRow(
            t("remindWhen"), listOf(0, 1, 3, 7), settings.daysBefore,
            { if (it == 0) t("sameDay") else t("daysBefore$it") }, R.drawable.ic_clock,
        ) { model.update(settings.copy(daysBefore = it)) }
        PickerRow(t("remindTime"), (0..23).toList(), settings.hour, { "%02d:00".format(it) }) {
            model.update(settings.copy(hour = it))
        }
    }
}
