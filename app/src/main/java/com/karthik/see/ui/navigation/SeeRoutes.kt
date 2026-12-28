package com.karthik.see.ui.navigation

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.karthik.see.R

sealed class SeeRoute(val route: String) {
    data object Home : SeeRoute("home")
    data object Discover : SeeRoute("discover")
    data object History : SeeRoute("history")
    data object Settings : SeeRoute("settings")

    data object Camera : SeeRoute("camera?category={category}") {
        fun create(categoryId: String = "everyday"): String = "camera?category=$categoryId"
    }

    data object Analysis : SeeRoute("analysis?imageUri={imageUri}&category={category}&historyId={historyId}&autoOcr={autoOcr}") {
        fun createFromImage(
            imageUri: String,
            categoryId: String = "everyday",
            autoOcr: Boolean = false
        ): String {
            val encoded = Uri.encode(imageUri)
            return "analysis?imageUri=$encoded&category=$categoryId&historyId=-1&autoOcr=$autoOcr"
        }

        fun createFromHistory(historyId: Long): String {
            return "analysis?imageUri=&category=everyday&historyId=$historyId&autoOcr=false"
        }
    }
}

enum class BottomNavTab(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(SeeRoute.Home.route, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    DISCOVER(SeeRoute.Discover.route, R.string.nav_discover, Icons.Rounded.Explore, Icons.Outlined.Explore),
    HISTORY(SeeRoute.History.route, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History),
    SETTINGS(SeeRoute.Settings.route, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings)
}
