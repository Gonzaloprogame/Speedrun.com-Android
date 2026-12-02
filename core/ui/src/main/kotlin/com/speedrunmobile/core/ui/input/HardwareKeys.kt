package com.speedrunmobile.core.ui.input

import android.view.KeyEvent

/** What a physical button does on the timer. */
enum class TimerKeyAction { SPLIT, UNDO, PAUSE }

/**
 * Physical buttons that control the timer: phone volume keys, wired/Bluetooth headset buttons,
 * Bluetooth selfie remotes and presentation clickers (they send volume, Enter or Page keys),
 * gamepads and keyboards.
 */
object TimerKeyMap {
    fun actionFor(keyCode: Int): TimerKeyAction? = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_MEDIA_PLAY,
        KeyEvent.KEYCODE_MEDIA_NEXT, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER,
        KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_CAMERA,
        -> TimerKeyAction.SPLIT
        KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_MEDIA_PREVIOUS, KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_DEL,
        KeyEvent.KEYCODE_BUTTON_B,
        -> TimerKeyAction.UNDO
        KeyEvent.KEYCODE_MEDIA_PAUSE, KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_BUTTON_X -> TimerKeyAction.PAUSE
        else -> null
    }

    /**
     * Handles one key event: acts on the first ACTION_DOWN (auto-repeat ignored) and consumes the
     * matching ACTION_UP / repeats too, so the system never changes the volume while timing.
     */
    fun handle(event: KeyEvent, perform: (TimerKeyAction) -> Unit): Boolean {
        val action = actionFor(event.keyCode) ?: return false
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) perform(action)
        return true
    }
}

/**
 * Lets the visible screen (the timer) receive physical key events before the system handles
 * them. The Activity forwards [KeyEvent]s here from `dispatchKeyEvent`.
 */
object HardwareKeyDispatcher {
    @Volatile var handler: ((KeyEvent) -> Boolean)? = null

    fun dispatch(event: KeyEvent): Boolean = handler?.invoke(event) == true
}
