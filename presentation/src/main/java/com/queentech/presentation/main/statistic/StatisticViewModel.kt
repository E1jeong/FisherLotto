package com.queentech.presentation.main.statistic

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.queentech.domain.model.lotto.GetLottoNumber
import com.queentech.domain.model.lotto.GetLottoStats
import com.queentech.domain.usecase.lotto.GetLottoNumberUseCase
import com.queentech.domain.usecase.lotto.GetLottoStatsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import org.orbitmvi.orbit.Container
import org.orbitmvi.orbit.ContainerHost
import org.orbitmvi.orbit.syntax.simple.intent
import org.orbitmvi.orbit.syntax.simple.postSideEffect
import org.orbitmvi.orbit.syntax.simple.reduce
import org.orbitmvi.orbit.viewmodel.container
import javax.inject.Inject

@HiltViewModel
class StatisticViewModel @Inject constructor(
    private val getLottoNumberUseCase: GetLottoNumberUseCase,
    private val getLottoStatsUseCase: GetLottoStatsUseCase,
) : ViewModel(), ContainerHost<StatisticState, StatisticSideEffect> {

    override val container: Container<StatisticState, StatisticSideEffect> = container(
        initialState = StatisticState(),
        buildSettings = {
            this.exceptionHandler = CoroutineExceptionHandler { _, throwable ->
                intent {
                    // 에러 발생 시 로딩/페이징 상태 해제
                    reduce { state.copy(isLoading = false, isPaginating = false) }
                    postSideEffect(StatisticSideEffect.Toast("통계 정보를 불러오지 못했습니다."))
                    Log.e(TAG, "Statistic loading failed")
                }
            }
        },
        onCreate = {
            loadInitialData()
        }
    )

    companion object {
        const val TAG = "StatisticViewModel"
        const val PAGE_SIZE = 10 // 한 번에 불러올 회차 개수
        const val ISSUED_STATS_SIZE = 5 // 발급 통계에 표시할 최신 회차 개수
    }

    private fun loadInitialData() = intent {
        reduce { state.copy(isLoading = true, lottoList = emptyList(), issuedStatsList = emptyList()) }

        // 1. 최신 회차(0) 정보 가져오기
        val latestLotto = getLottoNumberUseCase(round = 0).getOrNull()
        if (latestLotto == null) {
            reduce { state.copy(isLoading = false) }
            postSideEffect(StatisticSideEffect.Toast("최신 회차 정보를 불러오지 못했습니다."))
            return@intent
        }

        // GetLottoNumber 모델의 확장 프로퍼티 사용
        val latestRound = latestLotto.roundInt
        val startRound = maxOf(1, latestRound - PAGE_SIZE + 1)
        val statsStartRound = maxOf(1, latestRound - ISSUED_STATS_SIZE + 1)

        // 2. 최신 회차부터 10개 병렬로 불러오기 + 발급 통계 최신 5개 회차 병렬로 불러오기
        val (listResult, statsResult) = coroutineScope {
            val listDeferred = async { fetchLottoRange(startRound, latestRound) }
            val statsDeferred = async { fetchStatsRange(statsStartRound, latestRound) }
            listDeferred.await() to statsDeferred.await()
        }

        val (fetchedList, listHasError) = listResult
        val (fetchedStats, statsHasError) = statsResult

        if (listHasError || statsHasError) {
            postSideEffect(StatisticSideEffect.Toast("일부 회차 정보를 불러오지 못했습니다."))
        }

        reduce {
            state.copy(
                lottoList = fetchedList,
                issuedStatsList = fetchedStats,
                nextRoundToFetch = startRound - 1,
                isLoading = false
            )
        }
    }

    fun loadMoreData() = intent {
        val nextRound = state.nextRoundToFetch

        // 이미 로딩중이거나, 더 이상 불러올 데이터가 없으면 무시
        if (state.isPaginating || state.isLoading || nextRound == null || nextRound < 1) {
            return@intent
        }

        reduce { state.copy(isPaginating = true) }

        delay(1500L)

        val endRound = nextRound
        val startRound = maxOf(1, endRound - PAGE_SIZE + 1)

        val (fetchedList, hasError) = fetchLottoRange(startRound, endRound)
        if (hasError) {
            postSideEffect(StatisticSideEffect.Toast("일부 회차 정보를 불러오지 못했습니다."))
        }

        reduce {
            state.copy(
                lottoList = state.lottoList + fetchedList,
                nextRoundToFetch = startRound - 1,
                isPaginating = false
            )
        }
    }

    fun retryIssuedStats() = intent {
        if (state.isLoading) return@intent

        reduce { state.copy(isLoading = true) }

        val latestLotto = getLottoNumberUseCase(round = 0).getOrNull()
        if (latestLotto == null) {
            reduce { state.copy(isLoading = false) }
            postSideEffect(StatisticSideEffect.Toast("최신 회차 정보를 불러오지 못했습니다."))
            return@intent
        }

        val latestRound = latestLotto.roundInt
        val statsStartRound = maxOf(1, latestRound - ISSUED_STATS_SIZE + 1)
        val (fetchedStats, hasError) = fetchStatsRange(statsStartRound, latestRound)

        if (hasError) {
            postSideEffect(StatisticSideEffect.Toast("일부 회차 정보를 불러오지 못했습니다."))
        }

        reduce {
            state.copy(
                issuedStatsList = fetchedStats,
                isLoading = false,
            )
        }
    }

    private suspend fun fetchLottoRange(start: Int, end: Int): Pair<List<GetLottoNumber>, Boolean> = coroutineScope {
        var hasError = false
        val fetched = (start..end).map { round ->
            async {
                getLottoNumberUseCase(round)
            }
        }
            .awaitAll()
            .mapNotNull { result ->
                if (result.isFailure) {
                    hasError = true
                }
                result.getOrNull()
            }
            .sortedByDescending { it.roundInt }
        Pair(fetched, hasError)
    }

    private suspend fun fetchStatsRange(start: Int, end: Int): Pair<List<IssuedStatsRow>, Boolean> = coroutineScope {
        var hasError = false
        val fetched = (start..end).map { round ->
            async {
                round to getLottoStatsUseCase(round)
            }
        }
            .awaitAll()
            .mapNotNull { (round, result) ->
                result.fold(
                    onSuccess = { stats ->
                        if (stats == null) IssuedStatsRow.Pending(round) else IssuedStatsRow.Ready(stats)
                    },
                    onFailure = {
                        hasError = true
                        null
                    },
                )
            }
            .sortedByDescending { it.round }
        Pair(fetched, hasError)
    }
}

@Immutable
data class StatisticState(
    val lottoList: List<GetLottoNumber> = emptyList(), // 데이터 타입 변경
    val issuedStatsList: List<IssuedStatsRow> = emptyList(), // 발급 번호 당첨 통계
    val isLoading: Boolean = false,
    val isPaginating: Boolean = false,
    val nextRoundToFetch: Int? = null,
)

// 발급 통계 한 행: 집계 완료(Ready) 또는 서버에 아직 올라오지 않은 회차(Pending)
@Immutable
sealed interface IssuedStatsRow {
    val round: Int

    data class Ready(val stats: GetLottoStats) : IssuedStatsRow {
        override val round: Int get() = stats.roundInt
    }

    data class Pending(override val round: Int) : IssuedStatsRow
}

sealed interface StatisticSideEffect {
    data class Toast(val message: String) : StatisticSideEffect
}
