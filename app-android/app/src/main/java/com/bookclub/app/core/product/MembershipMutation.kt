package com.bookclub.app.core.product

import com.bookclub.app.core.network.OperationId

enum class MembershipMutation(val operation: OperationId) {
    Promote(OperationId.PROMOTE_CLUB_MEMBERSHIP),
    Demote(OperationId.DEMOTE_CLUB_MEMBERSHIP),
    Block(OperationId.BLOCK_CLUB_MEMBERSHIP),
    Unblock(OperationId.UNBLOCK_CLUB_MEMBERSHIP),
}
