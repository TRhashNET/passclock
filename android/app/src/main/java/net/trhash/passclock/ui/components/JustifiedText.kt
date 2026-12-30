package net.trhash.passclock.ui.components

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign

/**
 * # Uso
 *
 * ¿Cómo se justifica un párrafo sin que queden huecos grandes entre las palabras?
 *
 * Con este estilo, que además de justificar parte las palabras largas al final de la línea. Lo hace
 * con las reglas del castellano, aunque el móvil esté en otro idioma.
 *
 * # Parámetros
 *
 * - [style]: el estilo normal del párrafo, uno de los de `MaterialTheme.typography`.
 *
 * # Return
 *
 * El mismo estilo, justificado.
 */
fun justifiedText(style: TextStyle): TextStyle = style.copy(
    textAlign = TextAlign.Justify,
    localeList = LocaleList("es"),
    lineBreak = LineBreak.Paragraph,
    hyphens = Hyphens.Auto,
)
