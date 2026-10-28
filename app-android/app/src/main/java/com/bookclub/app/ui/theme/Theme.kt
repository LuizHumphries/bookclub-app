package com.bookclub.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookclub.app.R
import com.bookclub.app.feature.streak.models.FlameTier
import kotlin.math.abs
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import java.lang.ref.WeakReference
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
data class BookclubPalette(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val primaryFixed: Color,
    val onPrimaryFixedVariant: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val error: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val surface: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val outlineVariant: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    val onGradient: Color,
) {
    /** A restrained primary wash for emphasized settings rows. */
    val primaryTint08: Color get() = primary.copy(alpha = 0.08f)

    /** A low-opacity primary wash for semantic surfaces and press states. */
    val primaryTint10: Color get() = primary.copy(alpha = 0.10f)

    /** Opacity from the shared primaryTint16 token, reused for accent chip fills. */
    val primaryTint16Opacity: Float get() = 0.16f
    val primaryTint16: Color get() = primary.copy(alpha = primaryTint16Opacity)

    /** The subtle neutral edge used to keep book covers legible on matching surfaces. */
    val onSurfaceTint10: Color get() = onSurface.copy(alpha = 0.10f)

    /** A low-opacity progress wash for semantic surfaces. */
    val tertiaryTint10: Color get() = tertiary.copy(alpha = 0.10f)

    /** The low-opacity progress track tint shared by reading surfaces. */
    val tertiaryTint16: Color get() = tertiary.copy(alpha = 0.16f)

    /** Personal-note borders and icon-action washes stay tied to the accent ink. */
    val noteSurfaceBorderOpacity: Float get() = 0.28f
    val noteActionTintOpacity: Float get() = 0.12f
}

object BookclubEmphasis {
    /** Subordinate section-header counts use the shared sectionHeaderCount opacity. */
    const val sectionHeaderCountOpacity = 0.60f
    /** Inactive Home carousel dots keep the muted label color at 90% opacity. */
    const val homeCarouselInactiveDotOpacity = 0.90f
    /** Empty-state illustration backdrop opacity (design-tokens `primitives.opacity.emptyIllustration`). */
    const val emptyIllustrationOpacity = 0.60f

    /** Empty-state side-art opacity (design-tokens `primitives.opacity.emptySideArt` / `emptySideArtDark`). */
    const val emptySideArtOpacity = 0.55f
    const val emptySideArtOpacityDark = 0.55f
}

/** Flame-tier calendar border from `components.streakCalendar.tier`; mirrors BookclubFlameTierStyle. */
object BookclubFlameTierColor {
    val emberLight = Color(0xFF8F5B3F)
    val emberDark = Color(0xFFD9A98A)
    val flameLight = Color(0xFFB8501A)
    val flameDark = Color(0xFFFFA566)
    val blazeLight = Color(0xFFCC4A0C)
    val blazeDark = Color(0xFFFF8040)
    val infernoLight = Color(0xFFBA2410)
    val infernoDark = Color(0xFFFF6347)
    val legendLight = Color(0xFF8F6500)
    val legendDark = Color(0xFFFFD24D)
    const val noneWidthDp = 1f
    const val emberWidthDp = 1.5f
    const val emberGlowOpacity = 0f
    const val flameWidthDp = 2f
    const val flameGlowOpacity = 0f
    const val blazeWidthDp = 2.5f
    const val blazeGlowOpacity = 0.18f
    const val infernoWidthDp = 3f
    const val infernoGlowOpacity = 0.28f
    const val legendWidthDp = 3f
    const val legendGlowOpacity = 0.32f
    const val dashedPatternOnDp = 3f
    const val dashedPatternOffDp = 3f
    const val glowRadiusDp = 10f
    const val innerRingInsetDp = 4f
    const val innerRingWidthDp = 1f
    const val innerRingOpacity = 0.55f
    const val calendarLabelMinScale = 0.6f
    const val stackedCoverOpacity = 0.7f
    const val medallionBorderWidthRatio = 0.04f
    const val medallionMinBorderWidthDp = 2f
    const val medallionSpacingRatio = 0.02f
    const val medallionFlameSizeRatio = 0.42f
    const val medallionNumberSizeRatio = 0.2f
    const val medallionNumberMinScale = 0.5f
}

/** Reading-volume day marker (`components.streakCalendar.readingVolumeMarker`); mirrors BookclubReadingVolumeMarker. */
enum class BookclubReadingVolumeMarker(val lightAssetName: String, val darkAssetName: String) {
    Some("book-some", "book-some-dark"),
    Few("book-few", "book-few-dark"),
    Lots("book-lots", "book-lots-dark");

    /** Inclusive page range this marker stands for, derived from the thresholds below. */
    val minPages: Int
        get() = when (this) { Some -> SOME_MIN_PAGES; Few -> FEW_MIN_PAGES; Lots -> LOTS_MIN_PAGES }
    val maxPages: Int?
        get() = when (this) { Some -> FEW_MIN_PAGES - 1; Few -> LOTS_MIN_PAGES - 1; Lots -> null }

    companion object {
        const val SIZE_DP = 30f
        const val SOME_MIN_PAGES = 1
        const val FEW_MIN_PAGES = 21
        const val LOTS_MIN_PAGES = 51

        /** Null for zero (or fewer) pages: no marker. */
        fun forPages(pagesAdvanced: Long): BookclubReadingVolumeMarker? = when {
            pagesAdvanced < SOME_MIN_PAGES -> null
            pagesAdvanced < FEW_MIN_PAGES -> Some
            pagesAdvanced < LOTS_MIN_PAGES -> Few
            else -> Lots
        }
    }
}

/** Resolved calendar border for a flame tier (tokens: `components.streakCalendar.tier`). */
data class BookclubFlameTierStyle(
    /** Null for the `none` tier, which uses the semantic outlineVariant colour. */
    val color: Color?,
    val borderWidth: Dp,
    val dashed: Boolean,
    val glowOpacity: Float,
    val innerRing: Boolean,
)

