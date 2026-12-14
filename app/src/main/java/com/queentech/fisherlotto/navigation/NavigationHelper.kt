package com.queentech.fisherlotto.navigation

import androidx.navigation.NavHostController

object NavigationHelper {
    fun navigate(
        controller: NavHostController,
        routeName: String,
        backStackRouteName: String? = null,
    ) {
        controller.navigate(routeName) {
            if (backStackRouteName != null) {
                popUpTo(backStackRouteName) {
                    saveState = true
                }
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // 로그인·계정 복구 성공: 로그인 화면을 back stack에서 지우고 홈으로 이동
    fun navigateToHomeClearingLogin(controller: NavHostController) {
        controller.navigate(MainNav.Home.route) {
            popUpTo(LoginNav.route) { inclusive = true }
            launchSingleTop = true
        }
    }

    // 로그아웃 전용: back stack 비우고 로그인만 남김
    fun navigateToLoginAfterLogout(controller: NavHostController, loginRoute: String) {
        // 바텀 네비게이션의 saveState로 저장된 이전 탭 상태(ViewModel 포함) 제거
        MainNav.entries.forEach { tab ->
            controller.clearBackStack(tab.route)
        }

        controller.navigate(loginRoute) {
            // 그래프 루트까지 싹 지움
            popUpTo(controller.graph.startDestinationId) {
                inclusive = true    // startDestination까지 포함해서 제거
            }
            launchSingleTop = true
            restoreState = false    // 이전 상태 복원 X
        }
    }
}