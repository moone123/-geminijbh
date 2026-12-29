package com.kurdish.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast

class KurdishInputMethodService : InputMethodService() {

    private var isSymbols = false
    private var showClipboard = false
    private lateinit var rootLayout: LinearLayout
    private lateinit var keysContainer: LinearLayout
    private lateinit var clipboardContainer: ScrollView

    private val kurdishRows = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("چ", "پ", "ق", "ف", "غ", "ع", "هـ", "خ", "ح", "ج"),
        listOf("ش", "س", "ی", "ب", "ل", "ا", "ت", "ن", "م", "ک"),
        listOf("ئ", "ۆ", "ێ", "ر", "ڵ", "ە", "و", "ز", "ڤ", "گ"),
        listOf("،", "!", "؟", "ڕ", "د", ":", "-", "ژ", "⌫")
    )

    private val symbolRows = listOf(
        listOf("١", "٢", "٣", "٤", "٥", "٦", "٧", "٨", "٩", "٠"),
        listOf("@", "#", " IQD ", "_", "&", "-", "+", "(", ")", "/"),
        listOf("*", "\"", "'", ":", ";", "!", "؟", "«", "»", "="),
        listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "△"),
        listOf("{", "}", "[", "]", "\\", "%", "^", "°", "⌫")
    )

    override fun onCreateInputView(): View {
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#ECEFF4"))
            setPadding(dp(4), dp(6), dp(4), dp(8))
        }

        // شریتی ئایکۆنەکانی سەرەوە (Toolbar)
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(2), dp(4), dp(6))
        }

        val btnCursorLeft = createToolbarButton("◀") {
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT))
        }
        val btnCursorRight = createToolbarButton("▶") {
            currentInputConnection?.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT))
        }
        val btnClipboard = createToolbarButton("📋 کلیپبۆرد") {
            showClipboard = !showClipboard
            updateViewState()
        }
        val btnEmoji = createToolbarButton("😊") {
            currentInputConnection?.commitText("😊", 1)
        }

        toolbar.addView(btnCursorLeft)
        toolbar.addView(btnCursorRight)
        toolbar.addView(btnClipboard)
        toolbar.addView(btnEmoji)
        rootLayout.addView(toolbar)

        keysContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        rootLayout.addView(keysContainer)

        clipboardContainer = ScrollView(this).apply {
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(220)
            )
        }
        rootLayout.addView(clipboardContainer)

        renderKeys()
        return rootLayout
    }

    private fun updateViewState() {
        if (showClipboard) {
            keysContainer.visibility = View.GONE
            clipboardContainer.visibility = View.VISIBLE
            loadClipboardContent()
        } else {
            clipboardContainer.visibility = View.GONE
            keysContainer.visibility = View.VISIBLE
            renderKeys()
        }
    }

    private fun loadClipboardContent() {
        val listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clipText = clipboard.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()

        if (!clipText.isNullOrEmpty()) {
            val itemBtn = Button(this).apply {
                text = clipText
                isAllCaps = false
                setTextColor(Color.parseColor("#1E293B"))
                background = createKeyBackground("#FFFFFF", 10f)
                setPadding(dp(12), dp(12), dp(12), dp(12))
                setOnClickListener {
                    currentInputConnection?.commitText(clipText, 1)
                    showClipboard = false
                    updateViewState()
                }
            }
            listLayout.addView(itemBtn)
        } else {
            val emptyBtn = Button(this).apply {
                text = "کلیپبۆرد بەتاڵە (کلیک بکە بۆ گەڕانەوە)"
                isAllCaps = false
                background = createKeyBackground("#DFE6F0", 10f)
                setOnClickListener {
                    showClipboard = false
                    updateViewState()
                }
            }
            listLayout.addView(emptyBtn)
        }

        clipboardContainer.removeAllViews()
        clipboardContainer.addView(listLayout)
    }

    private fun renderKeys() {
        keysContainer.removeAllViews()
        val rows = if (isSymbols) symbolRows else kurdishRows

        for (row in rows) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { setMargins(0, dp(2), 0, dp(2)) }
            }

            for (key in row) {
                val isBackspace = key == "⌫"
                val weight = if (isBackspace) 1.6f else 1.0f
                val bgColor = if (isBackspace) "#D4E2F4" else "#FFFFFF"

                val btn = createKeyButton(key, bgColor, weight) {
                    if (isBackspace) {
                        currentInputConnection?.deleteSurroundingText(1, 0)
                    } else {
                        currentInputConnection?.commitText(key, 1)
                    }
                }
                rowLayout.addView(btn)
            }
            keysContainer.addView(rowLayout)
        }

        // ڕیزی خوارەوە: ١٢٣ ، فاریزە ، گۆڕینی زمان ، سپەیس ، خاڵ ، ئینتەر
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, dp(3), 0, 0) }
        }

        bottomRow.addView(createKeyButton(if (isSymbols) "کوردی" else "١٢٣", "#DCE4F0", 1.3f) {
            isSymbols = !isSymbols
            renderKeys()
        })

        bottomRow.addView(createKeyButton("،", "#DCE4F0", 0.9f) {
            currentInputConnection?.commitText("،", 1)
        })

        bottomRow.addView(createKeyButton("🌐", "#DCE4F0", 1.0f) {
            switchToNextInputMethod(false)
        })

        bottomRow.addView(createKeyButton("کوردی", "#FFFFFF", 3.6f) {
            currentInputConnection?.commitText(" ", 1)
        })

        bottomRow.addView(createKeyButton(".", "#DCE4F0", 0.9f) {
            currentInputConnection?.commitText(".", 1)
        })

        bottomRow.addView(createKeyButton("↵", "#D4E2F4", 1.3f) {
            val imeAction = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
            if (imeAction != EditorInfo.IME_ACTION_NONE) {
                currentInputConnection?.performEditorAction(imeAction)
            } else {
                currentInputConnection?.commitText("\n", 1)
            }
        })

        keysContainer.addView(bottomRow)
    }

    private fun createToolbarButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(Color.parseColor("#334155"))
            background = createKeyBackground("#E2E8F0", 8f)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(36)
            ).apply { setMargins(dp(3), 0, dp(3), 0) }
            setOnClickListener { onClick() }
        }
    }

    private fun createKeyButton(label: String, bgHex: String, weight: Float, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTextColor(Color.parseColor("#111827"))
            background = createKeyBackground(bgHex, 8f)
            setPadding(0, 0, 0, 0)
            layoutParams = LinearLayout.LayoutParams(
                0,
                dp(46),
                weight
            ).apply { setMargins(dp(2), 0, dp(2), 0) }
            setOnClickListener { onClick() }
        }
    }

    private fun createKeyBackground(hexColor: String, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(hexColor))
            cornerRadius = dp(radiusDp.toInt()).toFloat()
        }
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
