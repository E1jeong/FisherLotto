package com.queentech.presentation.main.statistic

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.queentech.domain.model.lotto.GetLottoNumber
import com.queentech.domain.model.lotto.GetLottoStats
import com.queentech.presentation.component.text.AutoSizeText
import com.queentech.presentation.theme.AccentBlue
import com.queentech.presentation.theme.AccentGold
import com.queentech.presentation.theme.AccentGreen
import com.queentech.presentation.theme.AccentRed
import com.queentech.presentation.theme.BgDark
import com.queentech.presentation.theme.CardBg
import com.queentech.presentation.theme.DividerColor
import com.queentech.presentation.theme.FisherLottoTheme
import com.queentech.presentation.theme.Paddings
import com.queentech.presentation.theme.SectionBg
import com.queentech.presentation.theme.TextPrimary
import com.queentech.presentation.theme.TextSecondary
import org.orbitmvi.orbit.compose.collectSideEffect
import java.text.NumberFormat
import java.util.Locale

// 탭 상태를 정의하는 Enum Class
enum class StatisticTab(val title: String) {
    COUNT("당첨 인원"),
    MONEY("당첨 금액")
}

// 회차, 1등, 2등, 3등, 4등, 5등의 가로 비율 (총합에 대한 비율로 자동 계산됨)
private val countColumnWeights = listOf(1.2f, 1.0f, 1.0f, 1.2f, 1.6f, 2.0f)
private val moneyColumnWeights = listOf(1.2f, 2.5f, 2.0f, 2.0f)

// 회차, 발급 수, 1등, 2등, 3등, 4등, 5등의 가로 비율
private val issuedStatsColumnWeights = listOf(1.0f, 1.3f, 0.9f, 0.9f, 0.9f, 1.0f, 1.0f)

