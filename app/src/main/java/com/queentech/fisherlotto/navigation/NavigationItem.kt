package com.queentech.fisherlotto.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LooksOne
import androidx.compose.ui.graphics.vector.ImageVector
import com.queentech.fisherlotto.navigation.RouteName.CAMERA
import com.queentech.fisherlotto.navigation.RouteName.ACCOUNT_RECOVERY
import com.queentech.fisherlotto.navigation.RouteName.EXPECT_NUMBER
import com.queentech.fisherlotto.navigation.RouteName.HOME
import com.queentech.fisherlotto.navigation.RouteName.LOGIN
import com.queentech.fisherlotto.navigation.RouteName.MY_PAGE
import com.queentech.fisherlotto.navigation.RouteName.SIGNUP
import com.queentech.fisherlotto.navigation.RouteName.STATISTIC

sealed class MainNav(
    override val route: String,
    val title: String,
    val icon: ImageVector
) : Destination {

    data object Camera : MainNav(CAMERA, "당첨 확인", Icons.Filled.CameraAlt)
    data object ExpectNumber : MainNav(EXPECT_NUMBER, "추천 번호", Icons.Filled.LooksOne)
    data object Home : MainNav(HOME, "홈", Icons.Filled.Home)
    data object Statistic : MainNav(STATISTIC, "통계", Icons.Filled.AutoGraph)
    data object MyPage : MainNav(MY_PAGE, "내 정보", Icons.Filled.AccountCircle)

    companion object {
        // Bottom-bar order. Lazy so the list is built after every tab object exists.
        val entries: List<MainNav> by lazy { listOf(Camera, ExpectNumber, Home, Statistic, MyPage) }

        fun isMainRoute(route: String?): Boolean = entries.any { it.route == route }
    }
}

object LoginNav : Destination {
    override val route: String = LOGIN
}

object SignUpNav : Destination {
    override val route: String = SIGNUP
}

object AccountRecoveryNav : Destination {
    override val route: String = ACCOUNT_RECOVERY
}

interface Destination {
    val route: String
}

object RouteName {
    const val ACCOUNT_RECOVERY = "AccountRecoveryScreen"
    const val LOGIN = "LoginScreen"
    const val SIGNUP = "SignUpScreen"
    const val CAMERA = "CameraScreen"
    const val HOME = "HomeScreen"
    const val STATISTIC = "StatisticScreen"
    const val MY_PAGE = "MyPageScreen"
    const val EXPECT_NUMBER = "ExpectNumberScreen"
}
