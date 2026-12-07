/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout

/**
 * E-ink page controls for Zayi Browser.
 *
 * Two big bordered buttons sit at the bottom corners. They send a
 * Page Up or Page Down key to the page. The volume keys do the
 * same. There is no animation. The buttons are black on white.
 */
object ZayiEink {

    fun installPageButtons(activity: Activity) {
        val decor = activity.window.decorView as? ViewGroup ?: return
        if (decor.findViewWithTag<View>("zayi-page-buttons") != null) return
        val density = activity.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val row = FrameLayout(activity).apply {
            tag = "zayi-page-buttons"
            layoutParams =
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(64),
                    Gravity.BOTTOM,
                )
        }

        fun pageButton(text: String, keyCode: Int, gravity: Int): Button =
            Button(activity).apply {
                this.text = text
                textSize = 16f
                setTextColor(Color.BLACK)
                isAllCaps = false
                background =
                    GradientDrawable().apply {
                        setColor(Color.WHITE)
                        setStroke(dp(2), Color.BLACK)
                        cornerRadius = 0f
                    }
                layoutParams =
                    FrameLayout.LayoutParams(dp(120), dp(56), gravity).apply {
                        setMargins(dp(8), dp(4), dp(8), dp(4))
                    }
                setOnClickListener { sendPageKey(activity, keyCode) }
            }

        row.addView(pageButton("Page up", KeyEvent.KEYCODE_PAGE_UP, Gravity.BOTTOM or Gravity.START))
        row.addView(pageButton("Page down", KeyEvent.KEYCODE_PAGE_DOWN, Gravity.BOTTOM or Gravity.END))
        decor.addView(row)
    }

    fun sendPageKey(activity: Activity, keyCode: Int) {
        val target = activity.currentFocus ?: activity.window.decorView
        val down = KeyEvent(KeyEvent.ACTION_DOWN, keyCode)
        val up = KeyEvent(KeyEvent.ACTION_UP, keyCode)
        target.dispatchKeyEvent(down)
        target.dispatchKeyEvent(up)
    }

    /** True when the volume key was used as a page key. */
    fun handleVolumeKey(activity: Activity, event: KeyEvent): Boolean {
        if (event.action != KeyEvent.ACTION_DOWN) return false
        val keyCode =
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_DOWN -> KeyEvent.KEYCODE_PAGE_DOWN
                KeyEvent.KEYCODE_VOLUME_UP -> KeyEvent.KEYCODE_PAGE_UP
                else -> return false
            }
        sendPageKey(activity, keyCode)
        return true
    }
}
