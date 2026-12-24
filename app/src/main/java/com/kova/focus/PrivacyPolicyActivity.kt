package com.kova.focus

import android.os.Bundle
import android.widget.CheckBox
import androidx.appcompat.app.AppCompatActivity

class PrivacyPolicyActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val (scroll, content) = KovaUi.scrollPage(this)

        KovaUi.addText(content, KovaUi.title(this, "Kova Privacy Policy"), 8)
        KovaUi.addText(
            content,
            KovaUi.body(this, "Version 4 · Stored and used on this device only", 13f),
            22
        )

        val sections = listOf(
            "Offline by design" to "Kova has no cloud account, advertisements, analytics, tracking SDK, or remote data transfer. Your preferences and session history are stored locally on this device. Kova itself does not upload your session data.",
            "Allowed-app shortcuts" to "The optional app list only displays shortcuts to apps you choose. Kova does not block, monitor, inspect, or control those apps. Android Home, Back, Recents, Settings, and uninstall controls remain available to you.",
            "Focus timer notification" to "A foreground service displays a visible notification while a timer is active. The notification and the Kova screen both provide a way to end the session early. Android may stop the service under system or battery-management conditions; Kova does not attempt to override system controls.",
            "Optional Internet Pause" to "When you explicitly enable Internet Pause for a session, Android asks you to approve Kova as a local VPN. Kova creates a local tunnel and discards IP packets rather than forwarding them. It does not inspect, save, or send packet contents. This pauses IP-based network traffic for apps on this device until you resume internet access or end the session. The focus timer works without this optional feature.",
            "Permissions and device control" to "Kova requests notification permission so you can see the remaining session time. It does not use Accessibility Service, Device Administrator, overlay permission, usage-access permission, or a reboot receiver. Android Home, Back, Recents, Settings, VPN controls, and uninstall controls remain available to you.",
            "Your control and data" to "You can end a session at any time, resume internet access separately, change your app shortcuts when no session is active, clear Kova's app data through Android Settings, or uninstall Kova using the normal Android controls. Kova does not transmit your session history."
        )

        sections.forEach { (heading, paragraph) ->
            val card = KovaUi.card(this)
            val inner = KovaUi.cardContent(this, card)
            KovaUi.addText(inner, KovaUi.title(this, heading, 17f), 7)
            KovaUi.addText(inner, KovaUi.body(this, paragraph, 14f))
            content.addView(card, android.widget.LinearLayout.LayoutParams(android.widget.LinearLayout.LayoutParams.MATCH_PARENT, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT))
            KovaUi.addGap(this, content, 12)
        }

        val agree = CheckBox(this).apply {
            text = "I read and agree to Kova's Privacy Policy"
            textSize = 14f
            setTextColor(KovaUi.TEXT)
            buttonTintList = android.content.res.ColorStateList.valueOf(KovaUi.ACCENT)
            setPadding(0, KovaUi.dp(this@PrivacyPolicyActivity, 8), 0, KovaUi.dp(this@PrivacyPolicyActivity, 8))
        }
        content.addView(agree)

        val accept = KovaUi.button(this, "Accept & Continue", false)
        agree.setOnCheckedChangeListener { _, checked ->
            accept.isEnabled = checked
            accept.alpha = if (checked) 1f else 0.45f
        }
        KovaUi.addButton(content, accept, 14)
        accept.setOnClickListener {
            if (agree.isChecked) {
                Prefs.acceptPrivacy(this)
                finish()
            }
        }
        setContentView(scroll)
    }
}
