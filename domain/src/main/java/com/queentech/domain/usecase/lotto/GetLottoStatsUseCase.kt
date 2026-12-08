package com.queentech.domain.usecase.lotto

import com.queentech.domain.model.lotto.GetLottoStats

interface GetLottoStatsUseCase {

    /** 성공 값이 null이면 해당 회차 통계가 아직 집계되지 않은 상태다. */
    suspend operator fun invoke(
        round: Int,
    ): Result<GetLottoStats?>
}
