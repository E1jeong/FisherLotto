package com.queentech.data.usecase.fcm

import com.queentech.data.database.datastore.FcmLocalDataSource
import com.queentech.data.database.datastore.UserLocalDataSource
import com.queentech.data.model.fcm.FcmTokenRequest
import com.queentech.data.model.service.FcmService
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class FcmRepositoryImplTest {

    private val fcmLocalDataSource: FcmLocalDataSource = mockk()
    private val userLocalDataSource: UserLocalDataSource = mockk()
    private val fcmService: FcmService = mockk()
    private val repository = FcmRepositoryImpl(
        fcmLocalDataSource = fcmLocalDataSource,
        userLocalDataSource = userLocalDataSource,
        fcmService = fcmService,
    )

    @Test
    fun `sendTokenToServer sends the stored session token as a bearer header`() = runTest {
        coEvery { userLocalDataSource.getSessionToken() } returns "session-1"
        coJustRun { fcmService.registerToken(any(), any()) }

        val result = repository.sendTokenToServer("fcm-1")

        assertTrue(result.isSuccess)
        coVerify { fcmService.registerToken("Bearer session-1", FcmTokenRequest(fcmToken = "fcm-1")) }
    }
}
