package com.bookclub.app.feature.sharedreading.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.feature.sharedreading.models.SharedReadingDrawPlan
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.delay

@Composable
internal fun SharedReadingRandomDraw(books: List<ClubBook>, copy: ProductCopy, language: ProductLanguage, previousWinner: ClubBook? = null, onChoose: (ClubBook) -> Unit) {
    val drawBooks = remember { books }
    var drawAttempt by remember { mutableIntStateOf(0) }
    val plan = remember(drawAttempt) {
        val chosen = previousWinner?.takeIf { drawAttempt == 0 } ?: drawBooks.randomOrNull()
        chosen?.let { SharedReadingDrawPlan.create(drawBooks.map(ClubBook::id), it.id) }
    }
    val position = remember { Animatable(if (previousWinner == null) 0f else plan?.landingIndex?.toFloat() ?: 0f) }
    var revealed by remember { mutableStateOf(previousWinner != null) }
    val allowsMotion = ValueAnimator.areAnimatorsEnabled()
    val winner = drawBooks.firstOrNull { it.id == plan?.winnerId }
    LaunchedEffect(drawAttempt, allowsMotion) {
        if (plan == null || revealed) return@LaunchedEffect
        position.snapTo(0f)
        if (allowsMotion && drawBooks.size > 1) {
            delay(BookclubMotion.drawEntranceMillis.toLong())
            position.animateTo(plan.landingIndex.toFloat(), tween(BookclubMotion.drawMillis, easing = BookclubMotion.drawEasing))
        } else {
            position.snapTo(plan.landingIndex.toFloat())
        }
        revealed = true
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Text(copy.text("sharedReadingDrawTitle", language), style = BookclubThemeValues.type.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        if (plan == null) {
            BookclubNotice(copy.text("sharedReadingNoEligibleBooks", language), false)
        } else {
            SharedReadingDrawStage(drawBooks, plan, { position.value }, revealed, allowsMotion)
            Text(
                copy.text(if (revealed) "sharedReadingDrawWinner" else "sharedReadingDrawing", language),
                style = BookclubThemeValues.type.headlineMedium, textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (revealed && winner != null) {
                Text(winner.book.title, style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.primary, textAlign = TextAlign.Center)
                Text(winner.book.authors.joinToString(", "), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant, textAlign = TextAlign.Center)
                BookclubButton(copy.text("sharedReadingUseBook", language), onClick = { onChoose(winner) })
                BookclubButton(
                    copy.text("sharedReadingReroll", language),
                    variant = BookclubButtonVariant.Text,
                    onClick = {
                        if (revealed) {
                            revealed = false
                            drawAttempt += 1
                        }
                    },
                )
            }
        }
    }
}
