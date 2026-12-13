package app.dues.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.dues.AppModel
import app.dues.Strings
import app.dues.core.Share
import app.dues.core.payments
import app.dues.core.shares
import app.dues.core.totals
import app.dues.money
import java.text.NumberFormat
import java.util.Locale

/** Monthly spending, where it goes, and what is due within 30 days. */
@Composable
fun SummaryCard(model: AppModel, t: Strings) {
    val locale = model.settings.locale
    val all = remember(model.subscriptions) { totals(model.subscriptions) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.l)) {
            all.firstOrNull()?.let { main ->
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(t("perMonth"), style = MaterialTheme.typography.bodyMedium, color = muted)
                    Text(
                        money(main.monthly, main.currency, locale),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                    Text(
                        t("perYear", "amount" to money(main.yearly, main.currency, locale)),
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
                Split(t, remember(model.subscriptions) { shares(model.subscriptions, main.currency) }, locale)
            }
            for (total in all.drop(1)) {
                Text(
                    "+ ${money(total.monthly, total.currency, locale)} ${t("perMonth")}",
                    style = MaterialTheme.typography.titleSmall,
                )
            }
            HorizontalDivider()
            val sums = remember(model.subscriptions, model.today) {
                payments(model.subscriptions, model.today, 30)
                    .groupingBy { it.subscription.currency }
                    .fold(0L) { sum, payment -> sum + payment.subscription.amount }
            }
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                Text(t("next30"), Modifier.weight(1f), color = muted, style = MaterialTheme.typography.bodyMedium)
                Text(
                    if (sums.isEmpty()) money(0, model.settings.currency, locale)
                    else sums.entries.sortedByDescending { it.value }
                        .joinToString(" + ") { money(it.value, it.key, locale) },
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** A bar split by category, with the largest ones named by their icon. */
@Composable
private fun Split(t: Strings, shares: List<Share>, locale: Locale) {
    val percent = NumberFormat.getPercentInstance(locale)
    Column(verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Row(Modifier.fillMaxWidth().height(10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (share in shares) {
                Box(
                    Modifier.weight(share.fraction.toFloat()).fillMaxHeight()
                        .background(share.category.color, CircleShape),
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.l)) {
            for (share in shares.take(4)) {
                val value = percent.format(share.fraction)
                Row(
                    Modifier.clearAndSetSemantics { contentDescription = "${t(share.category.name)} $value" },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CategoryTile(share.category, 22.dp)
                    Text(value, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
