package com.queentech.data.usecase.login

import com.queentech.data.database.datastore.UserLocalDataSource
import com.queentech.data.database.room.dao.LottoIssueDao
import com.queentech.data.database.room.dao.ScanHistoryDao
import com.queentech.data.model.common.CommonResponseDto
import com.queentech.data.model.login.EmailRequestBody
import com.queentech.data.model.login.RecoverUserRequestBody
import com.queentech.data.model.login.RecoverUserResponseDto
import com.queentech.data.model.login.SignUpUserRequestBody
import com.queentech.data.model.login.VerifyEmailCodeRequestBody
import com.queentech.data.model.service.UserService
import com.queentech.domain.model.login.User
import com.queentech.domain.model.login.EmailVerificationPurpose
import com.queentech.domain.model.login.SignUpException
import com.queentech.domain.model.login.SignUpResultStatus
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserRepositoryImplTest {

    private val userService: UserService = mockk()
    private val localDataSource: UserLocalDataSource = mockk()
    private val lottoIssueDao: LottoIssueDao = mockk()
    private val scanHistoryDao: ScanHistoryDao = mockk()
    private val user = User(
        name = "홍길동",
        email = "hong@test.com",
        birth = "1990-01-01",
        phone = "01011112222",
    )
    private val repository = UserRepositoryImpl(
        userService = userService,
        localDataSource = localDataSource,
        lottoIssueDao = lottoIssueDao,
        scanHistoryDao = scanHistoryDao,
    )

    @Test
    fun `sendVerificationCode requests the normalized email`() = runTest {
        coEvery {
            userService.sendVerificationCode(
                EmailRequestBody("user@example.com", "registration")
            )
        } returns CommonResponseDto(status = "8200")

        val result = repository.sendVerificationCode(
            " User@Example.com ",
            EmailVerificationPurpose.REGISTRATION,
        )

        assertTrue(result.isSuccess)
        coVerify {
            userService.sendVerificationCode(
                EmailRequestBody("user@example.com", "registration")
            )
        }
    }

    @Test
    fun `verifyEmailCode returns the one-time registration proof`() = runTest {
        coEvery {
            userService.verifyEmailCode(
                VerifyEmailCodeRequestBody(
                    email = "user@example.com",
                    code = "123456",
                    purpose = "registration",
                )
            )
        } returns CommonResponseDto(
            status = "8200",
            verificationToken = "one-time-proof",
        )

        val result = repository.verifyEmailCode(
            email = " User@Example.com ",
            code = "123456",
            purpose = EmailVerificationPurpose.REGISTRATION,
        )

        assertTrue(result.isSuccess)
        assertTrue(result.getOrThrow().verificationToken == "one-time-proof")
    }

    @Test
    fun `signUp sends the verification proof to sub backend and saves the user`() = runTest {
        coEvery {
            userService.signUpUser(
                SignUpUserRequestBody(
                    name = user.name,
                    email = user.email,
                    birth = user.birth,
                    phone = user.phone,
                    verificationToken = "one-time-proof",
                )
            )
        } returns CommonResponseDto(status = "8200", sessionToken = "session-1")
        coJustRun { localDataSource.saveUser(user) }
        coJustRun { localDataSource.saveSessionToken("session-1") }

        val result = repository.signUp(
            name = user.name,
            email = user.email,
            birth = user.birth,
            phone = user.phone,
            verificationToken = "one-time-proof",
        )

        assertTrue(result.isSuccess)
        coVerify { localDataSource.saveUser(user) }
        coVerify { localDataSource.saveSessionToken("session-1") }
    }

    @Test
    fun `signUp exposes invalid verification proof without saving the user`() = runTest {
        coEvery { userService.signUpUser(any()) } returns CommonResponseDto(status = "8703")

        val result = repository.signUp(
            name = user.name,
            email = user.email,
            birth = user.birth,
            phone = user.phone,
            verificationToken = "expired-proof",
        )

        val error = result.exceptionOrNull() as SignUpException
        assertTrue(error.status == SignUpResultStatus.EMAIL_PROOF_INVALID)
        coVerify(exactly = 0) { localDataSource.saveUser(any()) }
    }

    @Test
    fun `recoverAccount saves the server profile without using request values`() = runTest {
        val recoveredUser = user.copy(
            name = "서버 이름",
            email = "server@example.com",
            birth = "1988-12-31",
            phone = "01099998888",
            tier = User.TIER_PREMIUM,
        )
        coEvery {
            userService.recoverUser(
                RecoverUserRequestBody(
                    email = "user@example.com",
                    phone = "01011112222",
                    verificationToken = "recovery-proof",
                )
            )
        } returns RecoverUserResponseDto(
            status = "8200",
            name = recoveredUser.name,
            email = recoveredUser.email,
            birth = recoveredUser.birth,
            phone = recoveredUser.phone,
            tier = recoveredUser.tier,
            sessionToken = "session-1",
        )
        coJustRun { localDataSource.saveUser(recoveredUser) }
        coJustRun { localDataSource.saveSessionToken("session-1") }

        val result = repository.recoverAccount(
            email = " User@Example.com ",
            phone = "01011112222",
            verificationToken = "recovery-proof",
        )

        assertEquals(recoveredUser, result.getOrThrow())
        assertEquals(recoveredUser, repository.currentUser.value)
        coVerify { localDataSource.saveUser(recoveredUser) }
        coVerify { localDataSource.saveSessionToken("session-1") }
    }

    @Test
    fun `recoverAccount does not save a malformed success response`() = runTest {
        coEvery { userService.recoverUser(any()) } returns RecoverUserResponseDto(
            status = "8200",
            email = "user@example.com",
            phone = "01011112222",
            tier = User.TIER_FREE,
        )

        val result = repository.recoverAccount(
            email = "user@example.com",
            phone = "01011112222",
            verificationToken = "recovery-proof",
        )

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { localDataSource.saveUser(any()) }
    }

    @Test
    fun `deleteAccount clears local data only when server withdrawal succeeds`() = runTest {
        loadCachedUser()
        coEvery { localDataSource.getSessionToken() } returns "session-1"
        coEvery { userService.withdraw(any()) } returns CommonResponseDto(status = "8200")
        coJustRun { localDataSource.clear() }
        coJustRun { lottoIssueDao.deleteAll() }
        coJustRun { scanHistoryDao.deleteAll() }

        val result = repository.deleteAccount()

        assertTrue(result.isSuccess)
        coVerify { userService.withdraw("Bearer session-1") }
        coVerify { localDataSource.clear() }
        coVerify { lottoIssueDao.deleteAll() }
        coVerify { scanHistoryDao.deleteAll() }
    }

    @Test
    fun `deleteAccount preserves local data when server returns failure status`() = runTest {
        loadCachedUser()
        coEvery { localDataSource.getSessionToken() } returns "session-1"
        coEvery { userService.withdraw(any()) } returns CommonResponseDto(status = "8655")

        val result = repository.deleteAccount()

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { localDataSource.clear() }
        coVerify(exactly = 0) { lottoIssueDao.deleteAll() }
        coVerify(exactly = 0) { scanHistoryDao.deleteAll() }
    }

    @Test
    fun `deleteAccount preserves local data when server request throws`() = runTest {
        loadCachedUser()
        coEvery { localDataSource.getSessionToken() } returns "session-1"
        coEvery { userService.withdraw(any()) } throws RuntimeException("Timeout")

        val result = repository.deleteAccount()

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { localDataSource.clear() }
        coVerify(exactly = 0) { lottoIssueDao.deleteAll() }
        coVerify(exactly = 0) { scanHistoryDao.deleteAll() }
    }

    private suspend fun loadCachedUser() {
        every { localDataSource.userFlow } returns flowOf(user)
        repository.loadCachedUser()
    }
}
