package es.jlrn.miradio.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import es.jlrn.miradio.MainActivity

class DespertadorReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val launch = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("DISPARAR_DESPERTADOR", true)
        }
        context.startActivity(launch)
    }
}