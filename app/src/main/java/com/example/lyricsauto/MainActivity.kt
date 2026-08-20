package com.example.lyricsauto

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 96, 48, 48)
        }

        layout.addView(TextView(this).apply {
            text = "LyricsAuto\n\n" +
                "1. Grant notification access below so this app can see what track " +
                "is currently playing.\n\n" +
                "2. Plug into Android Auto (or connect wirelessly) — LyricsAuto will " +
                "appear in the media app list.\n\n" +
                "3. If it doesn't show up, enable Developer Mode in Android Auto's " +
                "settings (tap the version number several times) so unpublished apps " +
                "are visible."
            textSize = 15f
        })

        layout.addView(Button(this).apply {
            text = "Open Notification Access Settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        })

        setContentView(layout)
    }
}
