package pl.nes0x.taskerislandintegration.builder

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

fun Context.tryOpen(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}