object BookclubFlameTiers {
    fun style(tier: FlameTier, darkTheme: Boolean): BookclubFlameTierStyle {
        fun pick(light: Color, dark: Color) = if (darkTheme) dark else light
        val c = BookclubFlameTierColor
        return when (tier) {
            FlameTier.None -> BookclubFlameTierStyle(null, c.noneWidthDp.dp, false, 0f, false)
            FlameTier.Ember -> BookclubFlameTierStyle(pick(c.emberLight, c.emberDark), c.emberWidthDp.dp, true, c.emberGlowOpacity, false)
            FlameTier.Flame -> BookclubFlameTierStyle(pick(c.flameLight, c.flameDark), c.flameWidthDp.dp, false, c.flameGlowOpacity, false)
            FlameTier.Blaze -> BookclubFlameTierStyle(pick(c.blazeLight, c.blazeDark), c.blazeWidthDp.dp, false, c.blazeGlowOpacity, false)
            FlameTier.Inferno -> BookclubFlameTierStyle(pick(c.infernoLight, c.infernoDark), c.infernoWidthDp.dp, false, c.infernoGlowOpacity, true)
            FlameTier.Legend -> BookclubFlameTierStyle(pick(c.legendLight, c.legendDark), c.legendWidthDp.dp, false, c.legendGlowOpacity, true)
        }
    }

    /** The tier a streak-badge milestone belongs to, matching the iOS StreakBadgeArt thresholds. */
    fun tierForMilestone(days: Int): FlameTier = when {
        days < 3 -> FlameTier.Ember
        days < 7 -> FlameTier.Flame
        days < 30 -> FlameTier.Blaze
        days < 100 -> FlameTier.Inferno
        else -> FlameTier.Legend
    }
}

/**
 * Decorative accent artwork under `assets/illustration/streak-frame`
 * (`components.streakCalendar.frame.accentSizes`); drawables are `streak_frame_<name>`.
 */
enum class BookclubStreakAccent(val assetName: String, val size: Dp) {
    Drop("drop", 20.dp),
    Flame("flame", 26.dp),
    FlameLarge("flame-large", 32.dp),
    Curl("curl", 24.dp),
    Cluster("cluster", 32.dp),
    LaurelFlame("laurel-flame", 40.dp),
    CornerBracket("corner-bracket", 28.dp),
}

/**
 * Resolved calendar frame for a flame tier (`components.streakCalendar.tier.{tier}`). Every tier
 * shares `borderWidth`, so the frame never changes the layout of its content. `none` uses the
 * outlineVariant colour (null gradient).
 */
data class BookclubStreakFrameStyle(
    val gradientStart: Color?,
    val gradientEnd: Color?,
    val topTrailing: BookclubStreakAccent? = null,
    val bottomLeading: BookclubStreakAccent? = null,
    /** Legend only: gold brackets at the top-leading and bottom-trailing corners. */
    val hasCornerBrackets: Boolean = false,
)

object BookclubStreakFrame {
    val borderWidth = 2.dp
    val accentOffset = (-6).dp

    fun style(tier: FlameTier, darkTheme: Boolean): BookclubStreakFrameStyle {
        fun c(light: Long, dark: Long) = Color(if (darkTheme) dark else light)
        return when (tier) {
            FlameTier.None -> BookclubStreakFrameStyle(null, null)
            FlameTier.Ember -> BookclubStreakFrameStyle(
                c(0xFFF2A58A, 0xFFF0B29B), c(0xFFE8806A, 0xFFE39280),
                topTrailing = BookclubStreakAccent.Drop,
            )
            FlameTier.Flame -> BookclubStreakFrameStyle(
                c(0xFFF08A1C, 0xFFFFA040), c(0xFFE24B3A, 0xFFFF6B57),
                topTrailing = BookclubStreakAccent.Flame,
            )
            FlameTier.Blaze -> BookclubStreakFrameStyle(
                c(0xFFF5A00A, 0xFFFFB02E), c(0xFFE5372A, 0xFFFF5240),
                topTrailing = BookclubStreakAccent.Flame, bottomLeading = BookclubStreakAccent.Curl,
            )
            FlameTier.Inferno -> BookclubStreakFrameStyle(
                c(0xFFE8541A, 0xFFFF7A3D), c(0xFFC4161C, 0xFFFF4A3A),
                topTrailing = BookclubStreakAccent.FlameLarge, bottomLeading = BookclubStreakAccent.Cluster,
            )
            FlameTier.Legend -> BookclubStreakFrameStyle(
                c(0xFFE0A526, 0xFFFFD24D), c(0xFFB8801A, 0xFFE8A930),
                topTrailing = BookclubStreakAccent.LaurelFlame, hasCornerBrackets = true,
            )
        }
    }
}

/** Neutral art and capsule colors from `components.clubReactionCard`. */
object BookclubClubReactionCardColor {
    val fallback = Color(0xFFF8F9FA)
    val overlay = Color(0xFF181614)
    const val veilOpacity = 0f
    const val fadeStartOpacity = 0f
    const val fadeEndOpacity = 0f
    val labelFill = Color(0xFFF8F9FA)
    val labelInk = Color(0xFF242321)
    const val labelOpacity = 0.96f
    const val opaqueLabelOpacity = 1f
    const val cardShadowOpacity = 0.12f
    const val labelShadowOpacity = 0.22f
}

private val LightPalette = BookclubPalette(
    primary = Color(0xFF2447E0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3F63FF),
    primaryFixed = Color(0xFFDDE1FF),
    onPrimaryFixedVariant = Color(0xFF0A2BB3),
    secondary = Color(0xFFA53B22),
    secondaryContainer = Color(0xFFFE7D5E),
    tertiary = Color(0xFF00685C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF008375),
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    surface = Color(0xFFF8F9FA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F4F5),
    surfaceContainer = Color(0xFFEDEEEF),
    surfaceContainerHigh = Color(0xFFE1E3E4),
    onSurface = Color(0xFF191C1D),
    onSurfaceVariant = Color(0xFF414755),
    outline = Color(0xFF757A8A),
    outlineVariant = Color(0xFFC6CAD8),
    gradientStart = Color(0xFF2447E0),
    gradientEnd = Color(0xFFFE7D5E),
    onGradient = Color(0xFFFFFFFF),
)

