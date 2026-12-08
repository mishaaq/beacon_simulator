package com.mishaaq.beaconsimulator

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.ParcelUuid
import java.nio.ByteBuffer
import java.util.UUID

class BeaconService : Service() {
    private var callback: AdvertiseCallback? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, notification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = getSharedPreferences("beacon", MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false)) { stopSelf(); return START_NOT_STICKY }
        val adapter = (getSystemService(BLUETOOTH_SERVICE) as BluetoothManager).adapter
        val advertiser = adapter?.bluetoothLeAdvertiser
        if (adapter?.isEnabled != true || advertiser == null) { stopSelf(); return START_NOT_STICKY }
        callback?.let { advertiser.stopAdvertising(it) }
        val id = runCatching { UUID.fromString(prefs.getString("uuid", "")!!) }.getOrNull()
            ?: run { stopSelf(); return START_NOT_STICKY }
        val uuidBytes = ByteBuffer.allocate(16).putLong(id.mostSignificantBits).putLong(id.leastSignificantBits).array()
        val major = prefs.getInt("major", 1)
        val minor = prefs.getInt("minor", 1)
        val tx = listOf(-21, -15, -7, 1)[prefs.getInt("power", 3).coerceIn(0, 3)]
        val beacon = ByteBuffer.allocate(23).put(0x02).put(0x15).put(uuidBytes)
            .putShort(major.toShort()).putShort(minor.toShort()).put(tx.toByte()).array()
        val data = AdvertiseData.Builder().addManufacturerData(0x004C, beacon).setIncludeDeviceName(false).build()
        val settings = AdvertiseSettings.Builder().setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(when (tx) { -21 -> AdvertiseSettings.ADVERTISE_TX_POWER_ULTRA_LOW; -15 -> AdvertiseSettings.ADVERTISE_TX_POWER_LOW; -7 -> AdvertiseSettings.ADVERTISE_TX_POWER_MEDIUM; else -> AdvertiseSettings.ADVERTISE_TX_POWER_HIGH })
            .setConnectable(false).build()
        callback = object : AdvertiseCallback() {
            override fun onStartFailure(errorCode: Int) { stopSelf() }
        }
        advertiser.startAdvertising(settings, data, callback)
        return START_STICKY
    }

    override fun onDestroy() {
        val adapter = (getSystemService(BLUETOOTH_SERVICE) as BluetoothManager).adapter
        callback?.let { adapter?.bluetoothLeAdvertiser?.stopAdvertising(it) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Beacon broadcasting", NotificationManager.IMPORTANCE_LOW)
            channel.description = "Notification for active BLE broadcasting"
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun notification(): Notification {
        val stop = Intent(this, StopReceiver::class.java)
        val pending = PendingIntent.getBroadcast(this, 1, stop, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL_ID) else Notification.Builder(this)
        return builder.setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle("Beacon Simulator")
            .setContentText("iBeacon broadcasting is active")
            .setOngoing(true).addAction(android.R.drawable.ic_media_pause, "Stop", pending).build()
    }

    companion object { const val CHANNEL_ID = "beacon_active"; private const val NOTIFICATION_ID = 41 }
}
