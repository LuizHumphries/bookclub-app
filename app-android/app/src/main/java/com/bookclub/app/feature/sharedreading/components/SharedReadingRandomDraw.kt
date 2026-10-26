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
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.APIClubBook
import com.bookclub.app.feature.sharedreading.models.SharedReadingDrawPlan
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlinx.coroutines.delay

@Composable
internal fun SharedReadingRandomDraw(books: List<APIClubBook>, copy: BookclubCopy, onChoose: (String) -> Unit) {
    val drawBooks = remember { books }
    var drawAttempt by remember { mutableIntStateOf(0) }
    val plan = remember(drawAttempt) {
        val chosen = drawBooks.randomOrNull()
        chosen?.let { SharedReadingDrawPlan.create(drawBooks.map(APIClubBook::id), it.id) }
    }
    val position = remember { Animatable(0f) }
    var revealed by remember { mutableStateOf(false) }
    val allowsMotion = ValueAnimator.areAnimatorsEnabled()
    val winner = drawBooks.firstOrNull { it.id == plan?.winnerID }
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
        Text(copy.text("sharedReadingDrawTitle"), style = BookclubThemeValues.type.headlineLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        if (plan == null) {
            BookclubNotice(copy.text("sharedReadingNoEligibleBooks"), false)
        } else {
            SharedReadingDrawStage(drawBooks, plan, position.value, revealed, allowsMotion)
            Text(
                copy.text(if (revealed) "sharedReadingDrawWinner" else "sharedReadingDrawing"),
                style = BookclubThemeValues.type.headlineMedium, textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (revealed && winner != null) {
                Text(winner.book.title, style = BookclubThemeValues.type.headlineSmall, color = BookclubThemeValues.colors.primary, textAlign = TextAlign.Center)
                Text(winner.book.authors.joinToString(", "), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant, textAlign = TextAlign.Center)
                BookclubButton(copy.text("sharedReadingUseBook"), onClick = { onChoose(winner.id) })
                BookclubButton(
                    copy.text("sharedReadingReroll"),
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
