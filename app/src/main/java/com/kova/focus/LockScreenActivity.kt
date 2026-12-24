package com.kova.focus

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class LockScreenActivity : AppCompatActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var countdown: TextView
    private lateinit var status: TextView
    private lateinit var shortcutsGrid: GridLayout
    private lateinit var internetPauseContainer: LinearLayout
    private lateinit var internetPauseNotice: TextView
    private lateinit var resumeInternetButton: com.google.android.material.button.MaterialButton

    private val ticker = object : Runnable {
        override fun run() {
            updateCountdown()
            if (Prefs.isSessionActive(this@LockScreenActivity)) {
                handler.postDelayed(this, 1000L)
            } else {
                status.text = "Session complete"
                countdown.text = "00:00:00"
                endButtonEnabled(false)
                if (::internetPauseContainer.isInitialized) refreshInternetPauseUi()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Prefs.isSessionActive(this)) {
            finish()
            return
        }
        render()
        handler.post(ticker)
    }

    override fun onResume() {
        super.onResume()
        if (::internetPauseContainer.isInitialized) refreshInternetPauseUi()
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        super.onDestroy()
    }

    private fun render() {
        val (scroll, content) = KovaUi.scrollPage(this)
        KovaUi.addText(content, KovaUi.label(this, "FOCUS SESSION"), 10)
        KovaUi.addText(content, KovaUi.title(this, "Stay with one thing.", 26f), 6)
        status = KovaUi.body(this, "Your timer is running. You can end it whenever you choose.", 14f)
        KovaUi.addText(content, status, 28)

        countdown = TextView(this).apply {
            text = "00:00:00"
            textSize = 49f
            setTextColor(KovaUi.TEXT)
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            gravity = Gravity.CENTER
            letterSpacing = 0.02f
        }
        content.addView(countdown, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, KovaUi.dp(this, 105)
        ))

        val end = KovaUi.secondaryButton(this, "End Session")
        end.tag = "end_session_button"
        KovaUi.addButton(content, end, 15)
        end.setOnClickListener { confirmEndSession() }

        internetPauseContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        internetPauseNotice = KovaUi.body(this, "Internet Pause is active. You can restore connectivity without ending your focus timer.", 12f)
        KovaUi.addText(internetPauseContainer, internetPauseNotice, 6)
        resumeInternetButton = KovaUi.secondaryButton(this, "Resume Internet")
        KovaUi.addButton(internetPauseContainer, resumeInternetButton, 8)
        resumeInternetButton.setOnClickListener {
            KovaVpnService.requestStop(this)
            Prefs.setInternetPauseEnabled(this, false)
            refreshInternetPauseUi()
        }
        content.addView(internetPauseContainer, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        refreshInternetPauseUi()

        KovaUi.addGap(this, content, 30)
        KovaUi.addText(content, KovaUi.title(this, "Your shortcuts", 18f), 5)
        KovaUi.addText(content, KovaUi.body(this, "These are quick links only. You can still use the rest of Android normally.", 12f), 12)

        shortcutsGrid = GridLayout(this).apply {
            columnCount = 3
            useDefaultMargins = false
        }
        content.addView(shortcutsGrid, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ))
        populateShortcuts()
        setContentView(scroll)
    }

    private fun refreshInternetPauseUi() {
        val active = Prefs.isInternetPauseEnabled(this) && Prefs.isSessionActive(this)
        internetPauseContainer.visibility = if (active) android.view.View.VISIBLE else android.view.View.GONE
        resumeInternetButton.isEnabled = active
        resumeInternetButton.alpha = if (active) 1f else 0.5f
    }

    private fun populateShortcuts() {
        shortcutsGrid.removeAllViews()
        val selected = Prefs.allowedApps(this)
        val apps = AppCatalog.launchableApps(this).filter { it.packageName in selected }
        if (apps.isEmpty()) {
            KovaUi.addTextInGrid(this, shortcutsGrid, "No shortcuts selected")
            return
        }
        apps.forEach { app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(KovaUi.dp(this@LockScreenActivity, 6), KovaUi.dp(this@LockScreenActivity, 12), KovaUi.dp(this@LockScreenActivity, 6), KovaUi.dp(this@LockScreenActivity, 12))
                isClickable = true
                isFocusable = true
                setOnClickListener { AppCatalog.launch(this@LockScreenActivity, app.packageName) }
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(KovaUi.CARD)
                    cornerRadius = KovaUi.dp(this@LockScreenActivity, 14).toFloat()
                    setStroke(KovaUi.dp(this@LockScreenActivity, 1), KovaUi.BORDER)
                }
            }
            val icon = ImageView(this).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            tile.addView(icon, LinearLayout.LayoutParams(KovaUi.dp(this, 42), KovaUi.dp(this, 42)))
            val name = TextView(this).apply {
                text = app.label
                textSize = 12f
                setTextColor(KovaUi.TEXT)
                gravity = Gravity.CENTER
                maxLines = 2
            }
            tile.addView(name, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = KovaUi.dp(this@LockScreenActivity, 7) })
            val params = GridLayout.LayoutParams().apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(KovaUi.dp(this@LockScreenActivity, 4), KovaUi.dp(this@LockScreenActivity, 4), KovaUi.dp(this@LockScreenActivity, 4), KovaUi.dp(this@LockScreenActivity, 4))
            }
            shortcutsGrid.addView(tile, params)
        }
    }

    private fun updateCountdown() {
        val remaining = (Prefs.lockEndTimeMillis(this) - System.currentTimeMillis()).coerceAtLeast(0L)
        val totalSeconds = remaining / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        countdown.text = String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    private fun endButtonEnabled(enabled: Boolean) {
        val root = window.decorView.findViewWithTag<com.google.android.material.button.MaterialButton>("end_session_button")
        root?.isEnabled = enabled
        root?.alpha = if (enabled) 1f else 0.45f
    }

    private fun confirmEndSession() {
        AlertDialog.Builder(this)
            .setTitle("End this session?")
            .setMessage("Your focus session will end now. You can start another one whenever you are ready.")
            .setNegativeButton("Keep focusing", null)
            .setPositiveButton("End Session") { _, _ ->
                Prefs.finishSession(this)
                KovaVpnService.requestStop(this)
                stopService(android.content.Intent(this, KovaLockForegroundService::class.java))
                finish()
            }
            .show()
    }
}

private fun KovaUi.addTextInGrid(context: android.content.Context, grid: GridLayout, value: String) {
    val text = KovaUi.body(context, value, 13f)
    val params = GridLayout.LayoutParams().apply {
        width = GridLayout.LayoutParams.MATCH_PARENT
        columnSpec = GridLayout.spec(0, 3)
    }
    grid.addView(text, params)
}
