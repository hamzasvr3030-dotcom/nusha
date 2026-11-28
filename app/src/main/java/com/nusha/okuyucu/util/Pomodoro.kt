package com.nusha.okuyucu.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class PomoPhase { IDLE, WORK, BREAK }

data class PomoState(
    val phase: PomoPhase = PomoPhase.IDLE,
    val remainingMs: Long = 0,
    val totalMs: Long = 0,
    val running: Boolean = false,
    val completed: Int = 0,
)

/** Uygulama genelinde çalışan pomodoro zamanlayıcısı. */
class Pomodoro(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _state = MutableStateFlow(PomoState())
    val state: StateFlow<PomoState> = _state.asStateFlow()
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()
    private var job: Job? = null
    var workMin = 25
    var breakMin = 5

    fun startWork() {
        val ms = workMin * 60_000L
        _state.value = _state.value.copy(phase = PomoPhase.WORK, remainingMs = ms, totalMs = ms, running = true)
        tick()
    }

    fun startBreak() {
        val ms = breakMin * 60_000L
        _state.value = _state.value.copy(phase = PomoPhase.BREAK, remainingMs = ms, totalMs = ms, running = true)
        tick()
    }

    fun pause() { _state.value = _state.value.copy(running = false); job?.cancel() }
    fun resume() { if (_state.value.phase != PomoPhase.IDLE) { _state.value = _state.value.copy(running = true); tick() } }
    fun stop() { job?.cancel(); _state.value = PomoState(completed = _state.value.completed) }

    private fun tick() {
        job?.cancel()
        job = scope.launch {
            var last = System.currentTimeMillis()
            while (isActive) {
                delay(250)
                val now = System.currentTimeMillis()
                val s = _state.value
                if (!s.running) break
                val rem = s.remainingMs - (now - last)
                last = now
                if (rem <= 0) {
                    vibrate()
                    if (s.phase == PomoPhase.WORK) {
                        _state.value = s.copy(completed = s.completed + 1)
                        com.nusha.okuyucu.eco.Eco.logFocus(context, (s.totalMs / 60_000).toInt(), "Nüsha Pomodoro")
                        _events.tryEmit("Çalışma bitti! $breakMin dakika mola zamanı.")
                        startBreak()
                    } else {
                        _events.tryEmit("Mola bitti. Yeni bir çalışma turuna hazırsın.")
                        _state.value = PomoState(completed = s.completed)
                    }
                    break
                } else {
                    _state.value = s.copy(remainingMs = rem)
                }
            }
        }
    }

    private fun vibrate() {
        runCatching {
            val v = if (Build.VERSION.SDK_INT >= 31) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180), -1))
        }
    }
}

fun formatMs(ms: Long): String {
    val total = (ms + 999) / 1000
    return "%02d:%02d".format(total / 60, total % 60)
}
