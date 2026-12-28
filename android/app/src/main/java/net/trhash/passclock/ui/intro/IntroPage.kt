package net.trhash.passclock.ui.intro

/**
 * # Uso
 *
 * ¿Qué cuenta la introducción?
 *
 * Una historia en estas cuatro páginas, en este orden. Cada una lleva sus frases y lo que dura su
 * animación. Las cuatro animaciones son en realidad una sola, partida en trozos: cada página
 * empieza en el segundo en que acaba la anterior.
 *
 * # Parámetros
 *
 * - [seconds]: cuánto dura la animación de la página.
 * - [firstPhrase]: la frase que se ve al llegar.
 * - [secondPhrase]: la frase que la completa, o `null` si la página solo tiene una.
 * - [secondPhraseAt]: en qué segundo de la página aparece [secondPhrase].
 */
enum class IntroPage(
    val seconds: Float,
    val firstPhrase: String,
    val secondPhrase: String? = null,
    val secondPhraseAt: Float = 0f,
) {
    /** La misma contraseña en ocho sitios: se filtra en uno y los demás caen detrás. */
    REUSED_PASSWORD(
        seconds = 3.8f,
        firstPhrase = "¿Usas la misma contraseña en todas partes?",
    ),

    /** Todas se juntan en una sola, y un aro de metal la guarda. */
    SINGLE_PASSWORD(
        seconds = 2.6f,
        firstPhrase = "Recuerda una.",
        secondPhrase = "Olvídate de las demás.",
        secondPhraseAt = 1.3f,
    ),

    /** Una copia de la bóveda viaja a otro móvil, y allí no se abre. */
    STOLEN_VAULT(
        seconds = 3.7f,
        firstPhrase = "Podrían robarte la bóveda.",
        secondPhrase = "No les serviría de nada.",
        secondPhraseAt = 2.95f,
    ),

    /** El aro se convierte en el reloj de un candado, que marca las tres y se abre. */
    NEW_LOCK(
        seconds = 3.5f,
        firstPhrase = "Es hora de cambiar la cerradura.",
    );

    /**
     * El segundo de la historia en que empieza la página: lo que duran, sumadas, todas las
     * anteriores. Se calcula una sola vez, porque el dibujo lo consulta en cada fotograma.
     */
    val start: Float by lazy { entries.take(ordinal).map { page -> page.seconds }.sum() }

    /** El segundo de la historia en que acaba la página. */
    val end: Float
        get() = start + seconds
}
