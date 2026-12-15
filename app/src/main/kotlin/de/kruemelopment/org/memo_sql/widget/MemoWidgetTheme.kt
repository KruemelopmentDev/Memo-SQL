package de.kruemelopment.org.memo_sql.widget

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.glance.GlanceTheme
import androidx.glance.material3.ColorProviders
import de.kruemelopment.org.memo_sql.ui.theme.MemoDarkColorScheme
import de.kruemelopment.org.memo_sql.ui.theme.MemoLightColorScheme

private val BrandGlanceColors = ColorProviders(
    light = MemoLightColorScheme,
    dark = MemoDarkColorScheme
)

@Composable
fun MemoWidgetTheme(
    dynamicColor: Boolean,
    content: @Composable () -> Unit
) {
    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        GlanceTheme(content = content)
    } else {
        GlanceTheme(colors = BrandGlanceColors, content = content)
    }
}