@Composable
fun StatisticScreen(viewModel: StatisticViewModel = hiltViewModel()) {
    val state by viewModel.container.stateFlow.collectAsState()
    val context = LocalContext.current

    viewModel.collectSideEffect { sideEffect ->
        when (sideEffect) {
            is StatisticSideEffect.Toast -> {
                Toast.makeText(context, sideEffect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    StatisticContent(
        state = state,
        onRetry = viewModel::retryIssuedStats,
        onLoadMore = viewModel::loadMoreData
    )
}

@Composable
private fun StatisticContent(
    state: StatisticState,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    var selectedTab by remember { mutableStateOf(StatisticTab.COUNT) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark),
        contentPadding = PaddingValues(bottom = Paddings.xextra)
    ) {
        // 1. 발급 번호 당첨 통계 섹션 (최신 N개 회차만 표시, 새로고침 포함)
        item {
            IssuedStatsSection(
                modifier = Modifier
                    .padding(Paddings.xlarge, Paddings.xlarge, Paddings.xlarge, Paddings.medium),
                statsList = state.issuedStatsList,
                isLoading = state.isLoading,
                onRetry = onRetry,
            )
        }

        // 2. 동행복권 섹션 (헤더 + 탭 + 테이블을 하나의 카드로 묶음)
        // 2-1. 섹션 상단: 제목 + 부제 + 탭 + 테이블 헤더
        item {
            Column(
                modifier = Modifier
                    .padding(horizontal = Paddings.xlarge)
                    .padding(top = Paddings.medium)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(CardBg)
            ) {
                Text(
                    text = "동행복권 회차별 통계",
                    modifier = Modifier.padding(
                        start = Paddings.xlarge,
                        end = Paddings.xlarge,
                        top = Paddings.xlarge
                    ),
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(Paddings.medium))
                Text(
                    text = "회차별 등수 당첨 인원 및 금액을 확인하세요.",
                    modifier = Modifier.padding(horizontal = Paddings.xlarge),
                    color = TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(Paddings.xlarge))
                StatisticTabRow(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    modifier = Modifier.padding(horizontal = Paddings.xlarge)
                )
                Spacer(Modifier.height(Paddings.xlarge))
                if (selectedTab == StatisticTab.COUNT) {
                    StatisticCountTableHeader()
                } else {
                    StatisticMoneyTableHeader()
                }
            }
        }

        // 2-3. 테이블 데이터
        if (state.lottoList.isEmpty() && !state.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Paddings.xlarge)
                        .background(CardBg)
                        .padding(Paddings.xlarge),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "표시할 통계 데이터가 없어요.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            itemsIndexed(
                items = state.lottoList,
                key = { _, item -> item.roundInt }
            ) { index, data ->
                val isLastItem = index == state.lottoList.lastIndex

                if (selectedTab == StatisticTab.COUNT) {
                    StatisticCountTableRow(
                        modifier = Modifier.padding(horizontal = Paddings.xlarge),
                        data = data,
                        isEvenRow = index % 2 == 0,
                        isLastRow = isLastItem && !state.isPaginating,
                    )
                } else {
                    StatisticMoneyTableRow(
                        modifier = Modifier.padding(horizontal = Paddings.xlarge),
                        data = data,
                        isEvenRow = index % 2 == 0,
                        isLastRow = isLastItem && !state.isPaginating,
                    )
                }

                // 무한 스크롤 트리거
                if (isLastItem && !state.isLoading && !state.isPaginating) {
                    LaunchedEffect(index) {
                        onLoadMore()
                    }
                }
            }
        }

        // 2-4. 하단 페이징 스피너
        if (state.isPaginating) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Paddings.xlarge)
                        .background(CardBg)
                        .padding(Paddings.xlarge),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = AccentBlue,
                        strokeWidth = 2.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun StatisticTabRow(
    selectedTab: StatisticTab,
    onTabSelected: (StatisticTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(SectionBg)
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StatisticTab.entries.forEach { tab ->
            val isSelected = selectedTab == tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) SectionBg else Color.Transparent)
                    .clickable { onTabSelected(tab) }
                    .padding(vertical = Paddings.medium),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.title,
                    color = if (isSelected) TextPrimary else TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

// -------------------------------------------------------------------------
// 발급 번호 당첨 통계 섹션 (회차별 발급 수 및 등수별 당첨 개수)
// -------------------------------------------------------------------------
@Composable
private fun IssuedStatsSection(
    modifier: Modifier = Modifier,
    statsList: List<IssuedStatsRow>,
    isLoading: Boolean,
    onRetry: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Paddings.xlarge, end = Paddings.medium, top = Paddings.xlarge),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "어부로또 발급 번호 통계",
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = AccentBlue
                )
            }
        }
        Spacer(Modifier.height(Paddings.medium))
        Text(
            text = "최근 ${StatisticViewModel.ISSUED_STATS_SIZE}회차 동안 발급한 번호 중 실제 당첨된 개수예요.",
            modifier = Modifier.padding(horizontal = Paddings.xlarge),
            color = TextSecondary,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(Paddings.xlarge))
        IssuedStatsTableHeader()

        if (statsList.isEmpty() && !isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Paddings.xlarge),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "표시할 발급 통계 데이터가 없어요.",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                    TextButton(onClick = onRetry) {
                        Text("다시 시도")
                    }
                }
            }
        } else {
            statsList.forEachIndexed { index, row ->
                when (row) {
                    is IssuedStatsRow.Ready -> IssuedStatsTableRow(
                        data = row.stats,
                        isEvenRow = index % 2 == 0,
                    )
                    is IssuedStatsRow.Pending -> IssuedStatsPendingRow(
                        round = row.round,
                        isEvenRow = index % 2 == 0,
                    )
                }
            }
        }
    }
}

@Composable
private fun IssuedStatsTableHeader(modifier: Modifier = Modifier) {
    val headers = listOf("회차", "발급 수", "1등", "2등", "3등", "4등", "5등")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SectionBg)
            .padding(vertical = Paddings.large, horizontal = Paddings.medium),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        headers.forEachIndexed { index, title ->
            Text(
                text = title,
                modifier = Modifier.weight(issuedStatsColumnWeights[index]),
                textAlign = TextAlign.Center,
                color = if (index == 0) AccentBlue else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (index == 0) {
                Box(modifier = Modifier.width(1.dp).height(14.dp).background(DividerColor))
            }
        }
    }
}

