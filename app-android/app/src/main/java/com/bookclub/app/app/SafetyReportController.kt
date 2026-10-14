package com.bookclub.app.app

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.safety.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class SafetyReportController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    host: SafetyReportHost,
) : SafetyReportHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private var sessionGeneration: Long by store::sessionGeneration

    fun reportSafetyConcern(target: SafetyReportTarget) {
        mutableState.update { current ->
            val presentationId = current.product.clubs.safetyReportPresentationId + 1L
            current.copy(
                product = current.product.copy(
                    clubs = current.product.clubs.copy(
                        safetyReportIsSubmitting = false,
                        safetyReportError = null,
                        safetyReportReceipt = null,
                        safetyReportPresentationId = presentationId,
                    ),
                    sheet = ProductSheet.SafetyReport(target, presentationId),
                    sheetBackStack = emptyList(),
                )
            )
        }
    }

    fun clearSafetyReportError() {
        updateClubsState { it.copy(safetyReportError = null) }
    }

    fun submitSafetyReport(
        target: SafetyReportTarget,
        presentationId: Long,
        reason: SafetyReportReason,
        explanation: String?,
        mutationId: String,
    ) {
        val currentSheet = mutableState.value.product.sheet
        if (currentSheet !is ProductSheet.SafetyReport ||
            currentSheet.target != target ||
            currentSheet.presentationId != presentationId ||
            mutableState.value.product.clubs.safetyReportIsSubmitting ||
            mutableState.value.product.clubs.safetyReportReceipt != null
        ) return
        updateClubsState {
            it.copy(safetyReportIsSubmitting = true, safetyReportError = null)
        }
        val capturedSessionGeneration = sessionGeneration
        viewModelScope.launch {
            try {
                val receipt = productRepository.submitSafetyReport(
                    target = target,
                    reason = reason,
                    explanation = explanation?.trim()?.takeIf(String::isNotEmpty),
                    mutationId = mutationId,
                )
                mutableState.update { current ->
                    val sheet = current.product.sheet
                    if (sessionGeneration != capturedSessionGeneration ||
                        sheet !is ProductSheet.SafetyReport ||
                        sheet.target != target || sheet.presentationId != presentationId
                    ) return@update current
                    current.copy(
                        product = current.product.copy(
                            clubs = current.product.clubs.copy(
                                safetyReportIsSubmitting = false,
                                safetyReportError = null,
                                safetyReportReceipt = receipt,
                            )
                        )
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                mutableState.update { current ->
                    val sheet = current.product.sheet
                    if (sessionGeneration != capturedSessionGeneration ||
                        sheet !is ProductSheet.SafetyReport ||
                        sheet.target != target || sheet.presentationId != presentationId
                    ) return@update current
                    current.copy(
                        product = current.product.copy(
                            clubs = current.product.clubs.copy(
                                safetyReportIsSubmitting = false,
                                safetyReportError = safetyReportErrorMessage(
                                    error,
                                    mutableState.value.language,
                                    copy,
                                ),
                            )
                        )
                    )
                }
            }
        }
    }
}
