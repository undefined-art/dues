@file:OptIn(ExperimentalMaterial3Api::class)

package app.dues.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.dues.AppModel
import app.dues.R
import app.dues.Strings
import app.dues.core.CycleUnit
import app.dues.core.Subscription
import app.dues.core.nextPayment
import app.dues.cycleName
import app.dues.date
import app.dues.money
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun HomeScreen(model: AppModel, t: Strings, onSettings: () -> Unit, onEdit: (String?) -> Unit) {
    val locale = model.settings.locale
    val active = remember(model.subscriptions, model.today) {
        model.subscriptions.filterNot { it.paused }
            .map { it to it.nextPayment(model.today) }
            .sortedWith(compareBy<Pair<Subscription, LocalDate>> { it.second }.thenBy { it.first.name })
    }
    val paused = remember(model.subscriptions) { model.subscriptions.filter { it.paused }.sortedBy { it.name } }

    fun relative(day: LocalDate) = when (val days = ChronoUnit.DAYS.between(model.today, day)) {
        0L -> t("today")
        1L -> t("tomorrow")
        in 2L..30L -> t("inDays", "n" to days)
        else -> date(day, locale)
    }

    fun cycle(subscription: Subscription) = cycleName(t, subscription.unit, subscription.every)

    fun detail(subscription: Subscription, next: LocalDate) =
        // Monthly is the norm, so only other cycles are spelled out.
        if (subscription.unit == CycleUnit.month && subscription.every == 1) relative(next)
        else "${relative(next)} · ${cycle(subscription)}"

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.m),
                    ) {
                        Mark(34.dp)
                        Text(t("appName"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                },
                actions = { IconAction(R.drawable.ic_settings, t("settings"), onSettings) },
            )
        },
        floatingActionButton = {
            if (model.subscriptions.isNotEmpty()) {
                FloatingActionButton(
                    { onEdit(null) },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = t("add"))
                }
            }
        },
    ) { insets ->
        if (model.subscriptions.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(insets).padding(Space.xl),
                verticalArrangement = Arrangement.spacedBy(Space.xl, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MarkCluster()
                Column(
                    verticalArrangement = Arrangement.spacedBy(Space.s),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(t("emptyTitle"), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Text(
                        t("emptyHint"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Button({ onEdit(null) }, Modifier.heightIn(min = 48.dp)) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = null)
                    Spacer(Modifier.width(Space.s))
                    Text(t("add"))
                }
            }
            return@Scaffold
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Space.l, end = Space.l,
                top = insets.calculateTopPadding(), bottom = insets.calculateBottomPadding() + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            if (active.isNotEmpty()) {
                item(key = "summary") {
                    Column(Modifier.padding(bottom = Space.s)) { SummaryCard(model, t) }
                }
            }
            items(active, key = { it.first.id }) { (subscription, next) ->
                SubscriptionRow(
                    subscription, detail(subscription, next),
                    soon = ChronoUnit.DAYS.between(model.today, next) <= 3,
                    money(subscription.amount, subscription.currency, locale), Modifier.animateItem(),
                ) { onEdit(subscription.id) }
            }
            if (paused.isNotEmpty()) {
                item(key = "paused") {
                    Spacer(Modifier.height(Space.m))
                    Text(
                        t("paused"),
                        Modifier.padding(horizontal = Space.l),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(paused, key = { it.id }) { subscription ->
                    SubscriptionRow(
                        subscription, cycle(subscription), soon = false,
                        money(subscription.amount, subscription.currency, locale),
                        Modifier.animateItem().alpha(0.55f),
                    ) { onEdit(subscription.id) }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionRow(
    subscription: Subscription, detail: String, soon: Boolean, price: String, modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            Modifier.clickable(onClick = onClick).padding(horizontal = Space.l, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            CategoryTile(subscription.category)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(subscription.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (soon) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(price, fontWeight = FontWeight.SemiBold)
        }
    }
}
