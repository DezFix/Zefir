// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.app.Activity
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.EditText

class TryActivity : Activity() {
    lateinit var field: EditText
    /** what the keyboard has pasted */
    var image: Uri? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra("landscape", false))
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        field = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            gravity = Gravity.TOP
            textSize = 24f
            fitsSystemWindows = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                setOnReceiveContentListener(arrayOf("image/*")) { _, content ->
                    image = content.clip.getItemAt(0).uri
                    null
                }
        }
        setContentView(field)
        field.requestFocus()
    }
}
