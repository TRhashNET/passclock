package net.trhash.passclock.ui.credentials

/**
 * # Uso
 *
 * ¿Cuántos caracteres tiene un código de recuperación, sin contar los espacios? 64. Lo decide el
 * núcleo, en `RECOVERY_CODE_LENGTH`; si cambia allí, hay que cambiarlo aquí.
 */
const val RECOVERY_CODE_LENGTH = 64

/**
 * # Uso
 *
 * ¿Cuántos caracteres del código se piden para saber si la persona lo guardó? Los 8 últimos.
 *
 * Quien lo decide es el núcleo, en `CONFIRMATION_LENGTH`
 * (crates/passclock/src/secret/recovery_code.rs). Aquí se repite para dibujar las casillas: si
 * cambia allí, hay que cambiarlo aquí.
 */
const val CONFIRMATION_LENGTH = 8

/**
 * # Uso
 *
 * ¿De cuántos caracteres son los grupos en que se parte el código de recuperación? De 4, igual que
 * en el archivo: así es más fácil copiarlo de un papel, o en él, sin perderse.
 */
const val CODE_GROUP_LENGTH = 4

/**
 * # Uso
 *
 * ¿Cuántos grupos caben en cada línea? 4, así que los 16 ocupan cuatro líneas.
 */
private const val GROUPS_PER_LINE = 4

/**
 * # Uso
 *
 * ¿Qué código de recuperación se ve en las vistas previas de Android Studio? Este, que es de
 * mentira y no abre ninguna bóveda.
 */
internal const val SAMPLE_RECOVERY_CODE =
    "0000111122223333444455556666777788889999AAAABBBBCCCCDDDDEEEEFFFF"

/**
 * # Uso
 *
 * ¿Cómo se reparte el código para leerlo sin perderse? En líneas de 4 grupos de 4 caracteres. Se
 * reparte igual al enseñarlo y al escribirlo, para poder compararlo línea a línea con el papel.
 *
 * # Parámetros
 *
 * - [recoveryCode]: el código sin espacios. Puede estar a medio escribir.
 *
 * # Return
 *
 * Las líneas, cada una con sus grupos.
 */
fun recoveryCodeLines(recoveryCode: String): List<List<String>> =
    recoveryCode.chunked(CODE_GROUP_LENGTH).chunked(GROUPS_PER_LINE)

/**
 * # Uso
 *
 * ¿Cómo se prepara lo que teclea la persona, sea el código entero o solo su final? Se deja solo lo
 * que puede haber en un código, de acuerdo con los siguientes pasos:
 *
 * 1. Se pasa a mayúsculas, como está escrito el código.
 * 2. Se quita todo lo que no sea un número o una letra de la A a la F, como los espacios.
 * 3. Se queda con los primeros caracteres, hasta [maxLength].
 *
 * # Parámetros
 *
 * - [typed]: lo que tecleó la persona, tal cual.
 * - [maxLength]: cuántos caracteres caben, [RECOVERY_CODE_LENGTH] o [CONFIRMATION_LENGTH].
 *
 * # Return
 *
 * El texto limpio, de 0 a [maxLength] caracteres.
 */
fun cleanRecoveryCode(typed: String, maxLength: Int): String =
    typed
        .uppercase()
        .filter { character -> character in '0'..'9' || character in 'A'..'F' }
        .take(maxLength)
