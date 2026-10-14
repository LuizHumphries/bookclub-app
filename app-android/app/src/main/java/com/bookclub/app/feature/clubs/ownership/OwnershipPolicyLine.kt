package com.bookclub.app.feature.clubs.ownership

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.OwnershipTransferPolicy
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun OwnershipPolicyLine(
    policy: com.bookclub.app.core.product.clubs.OwnershipTransferPolicy,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    Text(
        copy.text(
            "clubTransferPolicy",
            language,
            parameters = mapOf(
                "current" to policy.openOwnedClubs.toString(),
                "after" to policy.openOwnedClubsAfterTransfer.toString(),
                "max" to policy.maxOpenOwnedClubs.toString(),
            ),
        ),
        style = BookclubThemeValues.type.bodyMedium,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
}
