package com.kova.focus

import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.CheckBox
import android.widget.Toast
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.textfield.TextInputLayout

class MainActivity : AppCompatActivity() {
    private lateinit var durationSpinner: Spinner
    private lateinit var customDurationLayout: TextInputLayout
    private lateinit var customDurationInput: EditText
    private lateinit var sessionCountText: TextView
    private lateinit var internetPauseCheck: CheckBox
    private var pendingVpnDurationMinutes: Int? = null

    companion object {
        private const val REQUEST_VPN_PERMISSION = 5201
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!Prefs.hasAcceptedPrivacy(this) || !OnboardingGateChecks.notificationsReady(this)) {
            startActivity(Intent(this, OnboardingGateActivity::class.java))
            finish()
            return
        }
        if (Prefs.isSessionActive(this)) {
            startActivity(Intent(this, LockScreenActivity::class.java))
            finish()
            return
        }
        render()
    }

    override fun onResume() {
        super.onResume()
        if (::sessionCountText.isInitialized) {
            sessionCountText.text = "${Prefs.sessionCount(this)} saved sessions"
        }
    }

    private fun render() {
        val (scroll, content) = KovaUi.scrollPage(this)
        KovaUi.addText(content, KovaUi.title(this, "Kova"), 5)
        KovaUi.addText(content, KovaUi.body(this, "Choose a window. Focus is a decision you can change at any time.", 14f), 22)

        val card = KovaUi.card(this)
        val inner = KovaUi.cardContent(this, card)
        KovaUi.addText(inner, KovaUi.label(this, "FOCUS SESSION"), 10)
        KovaUi.addText(inner, KovaUi.title(this, "Set your duration", 21f), 16)

        durationSpinner = Spinner(this).apply {
            val options = listOf("15 minutes", "30 minutes", "60 minutes", "120 minutes", "Custom")
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, options)
            setSelection(1)
        }
        inner.addView(durationSpinner, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, KovaUi.dp(this, 52)
        ))

        customDurationLayout = TextInputLayout(this).apply {
            hint = "Custom duration in minutes (1–1440)"
            boxBackgroundMode = TextInputLayout.BOX_BACKGROUND_OUTLINE
            setBoxCornerRadii(14f, 14f, 14f, 14f)
            boxStrokeColor = KovaUi.ACCENT
            visibility = View.GONE
        }
        customDurationInput = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setTextColor(KovaUi.TEXT)
            setHintTextColor(KovaUi.MUTED)
            hint = "e.g. 45"
        }
        customDurationLayout.addView(customDurationInput)
        inner.addView(customDurationLayout, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = KovaUi.dp(this@MainActivity, 12) })

        internetPauseCheck = CheckBox(this).apply {
            text = "Pause all internet traffic during this session (optional)"
            textSize = 14f
            setTextColor(KovaUi.TEXT)
            buttonTintList = android.content.res.ColorStateList.valueOf(KovaUi.ACCENT)
            setPadding(0, KovaUi.dp(this@MainActivity, 12), 0, 0)
        }
        inner.addView(internetPauseCheck, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = KovaUi.dp(this@MainActivity, 10) })
        KovaUi.addText(
            inner,
            KovaUi.body(this, "Uses Android's local VPN permission to pause IP-based network traffic on this device. It does not inspect or transmit your data. You can resume internet access at any time from the focus screen or notification.", 12f),
            4
        )

        durationSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                customDurationLayout.visibility = if (position == 4) View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        val start = KovaUi.button(this, "Start Focus Session")
        KovaUi.addButton(inner, start, 18)
        start.setOnClickListener { startSession() }
        content.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        KovaUi.addGap(this, content, 16)
        val shortcutsCard = KovaUi.card(this)
        val shortcutsContent = KovaUi.cardContent(this, shortcutsCard)
        KovaUi.addText(shortcutsContent, KovaUi.title(this, "Your app shortcuts", 18f), 6)
        KovaUi.addText(shortcutsContent, KovaUi.body(this, "Choose launchable apps to show on the focus screen. This is a shortcut list only; it does not block or restrict other apps.", 13f), 10)
        val manage = KovaUi.secondaryButton(this, "Add / Manage Allowed Apps")
        KovaUi.addButton(shortcutsContent, manage)
        manage.setOnClickListener {
            if (Prefs.isSessionActive(this)) {
                startActivity(Intent(this, LockScreenActivity::class.java))
            } else {
                startActivity(Intent(this, AllowedAppsActivity::class.java))
            }
        }
        content.addView(shortcutsCard, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        KovaUi.addGap(this, content, 18)
        sessionCountText = KovaUi.body(this, "${Prefs.sessionCount(this)} saved sessions", 13f)
        KovaUi.addText(content, sessionCountText)
        KovaUi.addGap(this, content, 12)
        KovaUi.addText(content, KovaUi.body(this, "Sessions stay on this device. You can end any active session from the focus screen or its notification.", 12f))

        setContentView(scroll)
    }

    private fun startSession() {
        if (Prefs.isSessionActive(this)) {
            startActivity(Intent(this, LockScreenActivity::class.java))
            return
        }
        val minutes = when (durationSpinner.selectedItemPosition) {
            0 -> 15
            1 -> 30
            2 -> 60
            3 -> 120
            else -> customDurationInput.text.toString().toIntOrNull()
        }
        if (minutes == null || minutes !in 1..1440) {
            customDurationLayout.error = "Enter a whole number from 1 to 1440."
            return
        }
        customDurationLayout.error = null
        if (internetPauseCheck.isChecked) {
            val prepareIntent = VpnService.prepare(this)
            if (prepareIntent != null) {
                pendingVpnDurationMinutes = minutes
                startActivityForResult(prepareIntent, REQUEST_VPN_PERMISSION)
                return
            }
        }
        beginSession(minutes, internetPauseCheck.isChecked)
    }

    private fun beginSession(minutes: Int, pauseInternet: Boolean) {
        Prefs.startSession(this, minutes)
        Prefs.setInternetPauseEnabled(this, pauseInternet)
        val serviceIntent = Intent(this, KovaLockForegroundService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)
        startActivity(Intent(this, LockScreenActivity::class.java))
    }

    @Deprecated("Android VPN consent callback for API compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_VPN_PERMISSION) {
            val minutes = pendingVpnDurationMinutes
            pendingVpnDurationMinutes = null
            if (minutes != null && resultCode == RESULT_OK && VpnService.prepare(this) == null) {
                beginSession(minutes, true)
            } else if (minutes != null) {
                androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle("Internet Pause was not enabled")
                    .setMessage("Would you like to start the focus timer without pausing internet traffic?")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Start without Internet Pause") { _, _ ->
                        beginSession(minutes, false)
                    }
                    .show()
            }
        }
    }
}

/** Shared gate checks used by MainActivity. */
object OnboardingGateChecks {
    fun notificationsReady(context: android.content.Context): Boolean {
        val runtimeGranted = android.os.Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        return runtimeGranted && androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}
