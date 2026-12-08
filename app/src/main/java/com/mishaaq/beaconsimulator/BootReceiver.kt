package com.mishaaq.beaconsimulator

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val enabled = context.getSharedPreferences("beacon", Context.MODE_PRIVATE).getBoolean("enabled", false)
        if (!enabled) return
        val service = Intent(context, BeaconService::class.java)
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(service) else context.startService(service)
    }
}

class StopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.getSharedPreferences("beacon", Context.MODE_PRIVATE).edit().putBoolean("enabled", false).apply()
        context.stopService(Intent(context, BeaconService::class.java))
    }
}
