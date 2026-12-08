package com.mishaaq.beaconsimulator

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var uuid: EditText
    private lateinit var major: EditText
    private lateinit var minor: EditText
    private lateinit var powerLabel: TextView
    private var powerIndex = 3
    private val levels = listOf(-21, -15, -7, 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("beacon", MODE_PRIVATE)
        powerIndex = prefs.getInt("power", 3).coerceIn(0, 3)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 36, 32, 24)
        }
        root.addView(TextView(this).apply { text = "iBeacon Simulator"; textSize = 26f })
        root.addView(TextView(this).apply { text = "Configure the identifier and transmission power."; textSize = 16f })
        uuid = field("UUID", prefs.getString("uuid", "FDA50693-A4E2-4FB1-AFCF-C6EB07647825")!!)
        major = field("Major (0–65535)", prefs.getInt("major", 1).toString())
        minor = field("Minor (0–65535)", prefs.getInt("minor", 1).toString())
        root.addView(uuid); root.addView(major); root.addView(minor)
        powerLabel = TextView(this).apply { textSize = 16f }
        root.addView(powerLabel)
        root.addView(SeekBar(this).apply {
            max = 3
            progress = powerIndex
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    powerIndex = progress
                    powerLabel.text = "Transmitter power: ${levels[powerIndex]} dBm (hardware setting)"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        })
        powerLabel.text = "Transmitter power: ${levels[powerIndex]} dBm (hardware setting)"
        root.addView(Button(this).apply {
            text = "Save and start broadcasting"
            setOnClickListener { saveAndStart() }
        })
        root.addView(Button(this).apply {
            text = "Stop broadcasting"
            setOnClickListener { stopService(Intent(this@MainActivity, BeaconService::class.java)) }
        })
        root.addView(TextView(this).apply {
            text = "Android requires a notification for continuous background broadcasting. It starts automatically after a phone restart; after force-stopping the app, launch it manually again."
            textSize = 14f
            setPadding(0, 20, 0, 0)
        })
        setContentView(root)
    }

    private fun field(label: String, value: String) = EditText(this).apply {
        hint = label
        setText(value)
        setSingleLine(true)
    }

    private fun saveAndStart() {
        val normalizedUuid = uuid.text.toString().trim()
        val majorValue = major.text.toString().toIntOrNull()
        val minorValue = minor.text.toString().toIntOrNull()
        if (!normalizedUuid.matches(Regex("(?i)^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$")) ||
            majorValue !in 0..65535 || minorValue !in 0..65535) {
            Toast.makeText(this, "Check the UUID, major, and minor values.", Toast.LENGTH_LONG).show()
            return
        }
        val manager = getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
        if (manager.adapter?.isEnabled != true) {
            Toast.makeText(this, "Turn on Bluetooth.", Toast.LENGTH_LONG).show(); return
        }
        if (Build.VERSION.SDK_INT >= 31 && checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_ADVERTISE), 10); return
        }
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 11); return
        }
        getSharedPreferences("beacon", MODE_PRIVATE).edit()
            .putString("uuid", normalizedUuid).putInt("major", majorValue!!).putInt("minor", minorValue!!)
            .putInt("power", powerIndex).putBoolean("enabled", true).apply()
        val intent = Intent(this, BeaconService::class.java)
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(intent) else startService(intent)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, results)
        if (results.isNotEmpty() && results.all { it == PackageManager.PERMISSION_GRANTED }) saveAndStart()
    }
}
