package com.pedro.cinelive

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.pedro.cinelive.ui.screens.live.LivePlayerScreen
import com.pedro.cinelive.ui.screens.live.LiveViewModel
import com.pedro.cinelive.ui.theme.CineLiveTheme
import com.pedro.cinelive.util.AppLog

class MainActivity : ComponentActivity() {

    private val liveViewModel: LiveViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mantém a tela da TV sempre ligada durante a transmissão ao vivo
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Oculta barras de sistema para modo imersivo 100% em tela cheia na TV
        window.decorView.systemUiVisibility = (
            android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
            or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        )

        intent?.getStringExtra("channel_id")?.let { id ->
            AppLog.d("MainActivity", "onCreate extra channel_id: $id")
            if (id.isNotBlank()) liveViewModel.tuneChannelById(id)
        }

        val simulateNoFeatures = if (BuildConfig.DEBUG) {
            intent?.getBooleanExtra("simulate_no_features", false) ?: false
        } else false

        setContent {
            CineLiveTheme {
                LivePlayerScreen(
                    viewModel = liveViewModel,
                    onExitApp = {
                        AppLog.d("MainActivity", "[onExitApp] Calling finishAndRemoveTask()")
                        finishAndRemoveTask()
                    },
                    simulateNoFeatures = simulateNoFeatures
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val id = intent.getStringExtra("channel_id")
        AppLog.d("MainActivity", "onNewIntent extra channel_id: $id")
        id?.let {
            if (it.isNotBlank()) liveViewModel.tuneChannelById(it)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_MENU) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                when {
                    liveViewModel.isCatalogGridOpen.value -> liveViewModel.closeCatalogGrid()
                    liveViewModel.isDrawerOpen.value -> liveViewModel.closeDrawer()
                    else -> liveViewModel.openDrawer()
                }
            }
            // Consome ACTION_DOWN e ACTION_UP antes do Compose/TCL_IME para evitar vazamento e crash de foco
            return true
        }
        return try {
            super.dispatchKeyEvent(event)
        } catch (e: IllegalStateException) {
            if (e.message?.contains("active focus target", ignoreCase = true) == true) {
                AppLog.w("MainActivity", "KeyEvent ${event.keyCode} ignorado durante transição sem foco ativo", e, debugOnly = true)
                true
            } else {
                throw e
            }
        }
    }

    override fun onStop() {
        super.onStop()
        liveViewModel.currentChannel.value?.let { channel ->
            com.pedro.cinelive.data.local.ChannelPreferences.saveLastChannelId(channel.id)
        }
    }
}