private val DarkPalette = BookclubPalette(
    primary = Color(0xFFB3C5FF),
    onPrimary = Color(0xFF00256E),
    primaryContainer = Color(0xFF0D3392),
    primaryFixed = Color(0xFF0D3392),
    onPrimaryFixedVariant = Color(0xFFC8D3FF),
    secondary = Color(0xFFFFB59F),
    secondaryContainer = Color(0xFF7A2C14),
    tertiary = Color(0xFF62FAE3),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF008375),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF5C0F0C),
    onErrorContainer = Color(0xFFFFDAD6),
    surface = Color(0xFF121416),
    surfaceContainerLowest = Color(0xFF1C1F21),
    surfaceContainerLow = Color(0xFF17191B),
    surfaceContainer = Color(0xFF212426),
    surfaceContainerHigh = Color(0xFF2B2F31),
    onSurface = Color(0xFFE3E2E6),
    onSurfaceVariant = Color(0xFFC3C7CF),
    outline = Color(0xFF8D91A0),
    outlineVariant = Color(0xFF43474E),
    gradientStart = Color(0xFF2447E0),
    gradientEnd = Color(0xFFFE7D5E),
    onGradient = Color(0xFFFFFFFF),
)

private val LightScheme = lightColorScheme(
    primary = LightPalette.primary,
    onPrimary = LightPalette.onPrimary,
    primaryContainer = LightPalette.primaryContainer,
    secondary = LightPalette.secondary,
    secondaryContainer = LightPalette.secondaryContainer,
    tertiary = LightPalette.tertiary,
    onTertiary = LightPalette.onTertiary,
    tertiaryContainer = LightPalette.tertiaryContainer,
    error = LightPalette.error,
    errorContainer = LightPalette.errorContainer,
    onErrorContainer = LightPalette.onErrorContainer,
    surface = LightPalette.surface,
    onSurface = LightPalette.onSurface,
    surfaceVariant = LightPalette.surfaceContainerLow,
    onSurfaceVariant = LightPalette.onSurfaceVariant,
    outline = LightPalette.outline,
    outlineVariant = LightPalette.outlineVariant,
)

private val DarkScheme = darkColorScheme(
    primary = DarkPalette.primary,
    onPrimary = DarkPalette.onPrimary,
    primaryContainer = DarkPalette.primaryContainer,
    secondary = DarkPalette.secondary,
    secondaryContainer = DarkPalette.secondaryContainer,
    tertiary = DarkPalette.tertiary,
    onTertiary = DarkPalette.onTertiary,
    tertiaryContainer = DarkPalette.tertiaryContainer,
    error = DarkPalette.error,
    errorContainer = DarkPalette.errorContainer,
    onErrorContainer = DarkPalette.onErrorContainer,
    surface = DarkPalette.surface,
    onSurface = DarkPalette.onSurface,
    surfaceVariant = DarkPalette.surfaceContainerLow,
    onSurfaceVariant = DarkPalette.onSurfaceVariant,
    outline = DarkPalette.outline,
    outlineVariant = DarkPalette.outlineVariant,
)

@Immutable
data class BookclubAccent(val fill: Color, val ink: Color, val messageFill: Color = fill)

@Immutable
data class BookclubAccents(
    val cobalt: BookclubAccent,
    val sunset: BookclubAccent,
    val amber: BookclubAccent,
    val clay: BookclubAccent,
    val lagoon: BookclubAccent,
    val moss: BookclubAccent,
) {
    val all: List<BookclubAccent> get() = listOf(cobalt, sunset, amber, clay, lagoon, moss)

    fun forKey(key: String): BookclubAccent {
        var hash = 5381UL
        key.lowercase().forEach { character -> hash = hash * 33UL + character.code.toULong() }
        return all[(hash % all.size.toULong()).toInt()]
    }
}

private val LightAccents = BookclubAccents(
    cobalt = BookclubAccent(Color(0xFFDDE3FF), Color(0xFF1636B8), Color(0xFFEEF1FF)),
    sunset = BookclubAccent(Color(0xFFFFDCD0), Color(0xFF9C3418), Color(0xFFFFEEE8)),
    amber = BookclubAccent(Color(0xFFFFE5B3), Color(0xFF744C00), Color(0xFFFFF2D9)),
    clay = BookclubAccent(Color(0xFFFFD9DE), Color(0xFF9D2F48), Color(0xFFFFEDEF)),
    lagoon = BookclubAccent(Color(0xFFC9E7F5), Color(0xFF0D4F6C), Color(0xFFE4F3FA)),
    moss = BookclubAccent(Color(0xFFDCECC4), Color(0xFF3E5A1E), Color(0xFFEDF6E2)),
)

private val DarkAccents = BookclubAccents(
    cobalt = BookclubAccent(Color(0xFF1D2C62), Color(0xFFC7D3FF)),
    sunset = BookclubAccent(Color(0xFF5B2416), Color(0xFFFFCBB8)),
    amber = BookclubAccent(Color(0xFF4D3200), Color(0xFFFFD591)),
    clay = BookclubAccent(Color(0xFF5C1F2C), Color(0xFFFFC9D1)),
    lagoon = BookclubAccent(Color(0xFF0D3C51), Color(0xFFB6DFF2)),
    moss = BookclubAccent(Color(0xFF2C3D16), Color(0xFFCFE3B3)),
)

@Immutable
data class BookclubGradePalette(
    val one: Color,
    val two: Color,
    val three: Color,
    val four: Color,
    val goldDeep: Color,
    val goldLight: Color,
)

private val LightGrades = BookclubGradePalette(
    one = Color(0xFF8F6B52),
    two = Color(0xFFA87A2C),
    three = Color(0xFFBB8A12),
    four = Color(0xFFC99404),
    goldDeep = Color(0xFFC98F00),
    goldLight = Color(0xFFF3C53F),
)

private val DarkGrades = BookclubGradePalette(
    one = Color(0xFFD2AB8D),
    two = Color(0xFFE2B76A),
    three = Color(0xFFF0C64A),
    four = Color(0xFFF8D045),
    goldDeep = Color(0xFFF5C020),
    goldLight = Color(0xFFFFE392),
)

