package com.bookclub.app.core.push

import android.content.Intent
import java.util.UUID

sealed interface PushDestination {
    data object Home : PushDestination
    data class Club(val clubId: String) : PushDestination
    data class ClubBook(val clubId: String, val clubBookId: String) : PushDestination
    data class UserBook(val userBookId: String) : PushDestination
}

data class PushPayload(
    val schemaVersion: Int,
    val type: String,
    val destination: PushDestination,
) {
    fun putInto(intent: Intent): Intent = intent
        .putExtra(ExtraSchemaVersion, schemaVersion)
        .putExtra(ExtraType, type)
        .apply {
            when (val route = destination) {
                PushDestination.Home -> Unit
                is PushDestination.Club -> putExtra(ExtraClubId, route.clubId)
                is PushDestination.ClubBook -> {
                    putExtra(ExtraClubId, route.clubId)
                    putExtra(ExtraClubBookId, route.clubBookId)
                }
                is PushDestination.UserBook -> putExtra(ExtraUserBookId, route.userBookId)
            }
        }

    companion object {
        private val AllowedKeys = setOf(
            "schemaVersion",
            "type",
            "clubId",
            "clubBookId",
            "userBookId",
        )

        private const val ExtraSchemaVersion = "bookclub.push.schemaVersion"
        private const val ExtraType = "bookclub.push.type"
        private const val ExtraClubId = "bookclub.push.clubId"
        private const val ExtraClubBookId = "bookclub.push.clubBookId"
        private const val ExtraUserBookId = "bookclub.push.userBookId"

        fun parse(data: Map<String, String>): PushPayload? {
            if (!AllowedKeys.containsAll(data.keys)) return null
            val version = data["schemaVersion"]?.toIntOrNull()?.takeIf { it == 1 } ?: return null
            return when (val type = data["type"]) {
                "home" -> if (data.keys == setOf("schemaVersion", "type")) {
                    PushPayload(version, type, PushDestination.Home)
                } else {
                    null
                }
                "club" -> uuid(data["clubId"])?.let { id ->
                    if (data.keys == setOf("schemaVersion", "type", "clubId")) {
                        PushPayload(version, type, PushDestination.Club(id))
                    } else null
                }
                "clubBook" -> {
                    val clubId = uuid(data["clubId"])
                    val clubBookId = uuid(data["clubBookId"])
                    if (
                        clubId != null && clubBookId != null &&
                        data.keys == setOf("schemaVersion", "type", "clubId", "clubBookId")
                    ) {
                        PushPayload(version, type, PushDestination.ClubBook(clubId, clubBookId))
                    } else null
                }
                "userBook" -> uuid(data["userBookId"])?.let { id ->
                    if (data.keys == setOf("schemaVersion", "type", "userBookId")) {
                        PushPayload(version, type, PushDestination.UserBook(id))
                    } else null
                }
                else -> null
            }
        }

        fun fromIntent(intent: Intent?): PushPayload? {
            intent ?: return null
            if (intent.hasExtra(ExtraSchemaVersion) || intent.hasExtra(ExtraType)) {
                val version = intent.getIntExtra(ExtraSchemaVersion, -1)
                val type = intent.getStringExtra(ExtraType) ?: return null
                return parse(
                    buildMap {
                        put("schemaVersion", version.toString())
                        put("type", type)
                        intent.getStringExtra(ExtraClubId)?.let { put("clubId", it) }
                        intent.getStringExtra(ExtraClubBookId)?.let { put("clubBookId", it) }
                        intent.getStringExtra(ExtraUserBookId)?.let { put("userBookId", it) }
                    }
                )
            }

            // Notification+data messages opened from the system tray bypass
            // FirebaseMessagingService and place the original FCM data keys on the launch intent.
            val extras = intent.extras ?: return null
            return parseSystemTrayData(
                extras.keySet().associateWith { key ->
                    if (isFirebaseSystemKey(key)) ""
                    else runCatching { intent.getStringExtra(key) }.getOrNull().orEmpty()
                }
            )
        }

        internal fun parseSystemTrayData(data: Map<String, String>): PushPayload? {
            val customData = data.filterKeys { key -> !isFirebaseSystemKey(key) }
            if (!AllowedKeys.containsAll(customData.keys)) return null
            return parse(customData)
        }

        private fun uuid(value: String?): String? = value?.takeIf { raw ->
            runCatching { UUID.fromString(raw) }.isSuccess
        }

        private fun isFirebaseSystemKey(key: String): Boolean =
            key.startsWith("google.") || key.startsWith("gcm.") ||
                key == "from" || key == "collapse_key" || key == "message_type"
    }
}
