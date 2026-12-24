package com.bxv.breakerfinder

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var status: TextView
    private var player: MediaPlayer? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_POWER_CONNECTED -> startMusic()
                Intent.ACTION_POWER_DISCONNECTED -> stopMusic()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
        }
        val info = TextView(this).apply {
            text = "Keep this screen open. Loud music plays while the phone is charging and stops when unplugged."
            textSize = 16f
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            textSize = 20f
            gravity = Gravity.CENTER
            setPadding(0, pad, 0, pad)
        }
        val pick = Button(this).apply {
            text = "Choose song (default: alarm sound)"
            setOnClickListener {
                startActivityForResult(
                    Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "audio/*"
                    }, 1
                )
            }
        }
        val volume = Button(this).apply {
            text = "Volume"
            setOnClickListener {
                getSystemService(AudioManager::class.java).adjustStreamVolume(
                    AudioManager.STREAM_ALARM,
                    AudioManager.ADJUST_SAME,
                    AudioManager.FLAG_SHOW_UI
                )
            }
        }
        root.addView(info)
        root.addView(status)
        root.addView(volume)
        root.addView(pick)
        setContentView(root)
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        if (plugged != 0) startMusic() else stopMusic()
    }

    override fun onStop() {
        try { unregisterReceiver(receiver) } catch (_: Exception) {}
        stopMusic()
        super.onStop()
    }

    private fun startMusic() {
        if (player?.isPlaying == true) return
        val saved = getSharedPreferences("prefs", MODE_PRIVATE).getString("song", null)
        val uri: Uri = saved?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        try {
            player?.release()
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(this@MainActivity, uri)
                isLooping = true
                setVolume(1f, 1f)
                prepare()
                start()
            }
            status.text = "Charging: playing"
        } catch (e: Exception) {
            e.printStackTrace()
            getSharedPreferences("prefs", MODE_PRIVATE).edit().remove("song").apply()
            status.text = "Could not play: " + e.message
        }
    }

    private fun stopMusic() {
        player?.run {
            try { stop() } catch (_: Exception) {}
            release()
        }
        player = null
        status.text = "Not charging: stopped"
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (requestCode == 1 && resultCode == RESULT_OK) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            getSharedPreferences("prefs", MODE_PRIVATE).edit().putString("song", uri.toString()).apply()
        }
    }
}