object BookclubSpace {
    /** Primitive values are kept in one place; semantic aliases describe their relationship. */
    object Primitive {
        val zero = 0.dp
        val tightGap = 2.dp
        val micro = 4.dp
        val s1 = 8.dp
        /** Compact separation between bounded page adjustment controls. */
        val pageJumpGap = 7.dp
        val stackXs = 10.dp
        val stackSm = 12.dp
        val s2 = 16.dp
        val containerMargin = 20.dp
        val s3 = 24.dp
        val s4 = 32.dp
        val s5 = 40.dp
        val s6 = 48.dp
    }

    /** Semantic spacing vocabulary shared by every feature surface. */
    object Semantic {
        val metadataOptical = Primitive.tightGap
        val inlineIconLabel = Primitive.micro
        val pageJumpGap = Primitive.pageJumpGap
        val labelControl = Primitive.s1
        val sectionContent = Primitive.stackSm
        val relatedSiblings = Primitive.s2
        val pageHorizontalInset = Primitive.containerMargin
        val cardInset = Primitive.s3
        val fieldGroup = Primitive.s3
        val pageSection = Primitive.s5
        val pageEnd = Primitive.s6
    }

    // Flat names are the current Android component vocabulary and resolve through the
    // primitive/semantic layers above.
    val zero = Primitive.zero
    val tightGap = Primitive.tightGap
    val micro = Primitive.micro
    val s1 = Primitive.s1
    val pageJumpGap = Semantic.pageJumpGap
    val stackXs = Primitive.stackXs
    val stackSm = Primitive.stackSm
    val s2 = Primitive.s2
    val containerMargin = Primitive.containerMargin
    val s3 = Primitive.s3
    val s4 = Primitive.s4
    val s5 = Primitive.s5
    val s6 = Primitive.s6
    val metadataOptical = Semantic.metadataOptical
    val inlineIconLabel = Semantic.inlineIconLabel
    val labelControl = Semantic.labelControl
    val sectionContent = Semantic.sectionContent
    val relatedSiblings = Semantic.relatedSiblings
    val pageHorizontalInset = Semantic.pageHorizontalInset
    val cardInset = Semantic.cardInset
    val fieldGroup = Semantic.fieldGroup
    val pageSection = Semantic.pageSection
    val pageEnd = Semantic.pageEnd
    val gutter = Semantic.relatedSiblings
    val stackMd = Semantic.fieldGroup
    val stackLg = Semantic.pageSection
    val cardPadding = Semantic.relatedSiblings
    val cardPaddingLg = Semantic.cardInset
    val bottomContentInset = 112.dp
    val avatarProfile = 84.dp
    val avatarDefault = 44.dp
    val readingDial = 56.dp
    val readingDialLarge = 76.dp
    val dividerHeight = 1.dp
    val homeClubMinHeight = 126.dp
    val detailMetadataGap = 6.dp
    val clubArtworkWidth = 180.dp
    val floatingActionCompact = 50.dp
    val floatingAction = 56.dp
    val floatingActionProminent = 64.dp
    val controlHeight = 56.dp
    val selectFieldBorderWidth = 1.dp
    val controlHeightMd = 48.dp
    val controlHeightSm = 40.dp
    val clubMarkLarge = 72.dp
    val chipHeight = 36.dp
    val badgeHeight = 28.dp
    val tapTarget = 44.dp
    val minimumTouchTarget = 48.dp
    val actionMenuWidth = 208.dp
    val tabBarHeight = 76.dp
    val tabIndicatorWidth = 56.dp
    val tabIndicatorHeight = 36.dp
    val heroMinimumHeight = 340.dp
    val heroMaximumHeight = 520.dp
    val emptyArtwork = 48.dp
    val emptyIcon = 22.dp
}

/** Primitive component sizes that are not part of the spacing rhythm. */
object BookclubSize {
    /** Compact Library list progress width; wider than the base spacing scale for readable progress. */
    val libraryCompactProgressWidth = 56.dp
    /** Height of the optional empty-state illustration band at the top of the card. */
    val emptyIllustration = 160.dp
}

/** Geometry tokens for `components.emptyState.sideArt`; mirrors BookclubSideArt. */
object BookclubSideArt {
    const val aspectRatio = 1.5f
    const val fadeStart = 0.50f
    const val fadeEnd = 0.88f
    const val clubHeightScale = 1.18f
    const val clubVerticalAnchor = 0.30f
    const val readingHeightScale = 1.35f
    val readingLeadingOffset = 60.dp
    const val readingVerticalAnchor = 0.80f
}

/** `components.nookArt`: the blurred writing-nook art behind the composer and "view more" sheets. */
object BookclubNookArtMetric {
    val height = 240.dp
    val blurRadius = 10.dp
    const val opacity = 0.3f

    /** Android draws its own sheet handle over the art; iOS uses the system one. */
    val handleWidth = 32.dp
    val handleHeight = 4.dp
    val handleTop = 12.dp
    val contentTopInset = 40.dp
}

/** `components.reviewPreview`: the clamped review card on the book page. */
object BookclubReviewMetric {
    val previewMaxHeight = 132.dp
    val previewFadeHeight = 48.dp
    const val clubClampLines = 6
    const val clubClampCharacters = 320
    const val clubPreviewLines = 9
    const val clubPreviewCharacters = 325
}

/** `components.clubReactionCard`: crop, geometry, capsule, and shadow measurements. */
object BookclubClubReactionCardMetric {
    val minimumHeight = 120.dp
    const val artworkWidthToHeight = 2f
    const val artworkFocalX = 0.5f
    const val artworkFocalY = 0.5f
    const val artworkAlignmentX = artworkFocalX * 2f - 1f
    const val artworkAlignmentY = (artworkFocalY - 0.5f) * 2f
    const val fadeStartLocation = 0.2f
    const val fadeEndLocation = 1f
    val labelHorizontalPadding = 21.dp
    val labelMinimumHeight = 48.dp
    val labelInset = 14.dp
    val cardShadowBlur = 16.dp
    val labelShadowBlur = 12.dp
}

