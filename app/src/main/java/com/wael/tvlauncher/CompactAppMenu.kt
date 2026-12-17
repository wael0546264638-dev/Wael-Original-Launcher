package com.wael.tvlauncher

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/** Small compact popup menu used by the dock and the apps grid long-press. */
object CompactAppMenu {
    fun show(
        context: Context,
        anchor: View,
        title: String,
        items: Array<String>,
        onSelect: (Int) -> Unit,
        onDismiss: (() -> Unit)? = null
    ) {
        val density = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            isFocusable = true
            isFocusableInTouchMode = true
            isSoundEffectsEnabled = false
            setPadding(dp(5), dp(5), dp(5), dp(5))
            background = GradientDrawable().apply {
                cornerRadius = dp(13).toFloat()
                setColor(Color.argb(250, 18, 23, 34))
                setStroke(dp(1), Color.argb(72, 255, 255, 255))
            }
        }

        val titleView = TextView(context).apply {
            text = title
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.argb(175, 226, 232, 240))
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(dp(9), dp(3), dp(9), dp(5))
            isFocusable = false
        }
        root.addView(titleView, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        var dialogRef: Dialog? = null
        fun dismissDialog() {
            try { dialogRef?.dismiss() } catch (_: Throwable) { }
        }
        val rows = mutableListOf<TextView>()
        for ((idx, label) in items.withIndex()) {
            val danger = label.contains("إلغاء التثبيت") || label.contains("إزالة من الشريط")
            val row = TextView(context).apply {
                id = View.generateViewId()
                text = label
                textSize = 13f
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                setPadding(dp(9), 0, dp(9), 0)
                isFocusable = true
                isFocusableInTouchMode = true
                isClickable = true
                isSoundEffectsEnabled = false
                setTextColor(if (danger) Color.rgb(252, 165, 165) else Color.rgb(241, 245, 249))
                background = rowBackground(density, false)
                setOnFocusChangeListener { v, hasFocus ->
                    v.background = rowBackground(density, hasFocus)
                    (v as? TextView)?.setTextColor(
                        if (hasFocus) Color.WHITE
                        else if (danger) Color.rgb(252, 165, 165)
                        else Color.rgb(241, 245, 249)
                    )
                }
                setOnClickListener {
                    dismissDialog()
                    onSelect(idx)
                }
                setOnKeyListener { _, keyCode, event ->
                    if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_BACK) {
                        dismissDialog()
                        true
                    } else false
                }
            }
            rows.add(row)
            root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)).apply { topMargin = dp(1) })
        }
        for (i in rows.indices) {
            rows[i].nextFocusUpId = if (i > 0) rows[i - 1].id else rows[i].id
            rows[i].nextFocusDownId = if (i < rows.lastIndex) rows[i + 1].id else rows[i].id
            rows[i].nextFocusLeftId = rows[i].id
            rows[i].nextFocusRightId = rows[i].id
        }

        val menuWidth = dp(206)
        val margin = dp(12)
        val rootH = root.measure(
            View.MeasureSpec.makeMeasureSpec(menuWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val menuHeight = root.measuredHeight.coerceAtLeast(dp(40))

        val anchorLoc = IntArray(2)
        anchor.getLocationOnScreen(anchorLoc)
        val dm = context.resources.displayMetrics
        var x = anchorLoc[0] + anchor.width / 2 - menuWidth / 2
        x = x.coerceIn(margin, (dm.widthPixels - menuWidth - margin).coerceAtLeast(margin))
        var y = anchorLoc[1] - menuHeight - dp(8)
        if (y < margin) y = anchorLoc[1] + anchor.height + dp(8)
        y = y.coerceIn(margin, (dm.heightPixels - menuHeight - margin).coerceAtLeast(margin))

        val dialog = Dialog(context)
        dialogRef = dialog
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(root)
        dialog.setCancelable(true)
        dialog.setCanceledOnTouchOutside(true)
        dialog.setOnDismissListener { onDismiss?.invoke() }

        val window = dialog.window
        if (window != null) {
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN)
            val attrs = window.attributes
            attrs.width = menuWidth
            attrs.height = WindowManager.LayoutParams.WRAP_CONTENT
            attrs.gravity = Gravity.TOP or Gravity.LEFT
            attrs.x = x
            attrs.y = y
            attrs.dimAmount = 0.18f
            window.attributes = attrs
        }
        dialog.show()
        root.post { rows.firstOrNull()?.requestFocus() }
    }

    private fun rowBackground(density: Float, focused: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = density * 9f
            if (focused) {
                setColor(Color.argb(95, 96, 165, 250))
                setStroke((density * 1f).toInt().coerceAtLeast(1), Color.argb(120, 147, 197, 253))
            } else {
                setColor(Color.TRANSPARENT)
                setStroke(0, Color.TRANSPARENT)
            }
        }
    }
}
