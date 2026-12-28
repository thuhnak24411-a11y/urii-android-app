package com.urii.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.urii.app.core.designsystem.UriiTheme
import com.urii.app.core.navigation.UriiNavHost
import com.urii.app.feature.auth.MobileOAuthBus
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleOAuthDeepLink(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            UriiTheme {
                UriiNavHost()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthDeepLink(intent)
    }

    private fun handleOAuthDeepLink(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme != "urii" || data.host != "oauth") return
        val provider = data.getQueryParameter("provider").orEmpty()
        val ticket = data.getQueryParameter("ticket").orEmpty()
        if (ticket.isNotBlank()) {
            MobileOAuthBus.emit(provider = provider, ticket = ticket)
            // Prevent re-handling the same deep link after configuration change
            intent.data = null
        }
    }
}
