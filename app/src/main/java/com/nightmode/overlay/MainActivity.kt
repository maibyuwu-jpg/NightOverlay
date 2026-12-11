package com.nightmode.overlay

import android.app.Activity
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var prefs: SharedPreferences
    private lateinit var toggle: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        }

        val pad = dp(20)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            gravity = Gravity.CENTER_HORIZONTAL
        }

        root.addView(TextView(this).apply {
            text = "Night Overlay"
            textSize = 26f
        })

        toggle = Button(this).apply {
            textSize = 18f
            setOnClickListener { onToggle() }
        }
        root.addView(toggle, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(64)
        ).apply { topMargin = dp(24) })

        val strengthLabel = TextView(this).apply { textSize = 16f }
        root.addView(strengthLabel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(28) })

        val seek = SeekBar(this).apply {
            max = 75
            progress = prefs.getInt(KEY_STRENGTH, 45) - 5
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, value: Int, fromUser: Boolean) {
                    val strength = value + 5
                    strengthLabel.text = "Сила затемнения: $strength%"
                    if (fromUser) prefs.edit().putInt(KEY_STRENGTH, strength).apply()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        strengthLabel.text = "Сила затемнения: ${seek.progress + 5}%"
        root.addView(seek)

        root.addView(TextView(this).apply {
            text = "Цвет"
            textSize = 16f
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(24) })

        val colors = listOf(
            "Ночь" to "#0A1A5C",
            "Фиолет" to "#2A1068",
            "Бирюза" to "#05303A",
            "Тёмный" to "#000000"
        )
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for ((name, hex) in colors) {
            val b = Button(this).apply {
                text = name
                setBackgroundColor(Color.parseColor(hex))
                setTextColor(Color.WHITE)
                setOnClickListener { prefs.edit().putInt(KEY_COLOR, Color.parseColor(hex)).apply() }
            }
            row.addView(b, LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                marginEnd = dp(6)
            })
        }
        root.addView(row)

        root.addView(TextView(this).apply {
            text = "Оверлей не трогает игру и не реагирует на касания: он просто тонирует экран."
            textSize = 13f
            alpha = 0.7f
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(28) })

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        refreshButton()
    }

    private fun onToggle() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Разреши «Поверх других окон» для Night Overlay и вернись",
                Toast.LENGTH_LONG
            ).show()
            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
            return
        }
        val enabled = prefs.getBoolean(KEY_ENABLED, false)
        val svc = Intent(this, OverlayService::class.java)
        if (enabled) {
            stopService(svc)
            prefs.edit().putBoolean(KEY_ENABLED, false).apply()
        } else {
            startForegroundService(svc)
            prefs.edit().putBoolean(KEY_ENABLED, true).apply()
        }
        refreshButton()
    }

    private fun refreshButton() {
        toggle.text = if (prefs.getBoolean(KEY_ENABLED, false)) "Выключить ночь" else "Включить ночь"
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    companion object {
        const val PREFS = "night"
        const val KEY_ENABLED = "enabled"
        const val KEY_STRENGTH = "strength"
        const val KEY_COLOR = "color"
    }
}
