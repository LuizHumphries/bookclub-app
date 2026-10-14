package com.bookclub.app.core.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.installations.FirebaseInstallations
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

interface InstallationIdProvider {
    val isConfigured: Boolean
    suspend fun installationId(): String
}

/** Firebase's FID, which is the identifier expected by PUT /v1/push-installations/current. */
class FirebaseInstallationIdProvider(context: Context) : InstallationIdProvider {
    private val appContext = context.applicationContext

    override val isConfigured: Boolean
        get() = FirebaseApp.getApps(appContext).isNotEmpty()

    override suspend fun installationId(): String = suspendCancellableCoroutine { continuation ->
        FirebaseInstallations.getInstance().id.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val id = task.result?.trim().orEmpty()
                if (id.isNotEmpty()) continuation.resume(id)
                else continuation.resumeWith(Result.failure(IllegalStateException("Firebase installation ID was empty")))
            } else {
                continuation.resumeWith(
                    Result.failure(task.exception ?: IllegalStateException("Firebase installation ID unavailable"))
                )
            }
        }
    }
}
