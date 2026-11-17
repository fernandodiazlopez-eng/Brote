package com.upgrade.fitness
import android.content.Intent
import android.webkit.WebView
import android.view.ViewGroup
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class HealthUiTest {
    private val inst get() = InstrumentationRegistry.getInstrumentation()
    private fun js(web: WebView, script: String): String {
        val done=CountDownLatch(1); var result=""
        inst.runOnMainSync { web.evaluateJavascript(script) { result=it;done.countDown() } }
        assertTrue(done.await(10,TimeUnit.SECONDS)); return result
    }
    @Test fun statsRendersSavedHealthAndSettingsOwnsConnection() {
        val activity = inst.startActivitySync(Intent(inst.targetContext,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
        var web: WebView?=null
        inst.runOnMainSync { web=((activity.findViewById<ViewGroup>(android.R.id.content)).getChildAt(0) as ViewGroup).getChildAt(0) as WebView }
        try {
            Thread.sleep(2000)
            val seed = """
                var d=new Date(); var iso=d.getFullYear()+'-'+String(d.getMonth()+1).padStart(2,'0')+'-'+String(d.getDate()).padStart(2,'0');
                var s=JSON.parse(localStorage.getItem('upgrade_app_state_v5')||'{}');
                s.hasSelectedInitialLanguage=true;s.hasCompletedTutorial=true;s.hasPromptedDevicePermissions=true;s.language='es';s.bugUnlockedAtIso=iso;s.hideBug=false;s.bugMusicMode='auto';s.healthMusicV2=true;s.muteBugBounceSound=true;
                s.daysByIso=s.daysByIso||{};s.daysByIso[iso]={plannedRoutineIds:[],completedWorkouts:[],steps:4321,health:{syncedAt:new Date().toISOString(),metrics:{'StepsRecord.COUNT_TOTAL':{value:4321,unit:'',label:'total',group:'Pasos'},'ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL':{value:345,unit:'kcal',label:'total',group:'Calorías activas'},'ExerciseSessionRecord.EXERCISE_DURATION_TOTAL':{value:42,unit:'min',label:'duración',group:'Entrenamiento'}}}};
                localStorage.setItem('upgrade_app_state_v5',JSON.stringify(s));
            """.trimIndent()
            inst.runOnMainSync {
                androidx.webkit.WebViewCompat.addDocumentStartJavaScript(web!!, seed, setOf("https://appassets.androidplatform.net"))
                web!!.reload()
            }
            Thread.sleep(2500)
            assertEquals("true",js(web!!,"!document.querySelector('[aria-label=\"Conexiones de salud\"]')"))
            js(web!!,"Array.from(document.querySelectorAll('button')).find(b=>b.textContent.trim()==='Estadísticas')?.click()")
            Thread.sleep(700)
            assertEquals("true",js(web!!,"!document.querySelector('[aria-label=\"Estadísticas de salud\"]')"))
            assertEquals("true",js(web!!,"!!document.querySelector('section[aria-label=\"Pasos semanales\"]')"))
            js(web!!,"document.querySelector('button[aria-label=\"Siguiente gráfica\"]')?.click()")
            Thread.sleep(300)
            assertEquals("true",js(web!!,"!!document.querySelector('section[aria-label=\"Actividad semanal\"]')"))
            assertEquals("true",js(web!!,"document.querySelector('section[aria-label=\"Actividad semanal\"]').textContent.includes('345 kcal')"))
            assertEquals("true",js(web!!,"document.querySelector('section[aria-label=\"Actividad semanal\"]').textContent.includes('42 min')"))
            assertEquals("true",js(web!!,"document.documentElement.scrollWidth <= innerWidth && document.body.clientWidth === innerWidth"))
            inst.runOnMainSync { assertFalse(web!!.isVerticalScrollBarEnabled);assertFalse(web!!.isHorizontalScrollBarEnabled) }
            val samples = ShortArray(44100) { i -> (kotlin.math.sin(i*2*Math.PI*440/44100)*500).toInt().toShort() }
            val track = android.media.AudioTrack(android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).build(),
                android.media.AudioFormat.Builder().setSampleRate(44100).setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT).setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO).build(),
                samples.size*2,android.media.AudioTrack.MODE_STATIC,android.media.AudioManager.AUDIO_SESSION_ID_GENERATE)
            try {
                track.write(samples,0,samples.size);track.setLoopPoints(0,samples.size,-1);track.play()
                Thread.sleep(2800)
                assertEquals("true",js(web!!,"!!document.querySelector('.animate-bug-music-dance')"))
                track.stop();Thread.sleep(1800)
                assertEquals("true",js(web!!,"!document.querySelector('.animate-bug-music-dance')"))
            } finally { track.release() }
            // Visual QA artifact from the actual WebView under test, with synthetic data only.
            inst.runOnMainSync {
                val bitmap=android.graphics.Bitmap.createBitmap(web!!.width,web!!.height,android.graphics.Bitmap.Config.ARGB_8888)
                web!!.draw(android.graphics.Canvas(bitmap))
                java.io.File(inst.targetContext.getExternalFilesDir(null),"compact-stats-test.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it) }
                bitmap.recycle()
            }
        } finally { inst.runOnMainSync { activity.finish() } }
    }
}
