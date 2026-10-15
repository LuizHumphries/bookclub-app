package com.bookclub.app.feature.whatsnew

import com.bookclub.app.R
import com.bookclub.app.core.copy.ProductLanguage

/**
 * The six beats of release v3. The first is an invitation rather than a feature, so its footer
 * reads Dismiss / Check updates; the rest read Back / Next, and the last one Back / Done.
 */
internal enum class WhatIsNewStep {
    Intro,
    Calendar,
    Flame,
    Backdate,
    Badges,
    Reviews,
    ;

    val index: Int get() = ordinal
}

internal val whatIsNewSteps = WhatIsNewStep.entries

internal val WhatIsNewStep.titleKey: String
    get() = when (this) {
        WhatIsNewStep.Intro -> "changelogIntroTitle"
        WhatIsNewStep.Calendar -> "changelogCalendarTitle"
        WhatIsNewStep.Flame -> "changelogFlameTitle"
        WhatIsNewStep.Backdate -> "changelogBackdateTitle"
        WhatIsNewStep.Badges -> "changelogBadgesTitle"
        WhatIsNewStep.Reviews -> "changelogReviewsTitle"
    }

internal val WhatIsNewStep.bodyKey: String
    get() = when (this) {
        WhatIsNewStep.Intro -> "changelogIntroBody"
        WhatIsNewStep.Calendar -> "changelogCalendarBody"
        WhatIsNewStep.Flame -> "changelogFlameBody"
        WhatIsNewStep.Backdate -> "changelogBackdateBody"
        WhatIsNewStep.Badges -> "changelogBadgesBody"
        WhatIsNewStep.Reviews -> "changelogReviewsBody"
    }

// v3 artwork is text-free and locale-neutral, so a single drawable serves both languages.
internal fun artworkFor(step: WhatIsNewStep, language: ProductLanguage): Int = when (step) {
    WhatIsNewStep.Intro -> R.drawable.bookclub_update_v3_intro
    WhatIsNewStep.Calendar -> R.drawable.bookclub_update_v3_calendar
    WhatIsNewStep.Flame -> R.drawable.bookclub_update_v3_flame
    WhatIsNewStep.Backdate -> R.drawable.bookclub_update_v3_backdate
    WhatIsNewStep.Badges -> R.drawable.bookclub_update_v3_badges
    // No dedicated art yet: the review page borrows the opening illustration.
    WhatIsNewStep.Reviews -> R.drawable.bookclub_update_v3_intro
}
