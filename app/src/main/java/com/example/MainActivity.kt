package com.example

import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.engine.configureAppCheck
import com.example.ui.AetherBrowserApp

class MainActivity : ComponentActivity() {

    private val incomingUrlState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch Intent BEFORE any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        incomingUrlState.value = extractUrl(intent)

        setContent {
            AetherBrowserApp(
                initialUrl = incomingUrlState.value,
                onEnterPip = ::enterAetherPip,
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val url = extractUrl(intent)
        if (!url.isNullOrBlank()) {
            incomingUrlState.value = url
        }
    }

    private fun extractUrl(intent: Intent?): String? {
        return if (intent?.action == Intent.ACTION_VIEW) {
            intent.dataString
        } else {
            null
        }
    }

    private fun enterAetherPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            }
        }
    }
}
