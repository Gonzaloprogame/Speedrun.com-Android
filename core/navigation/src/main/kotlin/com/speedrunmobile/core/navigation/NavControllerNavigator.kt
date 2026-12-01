package com.speedrunmobile.core.navigation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.navigation.NavHostController

class NavControllerNavigator(
    private val navController: NavHostController,
    private val context: Context,
) : AppNavigator {
    override fun navigate(route: Any) {
        navController.navigate(route) { launchSingleTop = true }
    }

    override fun back() {
        navController.popBackStack()
    }

    override fun openExternal(url: String) {
        val uri = runCatching { Uri.parse(url.trim()) }.getOrNull() ?: return
        // Only web links are opened; never file://, intent:// or custom schemes from API data.
        if (uri.scheme != "https" && uri.scheme != "http") return
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            // No browser installed; nothing to do.
        }
    }
}
