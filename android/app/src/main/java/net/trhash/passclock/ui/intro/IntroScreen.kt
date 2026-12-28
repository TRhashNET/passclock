package net.trhash.passclock.ui.intro

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import net.trhash.passclock.ui.components.BottomButton
import net.trhash.passclock.ui.components.BrandHeader
import net.trhash.passclock.ui.theme.PassClockTheme

/**
 * # Uso
 *
 * ¿Cuánto tarda la animación en llegar al principio de la página elegida, si no estaba ya ahí? Un
 * cuarto de segundo.
 */
private const val CATCH_UP_MILLIS = 250

/**
 * # Uso
 *
 * ¿Cuánto tardan en desvanecerse las frases de la página que se va? 0,15 segundos.
 */
private const val PHRASES_OUT_MILLIS = 150

/**
 * # Uso
 *
 * ¿Cuánto tardan en aparecer las frases de la página que llega? Medio segundo, cuando las otras ya
 * se han ido.
 */
private const val PHRASES_IN_MILLIS = 500

/**
 * # Uso
 *
 * ¿Qué ve la persona la primera vez que abre PassClock, antes de configurar nada?
 *
 * Esta introducción de cuatro páginas, las de [IntroPage], con un dibujo animado que las une. La
 * persona avanza con «Siguiente», elige una página con los puntos de abajo o vuelve a la anterior
 * con el botón «atrás» del móvil.
 *
 * La animación se mueve de acuerdo con los siguientes pasos:
 *
 * 1. Al elegir una página, va deprisa hasta su principio, si no estaba ya ahí. Así, avanzar a mitad
 *    de una animación o volver atrás no da un salto.
 * 2. Desde ahí avanza a su ritmo hasta el final de la página, y se queda quieta.
 *
 * Al girar el móvil se conserva la página, y su animación vuelve a empezar. Si la persona quitó las
 * animaciones en los ajustes de Android, ve directamente cada página terminada.
 *
 * # Parámetros
 *
 * - [onFinish]: se llama al pulsar «Saltar» o «Empezar».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
fun IntroScreen(onFinish: () -> Unit, modifier: Modifier = Modifier) {
    var page by rememberSaveable { mutableStateOf(IntroPage.entries.first()) }

    // Cuántas veces se ha pedido repetir una página. Solo sirve para volver a lanzar la animación
    // cuando la página elegida es la que ya se ve.
    var replays by remember { mutableIntStateOf(0) }

    // El segundo de la historia que se está viendo.
    val second = remember { Animatable(page.start) }

    LaunchedEffect(page, replays) {
        // 1. Al principio de la página.
        if (second.value != page.start) {
            second.animateTo(page.start, tween(CATCH_UP_MILLIS))
        }

        // 2. Hasta su final, siempre a la misma velocidad: el ritmo lo pone cada pieza del dibujo.
        val pageMillis: Int = (page.seconds * 1000).toInt()
        second.animateTo(page.end, tween(pageMillis, easing = LinearEasing))
    }

    // En la primera página, «atrás» hace lo de siempre: salir de la app.
    val previousPage: IntroPage? = IntroPage.entries.getOrNull(page.ordinal - 1)
    if (previousPage != null) {
        BackHandler { page = previousPage }
    }

    IntroContent(
        page = page,
        second = { second.value },
        onSelectPage = { selectedPage ->
            if (selectedPage == page) {
                replays++
            } else {
                page = selectedPage
            }
        },
        onFinish = onFinish,
        modifier = modifier,
    )
}

/**
 * # Uso
 *
 * ¿Cómo se coloca la introducción en la pantalla? De arriba abajo: la cabecera, el dibujo con sus
 * frases, los puntos de las páginas y el botón. El dibujo ocupa el sitio que dejan los demás, y se
 * encoge en los móviles pequeños o con la letra grande.
 *
 * Solo dibuja lo que recibe, así que sirve también para las vistas previas.
 *
 * # Parámetros
 *
 * - [page]: la página que se ve.
 * - [second]: da el segundo de la historia. Es una función para leerlo al dibujar, y no redibujar
 *   la pantalla entera en cada fotograma.
 * - [onSelectPage]: se llama con la página elegida, al pulsar «Siguiente» o uno de los puntos.
 * - [onFinish]: se llama al pulsar «Saltar» o «Empezar».
 * - [modifier]: ajustes de tamaño y posición que pone quien la usa.
 */
