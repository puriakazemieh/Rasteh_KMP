package com.kazemieh.rasteh

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.kazemieh.common.PaymentEventBus
import com.kazemieh.common.PaymentResult

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        setContent {
            App { lightBackground ->
                bars.isAppearanceLightStatusBars = lightBackground
                bars.isAppearanceLightNavigationBars = lightBackground
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent?.data?.let { uri ->
            if (uri.scheme == "myapp" && uri.host == "payment-result") {
                val status = uri.getQueryParameter("status") ?: "failed"
                val orderId = uri.getQueryParameter("orderId")
                PaymentEventBus.publish(PaymentResult(status, orderId))
            }
        }
    }
}

