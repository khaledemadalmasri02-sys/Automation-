package com.botforge.runner

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("botforge", MODE_PRIVATE)
        val apiBase = findViewById<EditText>(R.id.apiBase)
        val botId = findViewById<EditText>(R.id.botId)
        val status = findViewById<TextView>(R.id.status)

        apiBase.setText(prefs.getString("apiBase", BuildConfig.DEFAULT_API_BASE))
        botId.setText(prefs.getString("botId", ""))

        findViewById<Button>(R.id.saveBtn).setOnClickListener {
            prefs.edit()
                .putString("apiBase", apiBase.text.toString().trim())
                .putString("botId", botId.text.toString().trim())
                .apply()
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.openSettings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }

        status.text = if (BotForgeAccessibilityService.isRunning)
            "Accessibility service: RUNNING" else "Accessibility service: NOT enabled"
    }
}
