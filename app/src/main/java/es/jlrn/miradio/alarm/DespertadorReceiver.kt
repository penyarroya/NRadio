package es.jlrn.miradio.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import es.jlrn.miradio.MainActivity
import es.jlrn.miradio.core.audio.service.RadioPlaybackService

class DespertadorReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val svcIntent = Intent(context, RadioPlaybackService::class.java).apply {
            action = "ACTION_DESPERTADOR_PLAY"
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(svcIntent)
            } else {
                context.startService(svcIntent)
            }
        }
        val launch = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("DISPARAR_DESPERTADOR", true)
        }
        runCatching { context.startActivity(launch) }
    }
}