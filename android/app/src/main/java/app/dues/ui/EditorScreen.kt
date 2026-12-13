@file:OptIn(ExperimentalMaterial3Api::class)

package app.dues.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.dues.AppModel
import app.dues.Strings
import app.dues.core.Category
import app.dues.core.CycleUnit
import app.dues.core.Limits
import app.dues.core.Subscription
import app.dues.core.parseAmount
import app.dues.cycleName
import app.dues.date
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import java.util.UUID

private val presets = listOf(
    CycleUnit.week to 1, CycleUnit.week to 2, CycleUnit.month to 1,
    CycleUnit.month to 3, CycleUnit.month to 6, CycleUnit.year to 1,
)

private fun editable(amount: Long, locale: Locale): String {
    val cents = amount % 100
    val separator = DecimalFormatSymbols.getInstance(locale).decimalSeparator
    return "${amount / 100}" + if (cents == 0L) "" else "$separator${"%02d".format(cents)}"
}

@Composable
fun EditorScreen(model: AppModel, t: Strings, existing: Subscription?, onClose: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var amount by rememberSaveable { mutableStateOf(existing?.let { editable(it.amount, model.settings.locale) } ?: "") }
    var currency by rememberSaveable { mutableStateOf(existing?.currency ?: model.settings.currency) }
    var unit by rememberSaveable { mutableStateOf(existing?.unit ?: CycleUnit.month) }
    var every by rememberSaveable { mutableIntStateOf(existing?.every ?: 1) }
    var day by rememberSaveable { mutableStateOf((existing?.date ?: model.today).toString()) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: Category.other) }
    var paused by rememberSaveable { mutableStateOf(existing?.paused ?: false) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    var custom by rememberSaveable { mutableStateOf((unit to every) !in presets) }
    var choosingCategory by remember { mutableStateOf(false) }

    val result = parseAmount(amount)?.takeIf { name.isNotBlank() }?.let { price ->
        Subscription(
            existing?.id ?: UUID.randomUUID().toString(), name.trim(), price, currency,
            every, unit, LocalDate.parse(day), paused, category,
        )
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (existing == null) focus.requestFocus() }
    BackHandler(onBack = onClose)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = { TextButton(onClose) { Text(t("cancel")) } },
                actions = {
                    TextButton({ if (result != null && model.save(result)) onClose() }, enabled = result != null) {
                        Text(t("save"))
                    }
                },
            )
        },
    ) { insets ->
        Column(
            Modifier.padding(insets).imePadding().verticalScroll(rememberScrollState()).padding(Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.xl),
        ) {
            Group {
                Row(
                    Modifier.padding(start = Space.l, top = Space.s),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box {
                        val label = "${t("category")}: ${t(category.name)}"
                        CategoryTile(
                            category,
                            modifier = Modifier.clickable { choosingCategory = true }.semantics { contentDescription = label },
                        )
                        DropdownMenu(choosingCategory, onDismissRequest = { choosingCategory = false }) {
                            CategoryGrid(t, category) {
                                category = it
                                choosingCategory = false
                            }
                        }
                    }
                    TextField(
                        name,
                        { if (it.codePointCount(0, it.length) <= Limits.NAME_LENGTH) name = it },
                        Modifier.fillMaxWidth().focusRequester(focus),
                        placeholder = { Text(t("name")) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        singleLine = true,
                        colors = plainField(),
                    )
                }
                HorizontalDivider(Modifier.padding(horizontal = Space.l))
                Row(Modifier.padding(end = Space.s), verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        amount,
                        { amount = it },
                        Modifier.weight(1f),
                        placeholder = { Text(t("amount")) },
                        textStyle = MaterialTheme.typography.titleLarge,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = plainField(),
                    )
                    Box {
                        var open by remember { mutableStateOf(false) }
                        TextButton({ open = true }) { Text(currencyLabel(currency)) }
                        DropdownMenu(open, onDismissRequest = { open = false }) {
                            for (code in Limits.currencies) {
                                DropdownMenuItem(
                                    text = { Text(currencyLabel(code)) },
                                    onClick = {
                                        currency = code
                                        open = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Group {
                // `null` stands for the custom interval.
                PickerRow(
                    t("repeat"), presets + null, if (custom) null else unit to every,
                    { if (it == null) t("custom") else cycleName(t, it.first, it.second) },
                ) { choice ->
                    custom = choice == null
                    if (choice != null) {
                        unit = choice.first
                        every = choice.second
                    }
                }
                if (custom) {
                    Segments(CycleUnit.entries, unit, { t(it.name) }) { unit = it }
                    Row(
                        Modifier.fillMaxWidth().padding(start = Space.l, end = Space.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(t("interval", "n" to every), Modifier.weight(1f))
                        TextButton({ every-- }, enabled = every > Limits.every.first) { Text("−") }
                        TextButton({ every++ }, enabled = every < Limits.every.last) { Text("+") }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickable { pickingDate = true }.heightIn(min = 52.dp)
                        .padding(horizontal = Space.l),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(t("paymentDate"), Modifier.weight(1f))
                    Text(date(LocalDate.parse(day), model.settings.locale), color = MaterialTheme.colorScheme.primary)
                }
            }

            if (existing != null) {
                Group {
                    SwitchRow(t("pause"), paused) { paused = it }
                    TextButton({ confirmingDelete = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(t("delete"), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }

    if (pickingDate) {
        // The picker works in UTC midnights.
        val state = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.parse(day).toEpochDay() * 86_400_000,
            yearRange = Limits.years,
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let {
                        day = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    pickingDate = false
                }) { Text(t("done")) }
            },
            dismissButton = { TextButton({ pickingDate = false }) { Text(t("cancel")) } },
        ) {
            DatePicker(state)
        }
    }

    if (confirmingDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            text = { Text(t("deleteConfirm", "name" to existing.name)) },
            confirmButton = {
                TextButton({
                    confirmingDelete = false
                    if (model.delete(existing.id)) onClose()
                }) { Text(t("delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton({ confirmingDelete = false }) { Text(t("cancel")) } },
        )
    }
}

/** A text field that sits directly on its group, without its own box. */
@Composable
private fun plainField() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
)
