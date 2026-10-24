package com.bookclub.app.core.auth.models

import kotlinx.serialization.Serializable

/** Server-owned age projection. The client renders it and never computes eligibility. */
@Serializable
data class AccountAge(
    val ageStatus: String,
    val ageBand: String,
    val ageAssurance: String? = null,
    val canPurchase: Boolean = false,
    val purchaseBlockReason: String? = null,
) {
    /** True until the account has a stored birth month; only `setBirthMonth` is accepted then. */
    val requiresBirthDate: Boolean get() = ageStatus == "required"

    /** 16–17 accounts get protective defaults from the server. */
    val isMinor: Boolean get() = ageBand == "16_17"
}

@Serializable
data class AccountAgeEnvelope(val age: AccountAge)

@Serializable
data class BirthMonthRequest(val birthYear: Int, val birthMonth: Int)

@Serializable
data class AgeSignalRequest(val source: String, val result: String)
