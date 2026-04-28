package com.example.appbanco_s7.navigation

sealed class Screen(val route: String) {
    object Login     : Screen("login")
    object Dashboard : Screen("dashboard/{token}/{email}") {
        fun createRoute(token: String, email: String) =
            "dashboard/$token/$email"
    }
}