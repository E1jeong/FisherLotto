package com.queentech.data.usecase.fcm

import com.google.firebase.messaging.FirebaseMessaging
import com.queentech.data.database.datastore.FcmLocalDataSource
import com.queentech.data.database.datastore.UserLocalDataSource
import com.queentech.data.model.fcm.FcmTokenRequest
import com.queentech.data.model.service.FcmService
import com.queentech.domain.usecase.fcm.FcmRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

class FcmRepositoryImpl @Inject constructor(
    private val fcmLocalDataSource: FcmLocalDataSource,
    private val userLocalDataSource: UserLocalDataSource,
    private val fcmService: FcmService,
) : FcmRepository {

    override suspend fun getFreshToken(): String? = suspendCancellableCoroutine { continuation ->
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token -> continuation.resume(token) }
            .addOnFailureListener { continuation.resume(null) }
    }

    override suspend fun getCachedToken(): String? {
        return fcmLocalDataSource.getToken()
    }

    override suspend fun saveTokenToCache(token: String) {
        fcmLocalDataSource.saveToken(token)
    }

    override suspend fun getCachedEmail(): String? {
        return fcmLocalDataSource.getEmail()
    }

    override suspend fun saveEmailToCache(email: String) {
        fcmLocalDataSource.saveEmail(email)
    }

    override suspend fun hasShownNotificationPermissionPrompt(): Boolean {
        return fcmLocalDataSource.hasShownNotificationPermissionPrompt()
    }

    override suspend fun markNotificationPermissionPromptShown() {
        fcmLocalDataSource.markNotificationPermissionPromptShown()
    }

    override suspend fun sendTokenToServer(fcmToken: String): Result<Unit> {
        return try {
            val sessionToken = userLocalDataSource.getSessionToken()
                ?: return Result.failure(IllegalStateException("Missing session token"))
            fcmService.registerToken("Bearer $sessionToken", FcmTokenRequest(fcmToken = fcmToken))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
