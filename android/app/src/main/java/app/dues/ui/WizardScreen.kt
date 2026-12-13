package app.dues.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.dues.AppModel
import app.dues.R
import app.dues.Strings
import app.dues.core.Limits
import app.dues.date
import app.dues.money
import java.util.Currency

private val titles = listOf("language", "currency", "reminders", "theme")
private val hints = listOf("hintLanguage", "hintCurrency", "hintReminders", "hintTheme")
private val glyphs = mapOf("en" to "Aa", "ru" to "Яя", "pl" to "Łł", "de" to "Ää")

@Composable
fun WizardScreen(model: AppModel, t: Strings) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        if (it != null) model.import(it)
    }
    val finish = { model.update(model.settings.copy(onboarded = true)) }
    val askPermission = notificationRequest(finish)
    BackHandler(enabled = step > 0) { step-- }

    Scaffold(
        bottomBar = {
            Controls(t, step, onBack = { step-- }) {
                when {
                    step < titles.lastIndex -> step++
                    model.settings.reminders -> askPermission()
                    else -> finish()
                }
            }
        },
    ) { insets ->
        AnimatedContent(
            step,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                slideInHorizontally { it / 3 * direction } + fadeIn() togetherWith fadeOut()
            },
            label = "step",
        ) { current ->
            Column(
                Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState()).padding(Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.xl),
            ) {
                if (current == 0) MarkCluster()
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text(
                        t(titles[current]),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        t(hints[current]),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when (current) {
                    0 -> Languages(model, t) { import.launch(arrayOf("application/json", "application/octet-stream")) }
                    1 -> Currencies(model)
                    2 -> ReminderSetup(model, t)
                    else -> ThemeCards(model, t)
                }
            }
        }
    }
}

@Composable
private fun Controls(t: Strings, step: Int, onBack: () -> Unit, onNext: () -> Unit) {
    val last = step == titles.lastIndex
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).navigationBarsPadding()
            .padding(horizontal = Space.xl, vertical = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        Row(
            Modifier.clearAndSetSemantics { contentDescription = t("step", "n" to step + 1, "total" to titles.size) },
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            titles.indices.forEach { index ->
                Box(
                    Modifier.animateContentSize().size(width = if (index == step) 24.dp else 8.dp, height = 8.dp)
                        .background(
                            if (index == step) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                            CircleShape,
                        ),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (step > 0) {
            FilledIconButton(
                onBack, Modifier.size(48.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
            ) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = t("back"))
            }
        }
        Button(onNext, Modifier.heightIn(min = 48.dp)) {
            Text(t(if (last) "start" else "next"))
            Spacer(Modifier.width(Space.s))
            Icon(
                painterResource(if (last) R.drawable.ic_check else R.drawable.ic_forward),
                contentDescription = null,
                Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun <T> Tiles(options: List<T>, columns: Int, tile: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        for (row in options.chunked(columns)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
                for (option in row) tile(option, Modifier.weight(1f))
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun Languages(model: AppModel, t: Strings, onImport: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.l)) {
        Tiles(Strings.languages, 2) { (code, name), modifier ->
            ChoiceTile(model.settings.language == code, { model.update(model.settings.copy(language = code)) }, modifier) {
                Text(
                    glyphs.getValue(code),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
                Text(name, style = MaterialTheme.typography.titleSmall)
            }
        }
        TextButton(onImport) {
            Icon(painterResource(R.drawable.ic_import), contentDescription = null, Modifier.size(20.dp))
            Spacer(Modifier.width(Space.s))
            Text(t("import"))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            val color = MaterialTheme.colorScheme.onSurfaceVariant
            Icon(painterResource(R.drawable.ic_lock), contentDescription = null, Modifier.size(16.dp), color)
            Text(t("privacy"), style = MaterialTheme.typography.bodySmall, color = color)
        }
    }
}

@Composable
private fun Currencies(model: AppModel) {
    Tiles(Limits.currencies, 3) { code, modifier ->
        ChoiceTile(model.settings.currency == code, { model.update(model.settings.copy(currency = code)) }, modifier) {
            Text(
                currencySymbol(code),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                code,
                Modifier.clearAndSetSemantics {
                    contentDescription = Currency.getInstance(code).getDisplayName(model.settings.locale)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Reminder settings under a live preview of the notification they produce. */
@Composable
private fun ReminderSetup(model: AppModel, t: Strings) {
    val settings = model.settings
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Surface(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = if (settings.reminders) 6.dp else 0.dp,
        ) {
            Row(
                Modifier.padding(Space.l),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                Mark(40.dp)
                Column(Modifier.weight(1f)) {
                    Text(t("music"), fontWeight = FontWeight.SemiBold)
                    Text(
                        t(
                            "reminderBody",
                            "amount" to money(999, settings.currency, settings.locale),
                            "date" to date(model.today.plusDays(settings.daysBefore.toLong()), settings.locale),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    "%02d:00".format(settings.hour),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Group {
            SwitchRow(t("reminders"), settings.reminders, R.drawable.ic_bell) {
                model.update(settings.copy(reminders = it))
            }
        }
        if (settings.reminders) {
            Tiles(listOf(0, 1, 3, 7), 2) { days, modifier ->
                ChoiceTile(
                    settings.daysBefore == days, { model.update(settings.copy(daysBefore = days)) }, modifier, 48.dp,
                ) {
                    Text(
                        t(if (days == 0) "sameDay" else "daysBefore$days"),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }
            Group {
                PickerRow(
                    t("remindTime"), (0..23).toList(), settings.hour, { "%02d:00".format(it) }, R.drawable.ic_clock,
                ) { model.update(settings.copy(hour = it)) }
            }
        }
    }
}