@Composable
private fun IntroContent(
    page: IntroPage,
    second: () -> Float,
    onSelectPage: (IntroPage) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val nextPage: IntroPage? = IntroPage.entries.getOrNull(page.ordinal + 1)

    // El fondo de la app, con el color del texto explícito, como pide CLAUDE.md.
    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.background,
        contentColor = colors.onBackground,
    ) {
        Column(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
            BrandHeader {
                // En la última página ya no queda nada que saltarse.
                if (nextPage != null) {
                    TextButton(onClick = onFinish) {
                        Text(
                            text = "Saltar",
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IntroScene(second = second, modifier = Modifier.weight(1f, fill = false))
                IntroPhrases(page = page, second = second)
            }

            PageMarks(currentPage = page, onSelectPage = onSelectPage)

            BottomButton(
                label = if (nextPage != null) "Siguiente" else "Empezar",
                onClick = { if (nextPage != null) onSelectPage(nextPage) else onFinish() },
            )
        }
    }
}

/**
 * # Uso
 *
 * ¿Qué dice cada página? Una frase o dos, debajo del dibujo. Al cambiar de página, las que había se
 * van y llegan las nuevas. La segunda frase, en gris, espera a que el dibujo llegue a su momento.
 *
 * El lector de pantalla lee las dos en cuanto llega la página, sin esperar a la animación.
 *
 * # Parámetros
 *
 * - [page]: la página que se ve.
 * - [second]: da el segundo de la historia, para saber cuándo aparece la segunda frase.
 */
@Composable
private fun IntroPhrases(page: IntroPage, second: () -> Float) {
    // Heading reparte las palabras entre las líneas, para que la última no se quede con una sola.
    val style = MaterialTheme.typography.headlineSmall.copy(
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        lineBreak = LineBreak.Heading,
    )

    AnimatedContent(
        targetState = page,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        transitionSpec = {
            fadeIn(tween(PHRASES_IN_MILLIS, delayMillis = PHRASES_OUT_MILLIS)) togetherWith
                fadeOut(tween(PHRASES_OUT_MILLIS))
        },
        label = "introPhrases",
    ) { shownPage ->
        Column {
            Text(
                text = shownPage.firstPhrase,
                modifier = Modifier.fillMaxWidth(),
                // Con una frase o con dos, siempre el hueco de dos líneas, para que el dibujo no se
                // mueva al cambiar de página.
                minLines = if (shownPage.secondPhrase == null) 2 else 1,
                style = style,
            )
            shownPage.secondPhrase?.let { phrase ->
                Text(
                    text = phrase,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = IntroMoment(second()).easeOut(
                                page = shownPage,
                                from = shownPage.secondPhraseAt,
                                to = shownPage.secondPhraseAt + 0.5f,
                            )
                        },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = style,
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿En qué página está la persona y cuántas quedan? Lo dicen estos puntos, uno por página: el de la
 * página que se ve es más largo y del color principal. Tocar uno lleva a su página, y tocar el de
 * la página que ya se ve repite su animación.
 *
 * # Parámetros
 *
 * - [currentPage]: la página que se ve.
 * - [onSelectPage]: se llama con la página del punto que se toca.
 */
@Composable
private fun PageMarks(currentPage: IntroPage, onSelectPage: (IntroPage) -> Unit) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp).selectableGroup(),
        horizontalArrangement = Arrangement.Center,
    ) {
        for (page in IntroPage.entries) {
            val isCurrent: Boolean = page == currentPage
            val width by animateDpAsState(if (isCurrent) 24.dp else 8.dp, label = "pageMark")

            // La zona que se toca es bastante mayor que el punto, para acertar con el dedo.
            Box(
                modifier = Modifier
                    .size(width = 32.dp, height = 44.dp)
                    .clip(CircleShape)
                    .selectable(
                        selected = isCurrent,
                        role = Role.Tab,
                        onClick = { onSelectPage(page) },
                    )
                    .semantics {
                        contentDescription =
                            "Página ${page.ordinal + 1} de ${IntroPage.entries.size}"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = width, height = 8.dp)
                        .background(
                            color = if (isCurrent) colors.primary else colors.outlineVariant,
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}

/**
 * # Uso
 *
 * ¿Cómo se ve cada página de la introducción con su animación terminada? Esta vista previa la
 * dibuja cuatro veces en Android Studio.
 *
 * # Parámetros
 *
 * - [page]: la página que se dibuja, terminada.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun IntroContentPreview(@PreviewParameter(IntroPages::class) page: IntroPage) {
    PassClockTheme {
        IntroContent(page = page, second = { page.end }, onSelectPage = {}, onFinish = {})
    }
}

/**
 * # Uso
 *
 * ¿Cómo se mueve la introducción? Esta vista previa la dibuja en Android Studio con la animación de
 * verdad: en el modo interactivo se puede avanzar de página.
 */
@Preview(widthDp = 390, heightDp = 844)
@Composable
private fun IntroScreenPreview() {
    PassClockTheme {
        IntroScreen(onFinish = {})
    }
}
