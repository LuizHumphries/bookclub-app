package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models

sealed interface OwnershipTransferFailure {
    data object Connectivity : OwnershipTransferFailure
    data object ResultMismatch : OwnershipTransferFailure
    data object Refresh : OwnershipTransferFailure
    data object Implementation : OwnershipTransferFailure
    data class Semantic(val code: String) : OwnershipTransferFailure
}
enum class OwnershipTransferRetryTarget { None, Mutation, FullRefresh, FreshPreview }
sealed class OwnershipTransferCoordinatorError : IllegalStateException() {
    data object MissingPreviewOperation : OwnershipTransferCoordinatorError()
    data object MissingCommitOperation : OwnershipTransferCoordinatorError()
    data object MissingFullRefreshOperation : OwnershipTransferCoordinatorError()
}
