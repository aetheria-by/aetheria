package dev.aetheria.ui.components

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import dev.aetheria.data.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Red night mode: tints the whole screen red to preserve night vision.
 *
 * The flag is persisted in [Prefs.redNight]; this object mirrors it in memory so the
 * overlay recomposes when the switch in the appearance screen is toggled.
 * Call [RedNightOverlay] at the root of the app (it takes no arguments and reads its
 * own state).
 */
object RedNightState {
    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    fun refresh(context: Context) {
        _enabled.value = Prefs(context).redNight
    }

    fun set(context: Context, value: Boolean) {
        // Durante o apagão o vermelho é forçado: desligá-lo aqui
        // dessincronizava os dois (apagão "ativo" sem vermelho, e ao
        // sair repunha-se o estado anterior por cima). O interruptor
        // volta a mandar quando o apagão termina.
        if (dev.aetheria.data.Blackout.isActive(context)) {
            _enabled.value = true
            return
        }
        Prefs(context).redNight = value
        _enabled.value = value
    }

    /** Só o apagão: entra/sai do vermelho forçado. */
    fun setFromBlackout(context: Context, value: Boolean) {
        Prefs(context).redNight = value
        _enabled.value = value
    }
}

@Composable
fun RedNightOverlay() {
    val context = LocalContext.current
    val enabled by RedNightState.enabled.collectAsState()
    LaunchedEffect(Unit) { RedNightState.refresh(context) }
    if (!enabled) return
    // Low-opacity red over everything. No pointer-input modifier is attached on
    // purpose: the box draws on top but never consumes touches, so taps pass
    // through to the UI below.
    Box(Modifier.fillMaxSize().background(Color.Red.copy(alpha = 0.12f)))
}
