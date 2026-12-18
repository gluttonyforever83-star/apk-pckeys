package com.example.pckeys

import android.annotation.SuppressLint
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.KeyEvent.*
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout

class KbService : InputMethodService() {

    private class Key(val label: String, val code: Int, val w: Float = 1f)

    private val held = mutableSetOf<Int>()
    private val mods = setOf(KEYCODE_CTRL_LEFT, KEYCODE_ALT_LEFT, KEYCODE_SHIFT_LEFT)

    private fun meta(): Int {
        var m = 0
        if (KEYCODE_CTRL_LEFT in held) m = m or META_CTRL_ON or META_CTRL_LEFT_ON
        if (KEYCODE_ALT_LEFT in held) m = m or META_ALT_ON or META_ALT_LEFT_ON
        if (KEYCODE_SHIFT_LEFT in held) m = m or META_SHIFT_ON or META_SHIFT_LEFT_ON
        return m
    }

    private fun send(code: Int, down: Boolean) {
        val t = SystemClock.uptimeMillis()
        currentInputConnection?.sendKeyEvent(
            KeyEvent(t, t, if (down) ACTION_DOWN else ACTION_UP, code, 0, meta())
        )
    }

    override fun onEvaluateFullscreenMode() = false

    private fun letters(s: String) = s.map { Key(it.toString(), KEYCODE_A + (it - 'a')) }
    private fun digits(s: String) = s.map { Key(it.toString(), KEYCODE_0 + (it - '0')) }

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreateInputView(): View {
        val rows = listOf(
            listOf(Key("Esc", KEYCODE_ESCAPE)) + (0..11).map { Key("F${it + 1}", KEYCODE_F1 + it) },
            listOf(Key("`", KEYCODE_GRAVE)) + digits("1234567890") +
                listOf(Key("-", KEYCODE_MINUS), Key("=", KEYCODE_EQUALS), Key("Bksp", KEYCODE_DEL, 1.6f)),
            listOf(Key("Tab", KEYCODE_TAB, 1.5f)) + letters("qwertyuiop") +
                listOf(Key("[", KEYCODE_LEFT_BRACKET), Key("]", KEYCODE_RIGHT_BRACKET), Key("\\", KEYCODE_BACKSLASH)),
            letters("asdfghjkl") +
                listOf(Key(";", KEYCODE_SEMICOLON), Key("'", KEYCODE_APOSTROPHE), Key("Enter", KEYCODE_ENTER, 2f)),
            listOf(Key("Shift", KEYCODE_SHIFT_LEFT, 2f)) + letters("zxcvbnm") +
                listOf(Key(",", KEYCODE_COMMA), Key(".", KEYCODE_PERIOD), Key("/", KEYCODE_SLASH), Key("Del", KEYCODE_FORWARD_DEL)),
            listOf(
                Key("Ctrl", KEYCODE_CTRL_LEFT, 1.4f), Key("Alt", KEYCODE_ALT_LEFT, 1.4f),
                Key("Space", KEYCODE_SPACE, 4f),
                Key("←", KEYCODE_DPAD_LEFT), Key("↓", KEYCODE_DPAD_DOWN),
                Key("↑", KEYCODE_DPAD_UP), Key("→", KEYCODE_DPAD_RIGHT),
                Key("IME", -1, 1.2f), Key("Hide", -2, 1.2f)
            )
        )

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF202020.toInt())
        }
        val rowH = (resources.displayMetrics.density * 44).toInt()

        for (row in rows) {
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(-1, rowH)
            }
            for (key in row) {
                val b = Button(this).apply {
                    text = key.label
                    isAllCaps = false
                    textSize = 11f
                    setTextColor(Color.WHITE)
                    setBackgroundColor(0xFF3A3A3A.toInt())
                    setPadding(0, 0, 0, 0)
                    minWidth = 0; minimumWidth = 0
                    layoutParams = LinearLayout.LayoutParams(0, -1, key.w).apply { setMargins(2, 2, 2, 2) }
                }
                b.setOnTouchListener { v, e ->
                    when {
                        key.code == -1 -> if (e.action == MotionEvent.ACTION_UP)
                            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
                        key.code == -2 -> if (e.action == MotionEvent.ACTION_UP) requestHideSelf(0)
                        key.code in mods -> if (e.action == MotionEvent.ACTION_DOWN) {
                            if (key.code in held) {
                                send(key.code, false); held.remove(key.code)
                                v.setBackgroundColor(0xFF3A3A3A.toInt())
                            } else {
                                held.add(key.code); send(key.code, true)
                                v.setBackgroundColor(0xFF2E7D32.toInt())
                            }
                        }
                        else -> when (e.action) {
                            MotionEvent.ACTION_DOWN -> {
                                v.setBackgroundColor(0xFF666666.toInt()); send(key.code, true)
                            }
                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                v.setBackgroundColor(0xFF3A3A3A.toInt()); send(key.code, false)
                            }
                        }
                    }
                    true
                }
                line.addView(b)
            }
            root.addView(line)
        }
        return root
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        for (c in held.toList()) send(c, false)
        held.clear()
        super.onFinishInputView(finishingInput)
    }
}