@Composable
private fun IssuedStatsTableRow(
    modifier: Modifier = Modifier,
    data: GetLottoStats,
    isEvenRow: Boolean,
) {
    val rowBg = if (isEvenRow) CardBg else SectionBg
    // 부모 Column이 카드 전체를 RoundedCornerShape(16.dp)로 이미 clip하므로 행별 라운딩은 불필요
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .padding(vertical = Paddings.large, horizontal = Paddings.medium),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AutoSizeText(
                text = "${data.roundInt}",
                modifier = Modifier.weight(issuedStatsColumnWeights[0]),
                textAlign = TextAlign.Center,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(DividerColor))
            AutoSizeText(
                text = formatCount(data.combiCount),
                modifier = Modifier.weight(issuedStatsColumnWeights[1]),
                textAlign = TextAlign.Center,
                color = AccentBlue,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            AutoSizeText(
                text = formatCount(data.grade1),
                modifier = Modifier.weight(issuedStatsColumnWeights[2]),
                textAlign = TextAlign.Center,
                color = AccentGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            AutoSizeText(
                text = formatCount(data.grade2),
                modifier = Modifier.weight(issuedStatsColumnWeights[3]),
                textAlign = TextAlign.Center,
                color = AccentGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            AutoSizeText(
                text = formatCount(data.grade3),
                modifier = Modifier.weight(issuedStatsColumnWeights[4]),
                textAlign = TextAlign.Center,
                color = AccentRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            AutoSizeText(
                text = formatCount(data.grade4),
                modifier = Modifier.weight(issuedStatsColumnWeights[5]),
                textAlign = TextAlign.Center,
                color = TextSecondary,
                fontSize = 13.sp,
            )
            AutoSizeText(
                text = formatCount(data.grade5),
                modifier = Modifier.weight(issuedStatsColumnWeights[6]),
                textAlign = TextAlign.Center,
                color = TextSecondary,
                fontSize = 13.sp,
            )
        }
        HorizontalDivider(color = DividerColor, thickness = 0.5.dp)
    }
}

// 추첨은 끝났지만 발급 통계가 아직 서버에 올라오지 않은 회차 (서버 8404)
@Composable
private fun IssuedStatsPendingRow(
    modifier: Modifier = Modifier,
    round: Int,
    isEvenRow: Boolean,
) {
    val rowBg = if (isEvenRow) CardBg else SectionBg
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .padding(vertical = Paddings.large, horizontal = Paddings.medium),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AutoSizeText(
                text = "$round",
                modifier = Modifier.weight(issuedStatsColumnWeights[0]),
                textAlign = TextAlign.Center,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(DividerColor))
            Text(
                text = "집계 중",
                modifier = Modifier.weight(issuedStatsColumnWeights.drop(1).sum()),
                textAlign = TextAlign.Center,
                color = TextSecondary,
                fontSize = 13.sp,
            )
        }
        HorizontalDivider(color = DividerColor, thickness = 0.5.dp)
    }
}

// 금액을 "OO억 OO만" 형태로 포맷팅하는 유틸 함수
private fun formatMoney(amount: Long): String {
    if (amount == 0L) return "0"

    val uk = amount / 100_000_000
    val man = (amount % 100_000_000) / 10_000

    return buildString {
        if (uk > 0) append("${uk}억 ")
        if (man > 0) append("${man}만")
        if (uk == 0L && man == 0L) append("$amount")
    }.trim()
}

// -------------------------------------------------------------------------
// 당첨 [인원] 테이블 컴포넌트
// -------------------------------------------------------------------------
@Composable
private fun StatisticCountTableHeader(modifier: Modifier = Modifier) {
    val headers = listOf("회차", "1등", "2등", "3등", "4등", "5등")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SectionBg)
            .padding(vertical = Paddings.large, horizontal = Paddings.medium),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        headers.forEachIndexed { index, title ->
            Text(
                text = title,
                modifier = Modifier.weight(countColumnWeights[index]),
                textAlign = TextAlign.Center,
                color = if (index == 0) AccentBlue else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (index == 0) {
                Box(modifier = Modifier.width(1.dp).height(14.dp).background(DividerColor))
            }
        }
    }
}

private fun formatCount(count: Int): String =
    NumberFormat.getInstance(Locale.KOREA).format(count)

@Composable
private fun StatisticCountTableRow(
    modifier: Modifier = Modifier,
    data: GetLottoNumber,
    isEvenRow: Boolean,
    isLastRow: Boolean = false,
) {
    val rowBg = if (isEvenRow) CardBg else SectionBg
    val shape = if (isLastRow) RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp) else RoundedCornerShape(0.dp)
    Column(modifier = modifier.fillMaxWidth().clip(shape)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .padding(vertical = Paddings.large, horizontal = Paddings.medium),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${data.roundInt}",
                modifier = Modifier.weight(countColumnWeights[0]),
                textAlign = TextAlign.Center,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(DividerColor))
            Text(
                text = formatCount(data.firstCountInt),
                modifier = Modifier.weight(countColumnWeights[1]),
                textAlign = TextAlign.Center,
                color = AccentGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = formatCount(data.secondCountInt),
                modifier = Modifier.weight(countColumnWeights[2]),
                textAlign = TextAlign.Center,
                color = AccentGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = formatCount(data.thirdCountInt),
                modifier = Modifier.weight(countColumnWeights[3]),
                textAlign = TextAlign.Center,
                color = AccentRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = formatCount(data.fourthCountInt),
                modifier = Modifier.weight(countColumnWeights[4]),
                textAlign = TextAlign.Center,
                color = TextSecondary,
                fontSize = 13.sp,
            )
            Text(
                text = formatCount(data.fifthCountInt),
                modifier = Modifier.weight(countColumnWeights[5]),
                textAlign = TextAlign.Center,
                color = TextSecondary,
                fontSize = 13.sp,
            )
        }
        HorizontalDivider(color = DividerColor, thickness = 0.5.dp)
    }
}

