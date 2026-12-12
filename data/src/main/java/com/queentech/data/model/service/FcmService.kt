package com.queentech.data.model.service

import com.queentech.data.model.fcm.FcmTokenRequest
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface FcmService {
    @POST("api/fcm/token")
    suspend fun registerToken(
        @Header("Authorization") authorization: String,
        @Body request: FcmTokenRequest,
    )
}
