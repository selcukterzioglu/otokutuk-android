package com.otokutuk.app

import android.graphics.Color
import android.os.Bundle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.otokutuk.app.ui.TermsScreen
import com.otokutuk.app.ui.acceptTerms
import com.otokutuk.app.ui.termsAccepted
import com.otokutuk.app.notify.Reminders
import com.otokutuk.app.ui.AppRoot
import com.otokutuk.app.ui.AppViewModel
import com.otokutuk.app.ui.OtoTheme
import com.otokutuk.app.ui.paletteOf
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val model: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var accepted by remember { mutableStateOf(termsAccepted()) }
            val palette = paletteOf(model.state.theme, isSystemInDarkTheme())
            LaunchedEffect(palette.dark) {
                val style = if (palette.dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(style, style)
            }
            LaunchedEffect(model.state.prefs.notifications, accepted) {
                if (accepted) Reminders.schedule(this@MainActivity, model.state.prefs.notifications)
            }
            OtoTheme(palette) {
                if (accepted) AppRoot(model)
                else TermsScreen(onAccept = { acceptTerms(); accepted = true }, onDecline = { finish() })
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.today = LocalDate.now()
        model.purgeTrash()
    }
}
