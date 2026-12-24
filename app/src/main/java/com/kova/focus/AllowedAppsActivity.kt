package com.kova.focus

import android.os.Bundle
import android.view.Gravity
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AllowedAppsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Prefs.isSessionActive(this)) {
            finish()
            return
        }
        render()
    }

    override fun onResume() {
        super.onResume()
        if (Prefs.isSessionActive(this) && !isFinishing) finish()
    }

    private fun render() {
        val (scroll, content) = KovaUi.scrollPage(this)
        KovaUi.addText(content, KovaUi.title(this, "Allowed app shortcuts"), 7)
        KovaUi.addText(content, KovaUi.body(this, "Select apps to display on your Kova focus screen. Checking an app only adds its shortcut; it does not block apps that are not selected.", 14f), 18)

        val selected = Prefs.allowedApps(this).toMutableSet()
        val apps = AppCatalog.launchableApps(this)
        if (apps.isEmpty()) {
            KovaUi.addText(content, KovaUi.body(this, "No launchable apps were found."))
        } else {
            apps.forEach { app ->
                val rowCard = KovaUi.card(this)
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(KovaUi.dp(this@AllowedAppsActivity, 12), KovaUi.dp(this@AllowedAppsActivity, 8), KovaUi.dp(this@AllowedAppsActivity, 12), KovaUi.dp(this@AllowedAppsActivity, 8))
                }
                val icon = ImageView(this).apply {
                    setImageDrawable(app.icon)
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                row.addView(icon, LinearLayout.LayoutParams(KovaUi.dp(this, 42), KovaUi.dp(this, 42)))
                val name = TextView(this).apply {
                    text = app.label
                    textSize = 15f
                    setTextColor(KovaUi.TEXT)
                    maxLines = 2
                }
                row.addView(name, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = KovaUi.dp(this@AllowedAppsActivity, 12)
                })
                val check = CheckBox(this).apply {
                    isChecked = app.packageName in selected
                    buttonTintList = android.content.res.ColorStateList.valueOf(KovaUi.ACCENT)
                    setOnCheckedChangeListener { _, checked ->
                        if (checked) selected.add(app.packageName) else selected.remove(app.packageName)
                        Prefs.saveAllowedApps(this@AllowedAppsActivity, selected)
                    }
                }
                row.addView(check)
                rowCard.addView(row)
                content.addView(rowCard, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = KovaUi.dp(this@AllowedAppsActivity, 8) })
            }
        }

        val done = KovaUi.button(this, "Done")
        KovaUi.addButton(content, done, 14)
        done.setOnClickListener { finish() }
        setContentView(scroll)
    }
}
