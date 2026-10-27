package com.bookclub.app.feature.userbook.models

import com.bookclub.app.feature.userbook.models.APIUserBookAnnotation

/** What the Review editor sheet works on: the existing review, or null to write a new one. */
data class ReviewEditorTarget(val annotation: APIUserBookAnnotation?)