/** `components.reactionsPage`: the shared geometry for the grouped reactions destination. */
object BookclubReactionsPageMetric {
    val groupHeaderMinHeight = 84.dp
    val reactionGlyphBox = 56.dp
    val reactionGlyphMark = 32.dp
    val yoursRowMinHeight = 96.dp
    val clubRowMinHeight = 140.dp
    val rowActionBox = 48.dp
    val rowActionPaint = 44.dp
    val minimumTextColumn = 120.dp
    /** The message card uses the existing 8dp compact component inset. */
    val messageCardInset = BookclubSpace.s1
}

/** `components.bookCover`: bitmap dimensions never participate in slot measurement. */
object BookclubCoverMetric {
    const val heightToWidthRatio = 1.5f
    const val widthToHeightRatio = 1f / heightToWidthRatio
    val largeWidth = 136.dp
    val heroWidth = 116.dp
    val mediumWidth = 84.dp
    val smallWidth = 56.dp
    val titleInset = 10.dp
    val compactTitleInset = 6.dp
}

/** `components.readingGoalSelection` — a chosen book and its bookmark. */
object BookclubReadingGoalSelectionMetric {
    const val coverTiltDegrees = -3f
    const val bookmarkNotchFraction = 0.25f
    val bookmarkWidth = BookclubSpace.s4
    val bookmarkHeight = BookclubSpace.s5
}

/** `components.progressBar`: every reading track has one measurable thickness. */
object BookclubProgressBarMetric {
    val trackHeight = 8.dp
}

/** `components.partialDatePicker`: one geometry for every day, month or year a reader may know roughly. */
object BookclubPartialDatePickerMetric {
    val gap = BookclubSpace.stackSm
    val labelControlGap = BookclubSpace.labelControl
    val minimumTarget = BookclubSpace.minimumTouchTarget
    const val earliestYear = 1900
}

/** `components.statCard`: one number over its label, in a strip or a two-column reflow. */
object BookclubStatCardMetric {
    val valueLabelGap = BookclubSpace.s1
    val stripGap = BookclubSpace.stackSm
    val reflowGap = BookclubSpace.relatedSiblings
    val minimumTarget = BookclubSpace.minimumTouchTarget
    const val pressScale = BookclubMotion.pressScale
}

/** `components.libraryBookCard`: one anatomy for loaded, fallback, and loading cards. */
object BookclubLibraryCardMetric {
    const val gridColumnCount = 2
    val gridGap = BookclubSpace.stackSm
    val cardInset = BookclubSpace.stackSm
    val contentGap = BookclubSpace.stackSm
    val coverInlineInset = BookclubSpace.stackSm
    val metadataGap = BookclubSpace.micro
    const val titleLineCount = 2
    const val authorLineCount = 1
    val footerBaseHeight = 18.dp
    val compactStatusMaxWidth = BookclubSize.libraryCompactProgressWidth
}

/** `components.appIconPicker`: shared Account icon-choice geometry. */
object BookclubAppIconPickerMetric {
    const val standardColumnCount = 3
    const val accessibilityColumnCount = 2
    val gridGap = BookclubSpace.stackSm
    val itemGap = BookclubSpace.labelControl
    val selectionInset = BookclubSpace.micro
    val previewRadius = BookclubRadius.small
}

/** Semantic page rhythm: independent sections breathe more than form fields. */
enum class BookclubPageFlow(val sectionSpacing: Dp) {
    Page(BookclubSpace.pageSection),
    Form(BookclubSpace.fieldGroup),
}

/** Optional, named page artwork modes. */
enum class PageBackdrop {
    None,
    Home,
    ClubDetail,
    Literary,
    Achievements,
    Reactions,
}

/** Controls whether page artwork belongs to the viewport or the scrolling content. */
enum class BookclubPageBackdropExtent {
    Viewport,
    Content,
}

/** Auth texture is page decoration, not a compatibility switch for page backdrops. */
enum class BookclubPageDecoration {
    None,
    AuthPattern,
}

object BookclubRadius {
    val small = 8.dp
    /** Reactions message cards keep the compact 12dp member-card radius. */
    val reactionMessage = 12.dp
    val card = 24.dp
    val input = 32.dp
    val floatingAction = 20.dp
    val cover = 4.dp
    val pill = 999.dp
    val ghostBorder = 2.dp
    /** The oversized corner that makes the release-note card read as a squircle, not a box. */
    val squircle = 36.dp
    val hairline = 1.dp
    val avatarRing = 2.dp
}

/** `components.changelogModal` — geometry for the raised, in-shell release-note card. */
object BookclubChangelogMetric {
    const val modalWidthFraction = 0.92f
    const val modalHeightFraction = 0.62f
    val modalRadius = BookclubRadius.squircle
    val modalElevation = 24.dp
    val underEdgeStroke = BookclubRadius.hairline
    val underEdgeOffset = 3.dp
    const val underEdgeOpacity = 0.20f
    const val topHighlightOpacity = 0.50f

    /**
     * The v2 page art is authored text-free at 2048x1024 (2:1) and bleeds off the card's top
     * corners. The wider aspect keeps the art a quiet band so the modal stays compact.
     */
    const val artworkAspect = 2048f / 1024f

    val progressHeight = 4.dp
    val progressGap = BookclubSpace.micro

    val footerGap = BookclubSpace.s2
    const val secondaryWeight = 1f
    const val primaryWeight = 1.35f
    val trailingIconWell = 32.dp
    val trailingIconInset = BookclubSpace.micro
    const val trailingIconWellOpacity = 0.18f

    /**
     * The staged arrival. foundations.md grants this surface one entrance because a reader meets
     * it once per release: the card rises under a fading scrim, the art drifts into focus a beat
     * later, and the copy and footer follow in even steps.
     */
    const val entranceCardScale = 0.94f
    val entranceCardRise = 32.dp
    const val entranceArtScale = 1.07f
    val entranceArtRise = 18.dp
    val entranceCopyRise = 16.dp
    val entranceFooterRise = 12.dp
    const val entranceArtStep = 2
    const val entranceCopyStep = 3
    const val entranceFooterStep = 6

    val swipeThreshold = BookclubSpace.s6
}


