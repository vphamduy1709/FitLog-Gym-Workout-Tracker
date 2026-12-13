package com.example.fitlog.ui.history

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast

/**
 * Shares the workout summary as plain text through an Implicit Intent (Lesson 7: `Intent.ACTION_SEND`).
 * The chooser lets the user pick Messenger, Zalo, Notes...; only text is sent, no file or URI permission.
 */
fun Context.shareWorkoutSummary(subject: String, text: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        startActivity(Intent.createChooser(sendIntent, "Chia sẻ kết quả"))
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, "Không tìm thấy ứng dụng để chia sẻ.", Toast.LENGTH_SHORT).show()
    }
}
