package com.codepotro.borno.feature.ime.translate

import android.os.Bundle
import android.os.Handler
import android.view.KeyEvent
import android.view.inputmethod.CompletionInfo
import android.view.inputmethod.CorrectionInfo
import android.view.inputmethod.ExtractedText
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo

/**
 * কীবোর্ডের নিজস্ব "অনুবাদ বক্স"-এর জন্য ভার্চুয়াল টেক্সট-ফিল্ড।
 * অনুবাদ প্যানেল খোলা থাকলে কীবোর্ড আসল লেখার ঘরের বদলে এই কানেকশনে টাইপ করে,
 * তাই ফোনেটিক, সাজেশন, ব্যাকস্পেস সবই বক্সের ভেতরে কাজ করে।
 *
 * @param onChanged লেখা বদলালে ডাকা হয় (UI আপডেটের জন্য)
 * @param onAction এন্টার/অ্যাকশন কী চাপলে ডাকা হয়; কী-ইভেন্ট হলে -1
 */
class VirtualTextConnection(
    private val onChanged: () -> Unit,
    private val onAction: (Int) -> Unit
) : InputConnection {

    private val sb = StringBuilder()
    private var compStart = -1
    private var compEnd = -1
    private var batchDepth = 0

    var cursor: Int = 0
        private set

    val text: String
        get() = sb.toString()

    fun clear() {
        sb.setLength(0)
        cursor = 0
        compStart = -1
        compEnd = -1
        notifyChanged()
    }

    private fun notifyChanged() {
        if (batchDepth == 0) onChanged()
    }

    private fun clampCursor() {
        cursor = cursor.coerceIn(0, sb.length)
    }

    override fun getTextBeforeCursor(n: Int, flags: Int): CharSequence {
        clampCursor()
        val start = (cursor - n).coerceAtLeast(0)
        return sb.substring(start, cursor)
    }

    override fun getTextAfterCursor(n: Int, flags: Int): CharSequence {
        clampCursor()
        val end = (cursor + n).coerceAtMost(sb.length)
        return sb.substring(cursor, end)
    }

    override fun getSelectedText(flags: Int): CharSequence? = null

    override fun getCursorCapsMode(reqModes: Int): Int = 0

    override fun getExtractedText(request: ExtractedTextRequest?, flags: Int): ExtractedText? = null

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
        clampCursor()
        val start = (cursor - beforeLength.coerceAtLeast(0)).coerceAtLeast(0)
        val end = (cursor + afterLength.coerceAtLeast(0)).coerceAtMost(sb.length)
        if (end > start) {
            sb.delete(start, end)
            cursor = start
            compStart = -1
            compEnd = -1
        }
        notifyChanged()
        return true
    }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean {
        clampCursor()
        var start = cursor
        repeat(beforeLength.coerceAtLeast(0)) {
            if (start > 0) start = sb.offsetByCodePoints(start, -1)
        }
        var end = cursor
        repeat(afterLength.coerceAtLeast(0)) {
            if (end < sb.length) end = sb.offsetByCodePoints(end, 1)
        }
        return deleteSurroundingText(cursor - start, end - cursor)
    }

    private fun replaceRegion(newText: CharSequence?, newCursorPosition: Int, keepComposing: Boolean) {
        clampCursor()
        val value = newText?.toString().orEmpty()
        val start = if (compStart >= 0) compStart.coerceIn(0, sb.length) else cursor
        val end = if (compStart >= 0) compEnd.coerceIn(start, sb.length) else cursor
        sb.replace(start, end, value)
        val newEnd = start + value.length
        if (keepComposing && value.isNotEmpty()) {
            compStart = start
            compEnd = newEnd
        } else {
            compStart = -1
            compEnd = -1
        }
        cursor = if (newCursorPosition > 0) {
            newEnd + (newCursorPosition - 1)
        } else {
            start + newCursorPosition
        }
        clampCursor()
        notifyChanged()
    }

    override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean {
        replaceRegion(text, newCursorPosition, keepComposing = true)
        return true
    }

    override fun setComposingRegion(start: Int, end: Int): Boolean {
        val s = minOf(start, end).coerceIn(0, sb.length)
        val e = maxOf(start, end).coerceIn(0, sb.length)
        compStart = s
        compEnd = e
        return true
    }

    override fun finishComposingText(): Boolean {
        compStart = -1
        compEnd = -1
        return true
    }

    override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
        replaceRegion(text, newCursorPosition, keepComposing = false)
        return true
    }

    override fun commitCompletion(text: CompletionInfo?): Boolean = true

    override fun commitCorrection(correctionInfo: CorrectionInfo?): Boolean = true

    override fun setSelection(start: Int, end: Int): Boolean {
        cursor = end.coerceIn(0, sb.length)
        notifyChanged()
        return true
    }

    override fun performEditorAction(editorAction: Int): Boolean {
        onAction(editorAction)
        return true
    }

    override fun performContextMenuAction(id: Int): Boolean = false

    override fun beginBatchEdit(): Boolean {
        batchDepth++
        return true
    }

    override fun endBatchEdit(): Boolean {
        if (batchDepth > 0) batchDepth--
        if (batchDepth == 0) onChanged()
        return batchDepth > 0
    }

    override fun sendKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return false
        if (event.action != KeyEvent.ACTION_DOWN) return true
        when (event.keyCode) {
            KeyEvent.KEYCODE_DEL -> deleteSurroundingText(1, 0)
            KeyEvent.KEYCODE_FORWARD_DEL -> deleteSurroundingText(0, 1)
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> onAction(-1)
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                cursor = (cursor - 1).coerceAtLeast(0)
                notifyChanged()
            }
            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                cursor = (cursor + 1).coerceAtMost(sb.length)
                notifyChanged()
            }
            else -> {
                val ch = event.unicodeChar
                if (ch != 0) commitText(String(Character.toChars(ch)), 1)
            }
        }
        return true
    }

    override fun clearMetaKeyStates(states: Int): Boolean = true

    override fun reportFullscreenMode(enabled: Boolean): Boolean = false

    override fun performPrivateCommand(action: String?, data: Bundle?): Boolean = false

    override fun requestCursorUpdates(cursorUpdateMode: Int): Boolean = false

    override fun getHandler(): Handler? = null

    override fun closeConnection() {}

    override fun commitContent(inputContentInfo: InputContentInfo, flags: Int, opts: Bundle?): Boolean = false
}
