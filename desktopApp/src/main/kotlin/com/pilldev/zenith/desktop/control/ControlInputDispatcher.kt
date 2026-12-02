package com.pilldev.zenith.desktop.control

import androidx.compose.ui.awt.ComposeWindow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Point
import java.awt.event.KeyEvent
import java.awt.event.MouseEvent
import javax.swing.SwingUtilities

/**
 * Handles synthesized user interaction inputs (clicks, key presses, text typing)
 * for the Zenith Control Protocol.
 */
public object ControlInputDispatcher {
    public suspend fun dispatchClick(
        window: ComposeWindow,
        x: Int,
        y: Int,
    ) {
        withContext(Dispatchers.Main) {
            val insets = window.insets
            val actualX = x + (insets?.left ?: 0)
            val actualY = y + (insets?.top ?: 0)
            val point = Point(actualX, actualY)
            val target = SwingUtilities.getDeepestComponentAt(window, actualX, actualY) ?: window
            val p = SwingUtilities.convertPoint(window, point, target)
            val now = System.currentTimeMillis()
            target.dispatchEvent(MouseEvent(target, MouseEvent.MOUSE_PRESSED, now, 0, p.x, p.y, 1, false, MouseEvent.BUTTON1))
            target.dispatchEvent(MouseEvent(target, MouseEvent.MOUSE_RELEASED, now + 30, 0, p.x, p.y, 1, false, MouseEvent.BUTTON1))
            target.dispatchEvent(MouseEvent(target, MouseEvent.MOUSE_CLICKED, now + 30, 0, p.x, p.y, 1, false, MouseEvent.BUTTON1))
        }
    }

    public suspend fun dispatchKeyPress(
        window: ComposeWindow,
        keyName: String,
        ctrl: Boolean = false,
        shift: Boolean = false,
        alt: Boolean = false,
        meta: Boolean = false,
    ): Boolean =
        withContext(Dispatchers.Main) {
            window.toFront()
            window.requestFocus()
            val skiaLayer = ControlWindowCapture.findSkiaLayer(window)
            val target = window.focusOwner ?: window.mostRecentFocusOwner ?: skiaLayer ?: window
            val keyCode = resolveKeyCode(keyName)
            val keyChar = resolveKeyChar(keyName)

            var modifiers = 0
            if (ctrl) modifiers = modifiers or KeyEvent.CTRL_DOWN_MASK
            if (shift) modifiers = modifiers or KeyEvent.SHIFT_DOWN_MASK
            if (alt) modifiers = modifiers or KeyEvent.ALT_DOWN_MASK
            if (meta) modifiers = modifiers or KeyEvent.META_DOWN_MASK

            val now = System.currentTimeMillis()
            target.dispatchEvent(KeyEvent(target, KeyEvent.KEY_PRESSED, now, modifiers, keyCode, keyChar))
            if (keyChar != KeyEvent.CHAR_UNDEFINED) {
                target.dispatchEvent(KeyEvent(target, KeyEvent.KEY_TYPED, now + 15, modifiers, KeyEvent.VK_UNDEFINED, keyChar))
            }
            target.dispatchEvent(KeyEvent(target, KeyEvent.KEY_RELEASED, now + 30, modifiers, keyCode, keyChar))

            if (skiaLayer != null && skiaLayer != target) {
                skiaLayer.dispatchEvent(KeyEvent(skiaLayer, KeyEvent.KEY_PRESSED, now, modifiers, keyCode, keyChar))
                if (keyChar != KeyEvent.CHAR_UNDEFINED) {
                    skiaLayer.dispatchEvent(KeyEvent(skiaLayer, KeyEvent.KEY_TYPED, now + 15, modifiers, KeyEvent.VK_UNDEFINED, keyChar))
                }
                skiaLayer.dispatchEvent(KeyEvent(skiaLayer, KeyEvent.KEY_RELEASED, now + 30, modifiers, keyCode, keyChar))
            }
            true
        }

    public suspend fun dispatchTypeText(
        window: ComposeWindow,
        text: String,
    ): Boolean =
        withContext(Dispatchers.Main) {
            val target = window.mostRecentFocusOwner ?: window
            var timestamp = System.currentTimeMillis()
            for (char in text) {
                val keyCode = KeyEvent.getExtendedKeyCodeForChar(char.code)
                target.dispatchEvent(KeyEvent(target, KeyEvent.KEY_PRESSED, timestamp, 0, keyCode, char))
                target.dispatchEvent(KeyEvent(target, KeyEvent.KEY_TYPED, timestamp + 5, 0, KeyEvent.VK_UNDEFINED, char))
                target.dispatchEvent(KeyEvent(target, KeyEvent.KEY_RELEASED, timestamp + 10, 0, keyCode, char))
                timestamp += 20
            }
            true
        }

    private fun resolveKeyCode(keyName: String): Int =
        when (keyName.lowercase().trim()) {
            "enter", "return" -> KeyEvent.VK_ENTER
            "escape", "esc" -> KeyEvent.VK_ESCAPE
            "tab" -> KeyEvent.VK_TAB
            "backspace", "back" -> KeyEvent.VK_BACK_SPACE
            "space" -> KeyEvent.VK_SPACE
            "up" -> KeyEvent.VK_UP
            "down" -> KeyEvent.VK_DOWN
            "left" -> KeyEvent.VK_LEFT
            "right" -> KeyEvent.VK_RIGHT
            "f1" -> KeyEvent.VK_F1
            "f2" -> KeyEvent.VK_F2
            "f3" -> KeyEvent.VK_F3
            "f4" -> KeyEvent.VK_F4
            "f5" -> KeyEvent.VK_F5
            "f6" -> KeyEvent.VK_F6
            "f7" -> KeyEvent.VK_F7
            "f8" -> KeyEvent.VK_F8
            "f9" -> KeyEvent.VK_F9
            "f10" -> KeyEvent.VK_F10
            "f11" -> KeyEvent.VK_F11
            "f12" -> KeyEvent.VK_F12
            else -> {
                val first = keyName.firstOrNull() ?: ' '
                if (first in 'a'..'z') {
                    KeyEvent.VK_A + (first - 'a')
                } else if (first in 'A'..'Z') {
                    KeyEvent.VK_A + (first - 'A')
                } else {
                    KeyEvent.getExtendedKeyCodeForChar(first.code)
                }
            }
        }

    private fun resolveKeyChar(keyName: String): Char =
        when (keyName.lowercase().trim()) {
            "enter", "return" -> '\n'
            "tab" -> '\t'
            "backspace" -> '\b'
            "space" -> ' '
            else -> if (keyName.length == 1) keyName[0] else KeyEvent.CHAR_UNDEFINED
        }
}