object BookclubIconSize {
    val extraSmall = 12.dp
    val small = 14.dp
    val medium = 18.dp
    val large = 20.dp
    val extraLarge = 24.dp
    val floatingAction = 30.dp
    // Material glyphs sit in a padded 24dp box; 26dp matches the visual mass of a 20pt SF Symbol.
    val tab = 26.dp
    val search = 17.dp
    val celebration = 42.dp
    // Material stars have less optical mass than 30pt SF Symbols; 40dp keeps
    // the visible star size in parity while the 48dp touch target stays fixed.
    val rating = 40.dp
    val coverPlaceholderSmall = 15.dp
}

object BookclubReadingProgress {
    @Composable
    fun color(fraction: Float): Color = when {
        fraction < 0.25f -> BookclubThemeValues.colors.secondary
        fraction < 0.50f -> BookclubThemeValues.accents.amber.ink
        fraction < 0.75f -> BookclubThemeValues.colors.primary
        else -> BookclubThemeValues.colors.tertiary
    }
}

object BookclubCompletion {
    val cardWidth = 320.dp
    const val particleCount = 12

    fun offset(index: Int, progress: Float): DpOffset {
        val travel = progress.coerceIn(0f, 1f)
        val spread = (index.toFloat() / (particleCount - 1) - 0.5f) * 2f
        val rise = BookclubSpace.s6 * (1.5f + ((index * 7) % 11) / 10f)
        return DpOffset(
            x = BookclubSpace.s6 * 2.5f * spread * travel,
            y = rise * -sin(PI * travel).toFloat() + BookclubSpace.s6 * 2f * travel * travel,
        )
    }

    fun rotation(index: Int, progress: Float): Float =
        (index.toFloat() / (particleCount - 1) - 0.5f) * 2f * 180f * progress

    fun opacity(progress: Float): Float {
        val travel = progress.coerceIn(0f, 1f)
        return (travel * 10f).coerceAtMost(1f) * (1f - travel).pow(0.65f)
    }
}

object BookclubMotion {
    const val fastMillis = 120
    const val baseMillis = 200
    const val slowMillis = 360
    const val burstMillis = 600
    const val clubJoinInitialScale = 0.96f
    const val waitingMillis = 2_400
    const val drawMillis = 4_800
    const val drawEntranceMillis = 420
    // The What's new modal's one staged arrival, granted by foundations.md as a bounded
    // exception to "no entrance animation": the surface appears once per release, not daily.
    const val changelogEntranceMillis = 900
    const val changelogArtSettleMillis = 620
    const val changelogStaggerMillis = 80
    const val tapeMillis = 18_000
    const val authBackdropMillis = 48_000
    const val pressScale = 0.98f
    const val waitingHalfTurn = 180f
    const val clubTapeInactiveSaturation = 0.45f
    const val badgeTurnMillis = 600
    const val badgeContinuousTurnMillis = 16_000
    const val badgePreviewPauseMillis = 3_200
    const val badgeDragSensitivity = 2f
    const val badgeHapticThreshold = 24f
    const val badgeLightOpacity = 0.16f
    const val badgeSecondaryLightOpacity = 0.088f
    const val badgeInProgressSaturation = 0.30f
    const val badgeInProgressOpacity = 0.80f
    const val badgeLockedOpacity = 0.64f
    val badgeArt = 72.dp
    val homeBadgeArt = 96.dp
    val badgeExpandedArt = 200.dp
    const val badgeAwardInitialScale = 0.64f
    const val badgeAwardZoomOvershoot = 0.08f
    val badgeAwardRiseDistance = 144.dp
    const val badgeAwardSparklesDelayMillis = 120
    const val badgePerspective = 0.24f
    // Compose expresses this native camera setting in pixels; keep its optical
    // compensation in the theme alongside the shared perspective token.
    const val badgeCameraDistance = 14f
    val badgeTurnEasing = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    val pressEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val drawEasing = CubicBezierEasing(0.76f, 0f, 0.18f, 1f)
    val burstEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val changelogEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
}

/** Compact Badges geometry; artwork and hit targets are intentionally independent. */
object BookclubBadgeMetric {
    const val standardColumnCount = 4
    const val narrowColumnCount = 3
    const val accessibilityColumnCount = 3
    val gridGap = BookclubSpace.s1
    val art = BookclubMotion.badgeArt
    val expandedArt = BookclubMotion.badgeExpandedArt
    val awardMaxWidth = 420.dp
    val progressStroke = 2.dp
    val narrowWidthThreshold = 360.dp
}

object BookclubSelection {
    val shellInset = 4.dp
    val innerRadius = 28.dp
    val rowHeight = 88.dp
    val carouselHeight = 272.dp
    val carouselSpacing = 24.dp
    const val carouselScale = 0.92f
    val calendarHeight = 32.dp
    const val calendarColumns = 7
    const val calendarRows = 4
    val calendarGap = 3.dp
    val calendarDotRadius = 1.5.dp
    const val sparkInitialScale = 0.2f
    const val sparkCount = 12
    val sparkRadius = 112.dp
    val sparkSize = 8.dp
    const val sparkRotation = 120f
    const val quietOpacity = 0.18f
    val glyphStroke = 1.25.dp
    const val glyphGrid = 24f
    const val sheetHeightFraction = 0.94f
    const val largeTextScale = 1.5f
}

object BookclubSelectedBook {
    val textTrailingInset = 124.dp
    const val coverWidthFraction = 0.60f
    val accessibleCoverHeight = 180.dp
    const val leadingFadeSoftFraction = 0.25f
    const val leadingFadeSoftAlpha = 0.88f
    const val leadingFadeClearFraction = 0.78f
    const val bottomFadeStartFraction = 0.72f
}

object BookclubBookDeck {
    val cardHeight = 214.dp
    val blendHeight = 132.dp
    val blendBlurRadius = 12.dp
    // Where the drawer's covers dissolve into the card. The mask ramp fades the
    // scrim (DstIn alpha); the surface ramp lands the labels on an opaque base.
    const val blendMaskMidStop = 0.52f
    const val blendMaskMidAlpha = 0.72f
    const val blendSurfaceSoftStop = 0.55f
    const val blendSurfaceSoftAlpha = 0.9f
    const val blendSurfaceSolidStop = 0.8f
    val collectionSpread = 108.dp
    val threeCoverSpread = 88.dp
    val twoCoverSpread = 64.dp
    const val baseScale = 0.9f
    const val sideRotation = 6f

