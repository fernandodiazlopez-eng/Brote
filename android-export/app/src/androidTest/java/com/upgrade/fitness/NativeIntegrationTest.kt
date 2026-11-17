package com.upgrade.fitness

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.upgrade.fitness.service.TimerForegroundService
import com.upgrade.fitness.audio.AudioRouter
import com.upgrade.fitness.health.HealthConnectManager
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class NativeIntegrationTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext
    private fun waitUntil(check: () -> Boolean) {
        val end = System.currentTimeMillis() + 10000
        while (!check() && System.currentTimeMillis() < end) Thread.sleep(100)
        assertTrue("Native state did not settle", check())
    }
    @org.junit.After fun stopAnyTestTimer() {
        if (TimerForegroundService.isRunning) {
            context.startService(Intent(context, TimerForegroundService::class.java)
                .setAction(TimerForegroundService.ACTION_STOP_TIMER))
            waitUntil { !TimerForegroundService.isRunning }
        }
    }
    @Test fun healthWithoutPermissionDoesNotClaimAccess() = kotlinx.coroutines.runBlocking {
        val manager = HealthConnectManager(context)
        if (!manager.hasAllPermissions()) {
            val summary = manager.getTodayHealthSummary()
            assertFalse(summary.hasPermissions)
            assertEquals(0L, summary.stepsToday)
        }
    }
    @Test fun replacingCountdownCancelsEarlierDeadline() {
        fun start(seconds: Long) = context.startForegroundService(Intent(context, TimerForegroundService::class.java)
            .setAction(TimerForegroundService.ACTION_START_TIMER)
            .putExtra(TimerForegroundService.EXTRA_DURATION_SECONDS, seconds))
        start(2L); waitUntil { TimerForegroundService.isRunning }
        start(6L)
        Thread.sleep(2600)
        assertTrue(TimerForegroundService.isRunning)
        assertFalse(TimerForegroundService.isRinging)
    }
    @Test fun packagedAppLoadsAndExposesBridge() {
        val activity = instrumentation.startActivitySync(Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
        Thread.sleep(3000)
        val done = CountDownLatch(1)
        var result = ""
        instrumentation.runOnMainSync {
            val root = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
            val frame = root.getChildAt(0) as android.view.ViewGroup
            val web = frame.getChildAt(0) as android.webkit.WebView
            web.evaluateJavascript("JSON.stringify({ready:document.getElementById('root').children.length>0,bridge:typeof AndroidBridge.startTimer==='function',health:typeof AndroidBridge.getHealthSummary==='function'})") {
                result = it; done.countDown()
            }
        }
        assertTrue(done.await(10, TimeUnit.SECONDS))
        val payload = org.json.JSONObject(org.json.JSONTokener(result).nextValue() as String)
        assertTrue(payload.getBoolean("ready"))
        assertTrue(payload.getBoolean("bridge"))
        assertTrue(payload.getBoolean("health"))
        instrumentation.runOnMainSync {
            val root = activity.findViewById<android.view.ViewGroup>(android.R.id.content)
            val web = (root.getChildAt(0) as android.view.ViewGroup).getChildAt(0) as android.webkit.WebView
            web.evaluateJavascript("AndroidBridge.startTimer(2, 'Bridge integration test')", null)
        }
        waitUntil { TimerForegroundService.isRunning }
        waitUntil { TimerForegroundService.isRinging }
        instrumentation.runOnMainSync { activity.finish() }
    }
    @Test fun countdownFinishesOnceAndStops() {
        val intent = Intent(context, TimerForegroundService::class.java)
            .setAction(TimerForegroundService.ACTION_START_TIMER)
            .putExtra(TimerForegroundService.EXTRA_DURATION_SECONDS, 2L)
        context.startForegroundService(intent)
        waitUntil { TimerForegroundService.isRunning }
        assertFalse(TimerForegroundService.isRinging)
        waitUntil { TimerForegroundService.isRinging }
        context.startService(Intent(context, TimerForegroundService::class.java)
            .setAction(TimerForegroundService.ACTION_STOP_TIMER))
        waitUntil { !TimerForegroundService.isRunning }
        assertFalse(TimerForegroundService.isRinging)
    }
    @Test fun cancelPreventsAlarm() {
        context.startForegroundService(Intent(context, TimerForegroundService::class.java)
            .setAction(TimerForegroundService.ACTION_START_TIMER)
            .putExtra(TimerForegroundService.EXTRA_DURATION_SECONDS, 2L))
        waitUntil { TimerForegroundService.isRunning }
        context.startService(Intent(context, TimerForegroundService::class.java)
            .setAction(TimerForegroundService.ACTION_STOP_TIMER))
        waitUntil { !TimerForegroundService.isRunning }
        Thread.sleep(2500)
        assertFalse(TimerForegroundService.isRinging)
    }
}
