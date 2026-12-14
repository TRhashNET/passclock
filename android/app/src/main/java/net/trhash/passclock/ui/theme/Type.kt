package net.trhash.passclock.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * # Uso
 *
 * ¿Con qué letras se escribe la app? Con los estilos de esta tipografía, que reparte tamaños y
 * grosores entre los papeles de Material (`titleLarge`, `bodyMedium`…).
 *
 * Por ahora solo cambia el texto normal (`bodyLarge`); los demás estilos son los de Material. Las
 * fuentes del boceto (Space Grotesk, Inter y JetBrains Mono) están aplazadas.
 */
val Typography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    ),
)
