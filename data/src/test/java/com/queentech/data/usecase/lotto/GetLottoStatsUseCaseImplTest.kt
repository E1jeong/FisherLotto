package com.queentech.data.usecase.lotto

import com.google.gson.Gson
import com.queentech.data.model.lotto.GetLottoStatsResponse
import com.queentech.data.model.service.SubLottoService
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GetLottoStatsUseCaseImplTest {

    private val subLottoService: SubLottoService = mockk()
    private val useCase = GetLottoStatsUseCaseImpl(subLottoService)

    // Retrofit과 같은 방식(Gson)으로 서버 응답 본문을 DTO로 변환한다.
    private fun parse(json: String) = Gson().fromJson(json, GetLottoStatsResponse::class.java)

    @Test
    fun `8200 response maps to domain model`() = runTest {
        coEvery { subLottoService.getStats(round = 1251) } returns parse(
            """{"status":"8200","lottoRound":1251,"pickDate":"2026-11-28","grade1":0,"grade2":1,""" +
                """"grade3":17,"grade4":836,"grade5":13520,"combiCount":612480}"""
        )

        val result = useCase(1251)

        assertTrue(result.isSuccess)
        val stats = result.getOrThrow()!!
        assertEquals(1251, stats.roundInt)
        assertEquals(612480, stats.combiCount)
    }

    @Test
    fun `8404 response returns success with null as not yet aggregated`() = runTest {
        coEvery { subLottoService.getStats(round = 1252) } returns parse("""{"status":"8404"}""")

        val result = useCase(1252)

        assertTrue(result.isSuccess)
        assertNull(result.getOrThrow())
    }

    @Test
    fun `service exception returns failure`() = runTest {
        coEvery { subLottoService.getStats(round = any()) } throws RuntimeException("Network error")

        val result = useCase(1252)

        assertTrue(result.isFailure)
    }
}
