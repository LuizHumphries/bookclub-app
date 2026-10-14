package com.bookclub.app.app

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import kotlinx.coroutines.flow.update

/**
 * Writes mutation outcomes (library busy/error flags, toasts, localized error strings) into the
 * single state flow. It implements [SessionHelpers] so controllers keep calling the same names.
 * Cross-feature reads and reactions are injected as functions, never as controllers.
 */
internal class SessionMutationWriter(
    store: SessionStore,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    private val pendingCompletionCorrectionBookIds: () -> Set<String>,
    private val refreshClubProjectionsAfterLibraryMutation: (String) -> Unit,
    private val requestMutationReconciliation: (MutationIntent) -> Unit,
) : SessionHelpers {
    private val mutableState = store.mutableState

    override fun showToast(key: String) {
        mutableState.update { current ->
            current.copy(product = current.product.copy(toast = copy.text(key, current.language)))
        }
    }

    override fun setLibraryMutation(id: String, active: Boolean) {
        mutableState.update { current ->
            val library = current.product.library
            current.copy(
                product = current.product.copy(
                    library = library.copy(
                        mutatingIds = if (active) library.mutatingIds + id else library.mutatingIds - id,
                        operationErrors = library.operationErrors - id,
                        pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                    )
                )
            )
        }
    }

    override fun setLibraryError(id: String, error: Throwable, fallbackKey: String) {
        val language = mutableState.value.language
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code
            ?.rawValue
        setLibraryError(
            id = id,
            message = copy.apiErrorMessage(
                code = code,
                language = language,
                fallback = copy.text(fallbackKey, language),
            ),
        )
    }

    override fun setLibraryError(id: String, message: String) {
        mutableState.update { current ->
            val library = current.product.library
            current.copy(
                product = current.product.copy(
                    library = library.copy(
                        mutatingIds = library.mutatingIds - id,
                        operationErrors = library.operationErrors + (id to message),
                        reviewConflictIds = library.reviewConflictIds - id,
                        pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                    )
                )
            )
        }
    }

    override fun finishLibraryMutation(id: String, toast: String?) {
        mutableState.update { current ->
            val library = current.product.library
            current.copy(
                product = current.product.copy(
                    library = library.copy(
                        mutatingIds = library.mutatingIds - id,
                        operationErrors = library.operationErrors - id,
                        reviewConflictIds = library.reviewConflictIds - id,
                        pendingCompletionCorrectionIds = pendingCompletionCorrectionBookIds(),
                    ),
                    toast = toast ?: current.product.toast,
                )
            )
        }
        refreshClubProjectionsAfterLibraryMutation(id)
    }

    override fun clubError(
        error: Throwable?,
        language: ProductLanguage,
        fallbackKey: String,
    ): String {
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
            ?.code
            ?.rawValue
        return copy.apiErrorMessage(
            code = code,
            language = language,
            fallback = copy.text(fallbackKey, language),
        )
    }

    override fun mutationIdOrNull(intent: MutationIntent): String? = try {
        mutationIntents.idFor(intent)
    } catch (_: MutationIntentExpiredException) {
        requestMutationReconciliation(intent)
        null
    }
}
