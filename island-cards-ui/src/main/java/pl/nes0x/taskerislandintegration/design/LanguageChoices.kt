package pl.nes0x.taskerislandintegration.design

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class LanguageChoice(val language: LanguageUtils.Language, val description: String?, val keywords: String)

@Composable
fun rememberLanguageChoices(): List<LanguageChoice> {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) {
        LanguageUtils.languages.map { language ->
            val description = language.localizedName(locale).takeUnless { it.equals(language.nativeName, true) }
            LanguageChoice(language, description, language.searchKeywords(locale))
        }
    }
}

@Composable
fun LanguageIcon(language: LanguageUtils.Language, globe: @Composable () -> Unit) {
    Box(Modifier.size(24.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        val flag = language.flagEmoji
        if (flag == null) globe() else Text(flag, fontSize = 21.sp, lineHeight = 24.sp)
    }
}
