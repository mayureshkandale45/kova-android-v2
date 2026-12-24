package com.kova.focus

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.card.MaterialCardView

class OnboardingGateActivity : AppCompatActivity() {
    private var hasRendered = false
    companion object {
        private const val REQUEST_NOTIFICATIONS = 4101
        private const val REQUEST_OPTIONAL_VPN = 4102
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    override fun onResume() {
        super.onResume()
        if (hasRendered) render()
    }

    private fun notificationPermissionGranted(): Boolean {
        val runtimeGranted = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        val notificationsEnabled = androidx.core.app.NotificationManagerCompat.from(this).areNotificationsEnabled()
        return runtimeGranted && notificationsEnabled
    }

    private fun allRequiredChecksPassed(): Boolean =
        Prefs.hasAcceptedPrivacy(this) && notificationPermissionGranted()

    private fun render() {
        hasRendered = true
        val (scroll, content) = KovaUi.scrollPage(this)
        KovaUi.addText(content, KovaUi.title(this, "Set up Kova"), 7)
        KovaUi.addText(
            content,
            KovaUi.body(this, "Complete the two required steps. Kova only needs notification permission for the visible session timer; your phone remains fully under your control.") ,
            20
        )

        val privacyAccepted = Prefs.hasAcceptedPrivacy(this)
        addStatusCard(
            content = content,
            title = "1. Privacy Policy",
            status = if (privacyAccepted) "Granted" else "Missing",
            explanation = "Read how Kova stores your settings locally and what the app does and does not access.",
            instructions = "Steps: Open the policy, read it, tick the agreement checkbox, then tap Accept & Continue.",
            action = if (privacyAccepted) "Policy accepted" else "Read Privacy Policy",
            actionEnabled = !privacyAccepted
        ) {
            startActivity(Intent(this, PrivacyPolicyActivity::class.java))
        }

        val notificationsGranted = notificationPermissionGranted()
        addStatusCard(
            content = content,
            title = "2. Notifications",
            status = if (notificationsGranted) "Granted" else "Missing",
            explanation = "Kova uses a visible foreground notification to show the timer while you use other apps. The notification includes an End Session action.",
            instructions = if (Build.VERSION.SDK_INT >= 33) {
                "Steps: Tap Enable Notifications and allow Kova notifications in the Android permission dialog. If you previously denied it, open App info → Notifications and enable them."
            } else {
                "Steps: Open Kova's App info → Notifications and make sure notifications are enabled."
            },
            action = if (notificationsGranted) "Notifications enabled" else "Enable / Open Notification Settings",
            actionEnabled = !notificationsGranted
        ) {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
            } else {
                openNotificationSettings()
            }
        }

        val vpnAlreadyPrepared = VpnService.prepare(this) == null
        addStatusCard(
            content = content,
            title = "Optional: Internet Pause (VPN)",
            status = if (vpnAlreadyPrepared) "Granted" else "Optional",
            explanation = "This permission is only needed if you choose Pause all internet traffic for a focus session. Kova uses a local tunnel to discard packets; it does not inspect, store, or forward them.",
            instructions = "Steps: Tap Enable Internet Pause and approve Android's VPN connection request. This is optional; you can enter Kova without it and can resume internet access at any time during a session.",
            action = if (vpnAlreadyPrepared) "Internet Pause enabled" else "Enable optional Internet Pause",
            actionEnabled = !vpnAlreadyPrepared
        ) {
            VpnService.prepare(this)?.let { startActivityForResult(it, REQUEST_OPTIONAL_VPN) }
        }

        val optionalCard = KovaUi.card(this)
        val optionalContent = KovaUi.cardContent(this, optionalCard)
        KovaUi.addText(optionalContent, KovaUi.title(this, "Optional: Battery settings", 17f), 6)
        KovaUi.addText(
            optionalContent,
            KovaUi.body(this, "Optional and not required. On some phones, battery management may pause background timers. Tap to open Android battery settings, find Kova, and choose the less restrictive option only if you want longer background timer continuity.", 14f),
            10
        )
        val batteryButton = KovaUi.secondaryButton(this, "Open Battery Optimization Settings")
        batteryButton.setOnClickListener {
            runCatching {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
        KovaUi.addButton(optionalContent, batteryButton)
        content.addView(optionalCard, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        KovaUi.addGap(this, content, 20)

        val recheck = KovaUi.secondaryButton(this, "Recheck Permissions")
        KovaUi.addButton(content, recheck)
        recheck.setOnClickListener { render() }

        val enter = KovaUi.button(this, "Enter Kova", allRequiredChecksPassed())
        KovaUi.addButton(content, enter, 12)
        enter.setOnClickListener {
            if (allRequiredChecksPassed()) {
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                render()
            }
        }
        KovaUi.addGap(this, content, 12)
        KovaUi.addText(content, KovaUi.body(this, "Only privacy acceptance and notification permission are required. Internet Pause is optional and requests Android VPN consent only when you select it for a session. Kova does not use Accessibility or Device Admin, intercept browsers or Settings, or prevent you from ending a session, leaving the app, or uninstalling it.", 12f))

        setContentView(scroll)
    }

    private fun addStatusCard(
        content: LinearLayout,
        title: String,
        status: String,
        explanation: String,
        instructions: String,
        action: String,
        actionEnabled: Boolean,
        onAction: () -> Unit
    ) {
        val card: MaterialCardView = KovaUi.card(this)
        val inner = KovaUi.cardContent(this, card)
        val statusColor = if (status == "Granted") KovaUi.ACCENT else 0xFFFFC66D.toInt()
        val headingRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
        }
        val heading = KovaUi.title(this, title, 17f)
        headingRow.addView(heading, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val badge = android.widget.TextView(this).apply {
            text = status
            textSize = 12f
            setTextColor(statusColor)
            setPadding(KovaUi.dp(this@OnboardingGateActivity, 9), KovaUi.dp(this@OnboardingGateActivity, 5), KovaUi.dp(this@OnboardingGateActivity, 9), KovaUi.dp(this@OnboardingGateActivity, 5))
            setBackgroundColor(0x222EA043)
        }
        headingRow.addView(badge)
        inner.addView(headingRow)
        KovaUi.addGap(this, inner, 9)
        KovaUi.addText(inner, KovaUi.body(this, explanation, 14f), 8)
        KovaUi.addText(inner, KovaUi.body(this, instructions, 13f), 12)
        val button = if (actionEnabled) KovaUi.button(this, action) else KovaUi.secondaryButton(this, action)
        button.isEnabled = actionEnabled
        button.alpha = if (actionEnabled) 1f else 0.7f
        KovaUi.addButton(inner, button)
        button.setOnClickListener { onAction() }
        content.addView(card, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        KovaUi.addGap(this, content, 12)
    }

    private fun openNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= 26) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        }
        runCatching { startActivity(intent) }
    }

    @Deprecated("Android permission callback for API compatibility")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS || requestCode == REQUEST_OPTIONAL_VPN) render()
    }
}