    fun horizontalOffset(index: Int, count: Int): Dp {
        if (count <= 1) return 0.dp

        val spread = spread(count)
        val step = spread * (2f / (count - 1).toFloat())
        return -spread + (step * index.toFloat())
    }

    fun scale(index: Int, count: Int): Float {
        if (count == 4) return if (index == 1 || index == 2) 0.95f else baseScale
        if (count < 3 || count % 2 == 0) return baseScale
        val center = count / 2
        val emphasis = (center - abs(index - center)).toFloat() / center.toFloat()
        return baseScale + ((1f - baseScale) * emphasis)
    }

    fun rotation(index: Int, count: Int): Float {
        if (count <= 1) return 0f
        if (count == 2) return if (index == 0) -sideRotation else sideRotation
        if (count == 4) {
            return when (index) {
                0 -> -8f
                1 -> -4f
                2 -> 4f
                else -> 8f
            }
        }

        if (count % 2 == 0) {
            val half = count / 2
            if (index == half - 1 || index == half) return 0f
            return if (index < half) {
                val distance = (half - 1 - index).toFloat() / (half - 1).toFloat()
                -sideRotation * distance
            } else {
                val distance = (index - half).toFloat() / (half - 1).toFloat()
                sideRotation * distance
            }
        }

        val center = count / 2
        val normalizedPosition = (index - center).toFloat() / center.toFloat()
        return sideRotation * normalizedPosition
    }

    fun zIndex(index: Int, count: Int): Float {
        if (count % 2 == 0) {
            val leftCenter = (count / 2) - 1
            val rightCenter = count / 2
            return (count - minOf(abs(index - leftCenter), abs(index - rightCenter))).toFloat()
        }
        return (count - abs(index - (count / 2))).toFloat()
    }

    private fun spread(count: Int): Dp = when (count) {
        2 -> twoCoverSpread
        3 -> threeCoverSpread
        else -> collectionSpread
    }
}

object BookclubLayout {
    const val skeletonInkHeightFraction = 0.65f
    const val authHeroFraction = 0.58f
    const val launchHeroFraction = 0.68f
    const val authHeroTopCropFraction = 0.16f
    const val readingRoomAspectRatio = 1402f / 1122f
    const val authPatternTint = 0.06f
    const val authPatternFadeInFraction = 0.32f
    const val authPatternFadeOutFraction = 0.68f
    const val heroFadeStartFraction = 0.34f
    const val heroFadeMiddleFraction = 0.66f
    const val authHeroGradientHeightFraction = 0.68f
    const val authHeroFadeStartFraction = 0.55f
    const val authHeroFadeEndFraction = 0.8f
    const val authHeroSurfaceFadeAlpha = 0.9f
    const val inactiveTabIconScale = 0.94f
    const val sheetScrimAlpha = 0.32f
    const val sheetMaxHeightFraction = 0.90f
    /** Global notification consent quiets subordinate rows without hiding their values. */
    const val notificationCategoriesDisabledAlpha = 0.70f
    const val disabledAlpha = 0.38f
    const val accessibilityStackFontScale = 1.5f
    const val leaderboardRankAlpha = 0.18f
    const val leaderboardFirstRankAlpha = 0.24f
    const val fullAlpha = 1f
    const val transparentAlpha = 0f
}

private fun fraunces(
    weight: FontWeight,
    opticalSize: Int,
    wonk: Float = 0f,
) = FontFamily(
    Font(
        resId = R.font.fraunces_variable,
        weight = weight,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight.weight),
            FontVariation.opticalSizing(opticalSize.sp),
            FontVariation.Setting("SOFT", 22f),
            FontVariation.Setting("WONK", wonk),
        ),
    )
)

private val FrauncesDisplay = fraunces(FontWeight.Black, opticalSize = 48, wonk = 1f)
private val FrauncesHeadlineLarge = fraunces(FontWeight.ExtraBold, opticalSize = 28)
private val FrauncesHeadlineMedium = fraunces(FontWeight.Bold, opticalSize = 24)
private val FrauncesHeadlineSmall = fraunces(FontWeight.Bold, opticalSize = 20)
private val PlusJakartaSans = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Normal.weight)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Medium.weight)),
    ),
    Font(
        resId = R.font.plus_jakarta_sans_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(FontWeight.Bold.weight)),
    ),
)
private val PlusJakartaSansStrong = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Bold.weight),
        ),
    ),
)
private val PlusJakartaSansClubReaction = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans_variable,
        weight = FontWeight(650),
        variationSettings = FontVariation.Settings(FontVariation.weight(650)),
    ),
)

@Immutable
data class BookclubType(
    val displayLarge: TextStyle,
    val headlineLarge: TextStyle,
    val headlineMedium: TextStyle,
    val headlineSmall: TextStyle,
    val bodyLarge: TextStyle,
    val bodyMedium: TextStyle,
    val bodyMediumStrong: TextStyle,
    val labelBold: TextStyle,
    val labelSmall: TextStyle,
    val clubReactionAction: TextStyle,
)

