package pl.nes0x.islandkit.cards.configuration

import android.content.Context
import androidx.annotation.StringRes

/** Keep validation independent of the current language until the error is displayed. */
open class ConfigurationProblem(@StringRes val resource: Int, vararg val arguments: Any) : IllegalArgumentException()

/** Resolve field labels only when a consumer supplies its current locale. */
internal class FieldLabel(@StringRes val resource: Int)

/** Validators use localized argument errors. Never display parser input, stack details or file paths. */
fun Throwable.configurationMessage(context: Context, @StringRes fallback: Int): String = when {
    this is ConfigurationProblem -> context.getString(resource, *arguments.map {
        if (it is FieldLabel) context.getString(it.resource) else it
    }.toTypedArray())
    javaClass == IllegalArgumentException::class.java -> message?.takeIf(String::isNotBlank) ?: context.getString(fallback)
    else -> context.getString(fallback)
}
