package com.kova.focus

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

object KovaUi {
    const val BACKGROUND = 0xFF0F1419.toInt()
    const val CARD = 0xFF182129.toInt()
    const val TEXT = 0xFFE6EDF3.toInt()
    const val MUTED = 0xFF9AA7B2.toInt()
    const val ACCENT = 0xFF2EA043.toInt()
    const val BORDER = 0xFF2A3944.toInt()

    fun dp(context: Context, value: Int): Int =
        (value * context.resources.displayMetrics.density + 0.5f).toInt()

    fun page(context: Context): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(BACKGROUND)
        setPadding(dp(context, 20), dp(context, 22), dp(context, 20), dp(context, 24))
    }

    fun scrollPage(context: Context): Pair<ScrollView, LinearLayout> {
        val content = page(context)
        val scroll = ScrollView(context).apply {
            setFillViewport(true)
            addView(content)
            setBackgroundColor(BACKGROUND)
        }
        return scroll to content
    }

    fun title(context: Context, value: String, size: Float = 29f): TextView =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(TEXT)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }

    fun body(context: Context, value: String, size: Float = 15f): TextView =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(MUTED)
            setLineSpacing(dp(context, 3).toFloat(), 1f)
        }

    fun label(context: Context, value: String): TextView =
        TextView(context).apply {
            text = value
            textSize = 13f
            setTextColor(MUTED)
            letterSpacing = 0.06f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

    fun button(context: Context, value: String, enabled: Boolean = true): MaterialButton =
        MaterialButton(context).apply {
            text = value
            isAllCaps = false
            textSize = 15f
            cornerRadius = dp(context, 14)
            backgroundTintList = ColorStateList.valueOf(ACCENT)
            setTextColor(Color.rgb(7, 20, 11))
            isEnabled = enabled
            alpha = if (enabled) 1f else 0.45f
            minHeight = dp(context, 52)
        }

    fun secondaryButton(context: Context, value: String): MaterialButton =
        MaterialButton(context).apply {
            text = value
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(context, 14)
            backgroundTintList = ColorStateList.valueOf(CARD)
            strokeColor = ColorStateList.valueOf(BORDER)
            strokeWidth = dp(context, 1)
            setTextColor(TEXT)
            minHeight = dp(context, 48)
        }

    fun card(context: Context): MaterialCardView = MaterialCardView(context).apply {
        radius = dp(context, 18).toFloat()
        cardElevation = 0f
        setCardBackgroundColor(CARD)
        strokeColor = BORDER
        strokeWidth = dp(context, 1)
        useCompatPadding = false
    }

    fun addGap(context: Context, parent: LinearLayout, height: Int = 14) {
        parent.addView(View(context), LinearLayout.LayoutParams(1, dp(context, height)))
    }

    fun addText(parent: LinearLayout, view: TextView, bottom: Int = 0) {
        parent.addView(view, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { if (bottom > 0) bottomMargin = dp(view.context, bottom) })
    }

    fun addButton(parent: LinearLayout, view: MaterialButton, top: Int = 0) {
        parent.addView(view, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { if (top > 0) topMargin = dp(view.context, top) })
    }

    fun cardContent(context: Context, card: MaterialCardView): LinearLayout {
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 16), dp(context, 16), dp(context, 16), dp(context, 16))
            gravity = Gravity.CENTER_VERTICAL
        }
        card.addView(content)
        return content
    }
}
