package app.dues.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.dues.AppModel
import app.dues.R
import app.dues.Strings
import app.dues.ThemeChoice
import app.dues.core.Category

/** Miniature home screens, one per appearance. */
@Composable
fun ThemeCards(model: AppModel, t: Strings) {
    Row(horizontalArrangement = Arrangement.spacedBy(Space.m)) {
        for (choice in ThemeChoice.entries) {
            val selected = model.settings.theme == choice
            val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Column(
                Modifier.weight(1f)
                    .selectable(selected, role = Role.RadioButton) { model.update(model.settings.copy(theme = choice)) },
                verticalArrangement = Arrangement.spacedBy(Space.m),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val shape = RoundedCornerShape(radius)
                Box(
                    Modifier.clip(shape).border(
                        BorderStroke(if (selected) 3.dp else 1.dp, if (selected) tint else tint.copy(alpha = 0.25f)),
                        shape,
                    ),
                ) {
                    Miniature(dark = choice == ThemeChoice.dark)
                    if (choice == ThemeChoice.system) {
                        Box(Modifier.drawWithContent { clipRect(left = size.width / 2) { this@drawWithContent.drawContent() } }) {
                            Miniature(dark = true)
                        }
                    }
                }
                Icon(
                    painterResource(
                        when (choice) {
                            ThemeChoice.system -> R.drawable.ic_half
                            ThemeChoice.light -> R.drawable.ic_sun
                            ThemeChoice.dark -> R.drawable.ic_moon
                        },
                    ),
                    contentDescription = null,
                    tint = tint,
                )
                Text(
                    t("theme" + choice.name.replaceFirstChar(Char::uppercase)),
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Miniature(dark: Boolean) {
    Column(
        Modifier.fillMaxWidth().height(300.dp).background(if (dark) Color.Black else Color(0xFFF2F2F2)).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val surface = if (dark) Color(0xFF1C1C1E) else Color.White
        Column(
            Modifier.fillMaxWidth().background(surface, RoundedCornerShape(8.dp)).padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(36.dp, 8.dp).background(Color.Gray.copy(alpha = 0.5f), CircleShape))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (category in Category.entries.take(4)) {
                    Box(Modifier.weight(1f).height(5.dp).background(category.color, CircleShape))
                }
            }
        }
        for (category in Category.entries.take(7)) {
            Row(
                Modifier.fillMaxWidth()
                    .background(if (dark) Color(0xFF1C1C1E) else Color.White, RoundedCornerShape(7.dp))
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.size(16.dp).background(category.color, RoundedCornerShape(4.dp)))
                Box(Modifier.weight(1f).height(4.dp).background(Color.Gray.copy(alpha = 0.5f), CircleShape))
            }
        }
    }
}
