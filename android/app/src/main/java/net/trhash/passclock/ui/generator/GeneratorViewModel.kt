package net.trhash.passclock.ui.generator

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/**
 * # Uso
 *
 * ¿Dónde se guarda lo que muestra el generador, para que siga ahí al cambiar de sección o al girar
 * el móvil? En este ViewModel: la longitud elegida, la última contraseña generada (o el error del
 * núcleo) y si «Copiar» brilla. Al volver al generador se ve la misma contraseña, y no una nueva.
 *
 * Se queda en la memoria de la app: no se entrega al sistema, como haría `rememberSaveable`, porque
 * lleva la contraseña. Al cerrar la app se pierde. Si la contraseña se ve o está tapada no se
 * guarda aquí, sino en la pantalla, para que vuelva a taparse sola al girar el móvil y al cambiar de
 * sección.
 *
 * Cada valor es un estado de Compose: al cambiar, la pantalla se vuelve a dibujar sola. Desde fuera
 * solo se leen; se cambian con sus funciones.
 */
class GeneratorViewModel : ViewModel() {
    /** La longitud elegida en el selector, la que usa el próximo «Generar». */
    var length by mutableIntStateOf(DEFAULT_PASSWORD_LENGTH)
        private set

    /**
     * El resultado del último «Generar»: la contraseña o el texto del error del núcleo. Al abrir el
     * generador por primera vez ya trae una, de la longitud por defecto. Lleva la contraseña:
     * nunca a un log.
     */
    var result by mutableStateOf(tryGeneratePassword(DEFAULT_PASSWORD_LENGTH))
        private set

    /** Si el borde de «Copiar» brilla: desde que se genera una contraseña hasta que se copia. */
    var isCopyHighlighted by mutableStateOf(false)
        private set

    /**
     * # Uso
     *
     * ¿Qué pasa cuando la persona mueve el selector de longitud? Esta función guarda la longitud
     * nueva, que usará el próximo «Generar». La contraseña que hay no cambia.
     *
     * # Parámetros
     *
     * - [value]: la longitud elegida.
     */
    fun changeLength(value: Int) {
        length = value
    }

    /**
     * # Uso
     *
     * ¿Qué hace «Generar»? Pide al núcleo una contraseña de la longitud elegida y la pone en lugar
     * de la que había. Si salió bien, hace brillar «Copiar» para señalar el siguiente paso; si el
     * núcleo falló, el resultado lleva el texto del error y «Copiar» no brilla.
     */
    fun generate() {
        result = tryGeneratePassword(length)
        isCopyHighlighted = result is GenerationResult.Success
    }

    /**
     * # Uso
     *
     * ¿Cómo se apaga el brillo de «Copiar»? Con esta función, que la pantalla llama después de
     * copiar la contraseña: ya está copiada y el brillo sobra.
     */
    fun markCopied() {
        isCopyHighlighted = false
    }
}
