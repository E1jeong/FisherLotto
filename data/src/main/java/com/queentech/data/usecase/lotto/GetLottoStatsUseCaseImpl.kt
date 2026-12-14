package com.queentech.data.usecase.lotto

import com.queentech.data.model.lotto.toDomainModel
import com.queentech.data.model.service.SubLottoService
import com.queentech.data.util.resultOf
import com.queentech.domain.model.lotto.GetLottoStats
import com.queentech.domain.usecase.lotto.GetLottoStatsUseCase
import javax.inject.Inject

class GetLottoStatsUseCaseImpl @Inject constructor(
    private val subLottoService: SubLottoService,
) : GetLottoStatsUseCase {

    override suspend fun invoke(round: Int): Result<GetLottoStats?> = resultOf {
        val response = subLottoService.getStats(round = round)

        // 8404: T_RESULT_COMBI에 해당 회차가 아직 올라오지 않음 (오류 아님)
        if (response.status == STATUS_NOT_AGGREGATED) return@resultOf null

        response.toDomainModel()
    }

    private companion object {
        const val STATUS_NOT_AGGREGATED = "8404"
    }
}