// -------------------------------------------------------------------------
// 당첨 [금액] 테이블 컴포넌트
// -------------------------------------------------------------------------
@Composable
private fun StatisticMoneyTableHeader(modifier: Modifier = Modifier) {
    val headers = listOf("회차", "1등", "2등", "3등")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SectionBg)
            .padding(vertical = Paddings.large, horizontal = Paddings.medium),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        headers.forEachIndexed { index, title ->
            Text(
                text = title,
                modifier = Modifier.weight(moneyColumnWeights[index]),
                textAlign = TextAlign.Center,
                color = if (index == 0) AccentBlue else TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (index == 0) {
                Box(modifier = Modifier.width(1.dp).height(14.dp).background(DividerColor))
            }
        }
    }
}

@Composable
private fun StatisticMoneyTableRow(
    modifier: Modifier = Modifier,
    data: GetLottoNumber,
    isEvenRow: Boolean,
    isLastRow: Boolean = false,
) {
    val rowBg = if (isEvenRow) CardBg else SectionBg
    val shape = if (isLastRow) RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp) else RoundedCornerShape(0.dp)
    Column(modifier = modifier.fillMaxWidth().clip(shape)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .padding(vertical = Paddings.large, horizontal = Paddings.medium),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${data.roundInt}",
                modifier = Modifier.weight(moneyColumnWeights[0]),
                textAlign = TextAlign.Center,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Box(modifier = Modifier.width(1.dp).height(24.dp).background(DividerColor))

            Text(
                text = formatMoney(data.firstMoneyLong),
                modifier = Modifier.weight(moneyColumnWeights[1]),
                textAlign = TextAlign.Center,
                color = AccentGold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = formatMoney(data.secondMoneyLong),
                modifier = Modifier.weight(moneyColumnWeights[2]),
                textAlign = TextAlign.Center,
                color = AccentGreen,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = formatMoney(data.thirdMoneyLong),
                modifier = Modifier.weight(moneyColumnWeights[3]),
                textAlign = TextAlign.Center,
                color = AccentRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        HorizontalDivider(color = DividerColor, thickness = 0.5.dp)
    }
}

@Composable
@Preview
fun StatisticScreenPreview() {
    // Preview를 위한 Mock GetLottoNumber 생성 함수
    fun createMockLotto(round: String, first: String, second: String) = GetLottoNumber(
        firstCount = first, firstMoney = "0", secondCount = second, secondMoney = "0",
        thirdCount = "300", thirdMoney = "0", fourthCount = "1000", fourthMoney = "0",
        fifthCount = "50000", fifthMoney = "0", bonus = "0", num1 = "1", num2 = "2",
        num3 = "3", num4 = "4", num5 = "5", num6 = "6", pdate = "2026-02-07", round = round
    )

    FisherLottoTheme {
        Surface {
            StatisticContent(
                state = StatisticState(
                    lottoList = listOf(
                        createMockLotto("1161", "3", "50"),
                        createMockLotto("1160", "10", "32"),
                        createMockLotto("1159", "7", "28"),
                    ),
                    issuedStatsList = listOf(
                        IssuedStatsRow.Pending(round = 1162),
                        IssuedStatsRow.Ready(GetLottoStats(round = "1161", pdate = "2026-02-07", grade1 = 1, grade2 = 3, grade3 = 12, grade4 = 40, grade5 = 120, combiCount = 200)),
                        IssuedStatsRow.Ready(GetLottoStats(round = "1160", pdate = "2026-01-31", grade1 = 0, grade2 = 2, grade3 = 9, grade4 = 35, grade5 = 110, combiCount = 180)),
                        IssuedStatsRow.Ready(GetLottoStats(round = "1159", pdate = "2026-01-24", grade1 = 1, grade2 = 1, grade3 = 10, grade4 = 38, grade5 = 115, combiCount = 190)),
                    ),
                    isLoading = false
                ),
                onRetry = {},
                onLoadMore = {}
            )
        }
    }
}
