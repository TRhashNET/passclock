package net.trhash.passclock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable


// Tema de PassClock: reparte los colores de Color.kt entre los papeles de Material 3.
//
// Cada componente de Material pinta con un papel, no con un color: el botón usa "primary" y la
// tarjeta "surfaceContainerHighest". Aquí se decide qué color de la paleta cumple cada papel.
// Un papel que no se define se queda con el color de Material, que es morado: por eso están
// todos los que usan los componentes.
//
// Solo hay tema oscuro: el diseño de PassClock no tiene versión clara.
//
// No se definen los papeles "Fixed": sirven para apps con tema claro y oscuro, y ningún
// componente los usa. El velo que oscurece la pantalla detrás de un diálogo (scrim) se queda
// en el negro de Material.

private val PassClockColors = darkColorScheme(

    // Naranja: la acción principal (botones, el deslizador de la longitud).
    primary = Orange500,
    onPrimary = Orange950,
    primaryContainer = Steel700,
    onPrimaryContainer = Orange500,
    // Sobre el cromo de lo invertido, el naranja no se lee bien: va su versión oscura.
    inversePrimary = Orange950,

    // Acero: los acentos neutros (la parte vacía del deslizador, los botones secundarios).
    secondary = Steel400,
    onSecondary = Steel900,
    secondaryContainer = Steel600,
    onSecondaryContainer = Steel100,

    // Azul: lo informativo.
    tertiary = Blue400,
    onTertiary = Steel900,
    tertiaryContainer = Steel700,
    onTertiaryContainer = Blue400,

    // Rojo: errores y acciones peligrosas.
    error = Red400,
    onError = Steel900,
    // Superficie y no pavonado: sobre el pavonado, el rojo no llega al contraste mínimo de lectura.
    errorContainer = Steel800,
    onErrorContainer = Red400,

    // Fondo y superficies, de la más baja a la más alta.
    background = Steel900,
    onBackground = Steel100,
    surface = Steel800,
    onSurface = Steel100,
    surfaceVariant = Steel700,
    onSurfaceVariant = Steel300,
    surfaceDim = Steel900,
    surfaceBright = Steel700,
    surfaceContainerLowest = Steel900,
    surfaceContainerLow = Steel800,      // hojas que suben desde abajo
    surfaceContainer = Steel800,         // barras y menús
    surfaceContainerHigh = Steel700,     // diálogos
    surfaceContainerHighest = Steel700,  // tarjetas y campos de texto
    // Lo que aclara una superficie elevada: acero, para que no se tiña de naranja.
    surfaceTint = Steel400,

    // Lo invertido: avisos emergentes (Snackbar) y burbujas como la del valor del deslizador.
    inverseSurface = Steel100,
    inverseOnSurface = Steel900,

    // Contornos: el acero para los visibles, el borde para los discretos.
    outline = Steel400,
    outlineVariant = Steel600,
)

/**
 * Aplica el tema de PassClock a todo lo que va dentro de [content].
 *
 * Usa siempre los colores de PassClock: no sigue el tema claro del sistema ni el color dinámico
 * de Android 12+, que tomaría los colores del fondo de pantalla del usuario.
 */
@Composable
fun PassClockTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PassClockColors,
        typography = Typography,
        content = content,
    )
}