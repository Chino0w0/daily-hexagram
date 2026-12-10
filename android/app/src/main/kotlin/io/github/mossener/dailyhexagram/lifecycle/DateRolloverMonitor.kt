package io.github.mossener.dailyhexagram.lifecycle

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate

/**
 * Monitors midnight boundaries, system date/time/timezone changes, and `ON_RESUME`
 * to trigger [onDateChanged] whenever the local calendar date changes.
 */
class DateRolloverMonitor(
    private val context: Context,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val onDateChanged: (LocalDate) -> Unit,
) : DefaultLifecycleObserver {

    private val appContext: Context = context.applicationContext
    private var receiverRegistered: Boolean = false
    private var timerJob: Job? = null
    private var activeScope: CoroutineScope? = null
    private var lastObservedDate: LocalDate = LocalDate.now(clock)

    private val systemTimeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == Intent.ACTION_DATE_CHANGED ||
                action == Intent.ACTION_TIME_CHANGED ||
                action == Intent.ACTION_TIMEZONE_CHANGED
            ) {
                checkNow()
                activeScope?.let(::scheduleMidnightTimer)
            }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        activeScope = owner.lifecycleScope
        registerReceiverIfNeeded()
        checkNow()
        scheduleMidnightTimer(owner.lifecycleScope)
    }

    override fun onResume(owner: LifecycleOwner) {
        activeScope = owner.lifecycleScope
        checkNow()
        if (timerJob?.isActive != true) {
            scheduleMidnightTimer(owner.lifecycleScope)
        }
    }

    override fun onStop(owner: LifecycleOwner) {
        timerJob?.cancel()
        timerJob = null
        unregisterReceiverIfNeeded()
        activeScope = null
    }

    fun checkNow() {
        val current = LocalDate.now(clock)
        if (current != lastObservedDate) {
            lastObservedDate = current
            onDateChanged(current)
        }
    }

    fun startIn(scope: CoroutineScope) {
        activeScope = scope
        registerReceiverIfNeeded()
        checkNow()
        scheduleMidnightTimer(scope)
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
        unregisterReceiverIfNeeded()
        activeScope = null
    }

    private fun scheduleMidnightTimer(scope: CoroutineScope) {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                val delayMs = RolloverStateReducer.millisUntilNextMidnight(clock)
                delay(delayMs)
                checkNow()
            }
        }
    }

    private fun registerReceiverIfNeeded() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            appContext,
            systemTimeReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        receiverRegistered = true
    }

    private fun unregisterReceiverIfNeeded() {
        if (!receiverRegistered) return
        runCatching { appContext.unregisterReceiver(systemTimeReceiver) }
        receiverRegistered = false
    }
}
