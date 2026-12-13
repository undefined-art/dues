package app.dues.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.dues.R
import app.dues.Strings
import app.dues.core.Category

@get:DrawableRes
val Category.icon: Int
    get() = when (this) {
        Category.video -> R.drawable.cat_video
        Category.music -> R.drawable.cat_music
        Category.cloud -> R.drawable.cat_cloud
        Category.game -> R.drawable.cat_game
        Category.fitness -> R.drawable.cat_fitness
        Category.news -> R.drawable.cat_news
        Category.phone -> R.drawable.cat_phone
        Category.home -> R.drawable.cat_home
        Category.tools -> R.drawable.cat_tools
        Category.learn -> R.drawable.cat_learn
        Category.shop -> R.drawable.cat_shop
        Category.other -> R.drawable.cat_other
    }

/** Mirrored in the iOS `Visuals.swift`. */
val Category.color: Color
    get() = Color(
        when (this) {
            Category.video -> 0xFFD1483E
            Category.music -> 0xFFC2417A
            Category.cloud -> 0xFF3377BF
            Category.game -> 0xFF7459C0
            Category.fitness -> 0xFFC75A14
            Category.news -> 0xFF5D6B75
            Category.phone -> 0xFF2E8B57
            Category.home -> 0xFF8F6B36
            Category.tools -> 0xFF46556E
            Category.learn -> 0xFF177F8E
            Category.shop -> 0xFF9E4C9E
            Category.other -> 0xFF1F6F5C
        },
    )

private val symbols = mapOf(
    "EUR" to "€", "USD" to "$", "RUB" to "₽", "PLN" to "zł", "GBP" to "£", "CHF" to "Fr", "UAH" to "₴",
    "BYN" to "Br", "KZT" to "₸", "CZK" to "Kč", "SEK" to "kr", "NOK" to "kr", "DKK" to "kr", "TRY" to "₺",
)

fun currencySymbol(code: String): String = symbols[code] ?: code

/** Short enough for any language: the code and its sign. */
fun currencyLabel(code: String): String = "$code · ${currencySymbol(code)}"

@Composable
fun CategoryTile(category: Category, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).background(category.color, RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(category.icon), contentDescription = null, Modifier.size(size * 0.55f), Color.White)
    }
}

/** The app's mark: one billing cycle and the day it comes due. */
@Composable
fun Mark(size: Dp) {
    Canvas(Modifier.size(size).background(Color(0xFF1F6F5C), RoundedCornerShape(size * 0.28f))) {
        val side = this.size.width
        drawArc(
            Color.White, startAngle = 0f, sweepAngle = 270f, useCenter = false,
            topLeft = Offset(side * 0.25f, side * 0.25f),
            size = androidx.compose.ui.geometry.Size(side * 0.5f, side * 0.5f),
            style = Stroke(side * 0.09f, cap = StrokeCap.Round),
        )
        drawCircle(Color.White, side * 0.075f, Offset(side * 0.677f, side * 0.323f))
    }
}

/** The mark surrounded by the kinds of things people subscribe to. */
@Composable
fun MarkCluster() {
    Box(Modifier.fillMaxWidth().height(148.dp), contentAlignment = Alignment.Center) {
        @Composable
        fun satellite(category: Category, x: Int, y: Int, size: Int, angle: Float) {
            CategoryTile(category, size.dp, Modifier.offset(x.dp, y.dp).rotate(angle))
        }
        Mark(96.dp)
        satellite(Category.video, -112, -38, 50, -10f)
        satellite(Category.music, -74, 44, 42, 8f)
        satellite(Category.cloud, -144, 30, 34, -6f)
        satellite(Category.game, 108, -46, 44, 9f)
        satellite(Category.fitness, 80, 42, 50, -7f)
        satellite(Category.news, 144, 18, 34, 12f)
    }
}

@Composable
fun CategoryGrid(t: Strings, selected: Category, onSelect: (Category) -> Unit) {
    Column(Modifier.width(240.dp).padding(Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        for (row in Category.entries.chunked(4)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (category in row) {
                    Box(
                        Modifier
                            .selectable(category == selected, role = Role.RadioButton) { onSelect(category) }
                            .border(
                                2.dp, if (category == selected) category.color else Color.Transparent,
                                RoundedCornerShape(15.dp),
                            )
                            .padding(3.dp)
                            .semantics { contentDescription = t(category.name) },
                    ) {
                        CategoryTile(category, 40.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun ChoiceTile(
    selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 76.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier.selectable(selected, role = Role.RadioButton, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(
            Modifier.heightIn(min = height).padding(Space.s),
            verticalArrangement = Arrangement.spacedBy(Space.xs, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}