private val Type = BookclubType(
    displayLarge = TextStyle(
        fontFamily = FrauncesDisplay,
        fontWeight = FontWeight.Black,
        fontSize = 48.sp,
        lineHeight = 56.sp,
        letterSpacing = (-0.96).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FrauncesHeadlineLarge,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.28).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FrauncesHeadlineMedium,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FrauncesHeadlineSmall,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 28.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMediumStrong = TextStyle(
        fontFamily = PlusJakartaSansStrong,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    labelBold = TextStyle(
        fontFamily = PlusJakartaSansStrong,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    clubReactionAction = TextStyle(
        fontFamily = PlusJakartaSansClubReaction,
        fontWeight = FontWeight(650),
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
)

private val LocalPalette = staticCompositionLocalOf { LightPalette }
private val LocalAccents = staticCompositionLocalOf { LightAccents }
private val LocalGrades = staticCompositionLocalOf { LightGrades }
private val LocalType = staticCompositionLocalOf { Type }
private val LocalDarkTheme = staticCompositionLocalOf { false }

object BookclubThemeValues {
    val colors: BookclubPalette
        @Composable @ReadOnlyComposable get() = LocalPalette.current
    val accents: BookclubAccents
        @Composable @ReadOnlyComposable get() = LocalAccents.current
    val grades: BookclubGradePalette
        @Composable @ReadOnlyComposable get() = LocalGrades.current
    val type: BookclubType
        @Composable @ReadOnlyComposable get() = LocalType.current
    val isDarkTheme: Boolean
        @Composable @ReadOnlyComposable get() = LocalDarkTheme.current

    val hypeGradient: Brush
        @Composable @ReadOnlyComposable get() = Brush.linearGradient(
            colors = listOf(colors.gradientStart, colors.gradientEnd),
            start = Offset(0f, Float.POSITIVE_INFINITY),
            end = Offset(Float.POSITIVE_INFINITY, 0f),
        )
}

@Composable
fun BookclubTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    val accents = if (darkTheme) DarkAccents else LightAccents
    val grades = if (darkTheme) DarkGrades else LightGrades

    androidx.compose.runtime.CompositionLocalProvider(
        LocalPalette provides palette,
        LocalAccents provides accents,
        LocalGrades provides grades,
        LocalType provides Type,
        LocalDarkTheme provides darkTheme,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkScheme else LightScheme,
            typography = androidx.compose.material3.Typography(
                displayLarge = Type.displayLarge,
                headlineLarge = Type.headlineLarge,
                headlineMedium = Type.headlineMedium,
                headlineSmall = Type.headlineSmall,
                titleLarge = Type.headlineMedium,
                titleMedium = Type.headlineMedium,
                bodyLarge = Type.bodyLarge,
                bodyMedium = Type.bodyMedium,
                labelLarge = Type.labelBold,
                labelSmall = Type.labelSmall,
            ),
            content = content,
        )
    }
}

@Immutable
data class BookclubShadow(val color: Color, val radius: Dp, val y: Dp)

internal fun BookclubShadow.toComposeShadow() = Shadow(
    radius = radius,
    color = color,
    offset = DpOffset(0.dp, y),
)

internal fun Modifier.bookclubShadow(shadow: BookclubShadow?, shape: Shape): Modifier =
    if (shadow == null) this else dropShadow(shape, shadow.toComposeShadow())

object BookclubShadows {
    @Composable
    fun level1() = BookclubShadow(BookclubThemeValues.colors.primary.copy(alpha = 0.08f), 15.dp, 10.dp)

    @Composable
    fun level2() = BookclubShadow(BookclubThemeValues.colors.primary.copy(alpha = 0.12f), 20.dp, 14.dp)

    @Composable
    fun level3() = BookclubShadow(BookclubThemeValues.colors.primary.copy(alpha = 0.16f), 28.dp, 20.dp)

    /** The lighter, tighter shadow used while an interactive element is pressed. */
    @Composable
    fun press() = BookclubShadow(BookclubThemeValues.colors.primary.copy(alpha = 0.10f), 6.dp, 4.dp)

    /** The stronger ambient shadow reserved for the Hype action. */
    @Composable
    fun cta() = BookclubShadow(BookclubThemeValues.colors.primary.copy(alpha = 0.32f), 14.dp, 12.dp)

    /** Neutral, compact shadow reserved for the Club reactions art card. */
    fun clubReactionCard() = BookclubShadow(
        BookclubClubReactionCardColor.overlay.copy(alpha = BookclubClubReactionCardColor.cardShadowOpacity),
        BookclubClubReactionCardMetric.cardShadowBlur / 2f,
        6.dp,
    )

    /** The same neutral ink, with the capsule's tighter shadow blur. */
    fun clubReactionLabel() = BookclubShadow(
        BookclubClubReactionCardColor.overlay.copy(alpha = BookclubClubReactionCardColor.labelShadowOpacity),
        BookclubClubReactionCardMetric.labelShadowBlur / 2f,
        4.dp,
    )
}
/** `components.readingGoalRing` — Home and reading-goal progress ring geometry. */
object BookclubReadingGoalRingMetric {
    val diameter = 132.dp
    val diameterCompact = 56.dp
    val stroke = 12.dp
    val strokeCompact = 6.dp
}

// ReadingInsights viewport/export metrics paired with BookclubPerksMetric in iOS.
object BookclubPerksMetric {
    val storyHeight = 440.dp
    val shareWidth = 320.dp
    val shareHeight = 400.dp
    const val shareScale = 3
}

fun interface AccessibilityAnnouncing {
    fun announce(message: String)
}

/** The weak native View binding does not retain a destroyed Activity. */
class BookclubAccessibilityAnnouncer(view: android.view.View) : AccessibilityAnnouncing {
    private val target = WeakReference(view)

    @Suppress("DEPRECATION")
    override fun announce(message: String) {
        target.get()?.announceForAccessibility(message)
    }
}

/** One result replaces the previous one and produces one accessibility announcement. */
class BookclubToastCenter(
    private val announcer: AccessibilityAnnouncing,
    private val scope: CoroutineScope,
) {
    var message: String? by mutableStateOf(null)
        private set
    var isError by mutableStateOf(false)
        private set
    private var generation = 0L
    private var dismissal: Job? = null

    fun show(message: String, isError: Boolean = false) {
        this.message = message
        this.isError = isError
        announcer.announce(message)
        val current = ++generation
        dismissal?.cancel()
        dismissal = scope.launch {
            delay(BookclubToastMetric.durationMilliseconds)
            if (current == generation) this@BookclubToastCenter.message = null
        }
    }

}

object BookclubToastMetric {
    val iconSize = 16.dp
    const val durationMilliseconds = 2_200L
}

/** Shared presentation mode used by Library and Club book collections. */
enum class BookclubViewMode { Grid, List }

/** Mirrors the existing iOS SafetyReport TextEditor minimum, in points/dp. */
object BookclubSafetyReportMetric { val editorMinimumHeight = 120.dp }


object BookclubTypeScale { const val leaderboardRank = 1.20f }
