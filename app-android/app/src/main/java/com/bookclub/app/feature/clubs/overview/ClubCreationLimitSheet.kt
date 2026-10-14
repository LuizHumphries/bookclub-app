package com.bookclub.app.feature.clubs.overview

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.R
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubCreationLimitSheet(
    language: ProductLanguage,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(
                horizontal = BookclubSpace.containerMargin,
                vertical = BookclubSpace.stackMd,
            ),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.5f),
        ) {
            Image(
                painter = painterResource(R.drawable.club_limit_coming_soon),
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxSize()
                    .clearAndSetSemantics { },
            )
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(BookclubSpace.s1),
                color = BookclubThemeValues.colors.primaryFixed,
                shape = RoundedCornerShape(BookclubRadius.pill),
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = BookclubSpace.s1,
                        vertical = BookclubSpace.tightGap,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(BookclubIconSize.extraSmall),
                        tint = BookclubThemeValues.colors.onPrimaryFixedVariant,
                    )
                    Text(
                        copy.text("clubLimitSheetTag", language),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onPrimaryFixedVariant,
                    )
                }
            }
        }
        Text(
            copy.text("clubLimitSheetTitle", language),
            modifier = Modifier.semantics { heading() },
            style = BookclubThemeValues.type.headlineMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            copy.text("clubLimitSheetBody", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Text(
            copy.text("clubLimitSheetTiming", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubButton(
            label = copy.text("clubLimitSheetCTA", language),
            onClick = actions.dismissSheet,
            variant = BookclubButtonVariant.Solid,
            size = BookclubButtonSize.Large,
        )
    }
}
