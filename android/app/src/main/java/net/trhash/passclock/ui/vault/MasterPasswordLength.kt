package net.trhash.passclock.ui.vault

/**
 * # Uso
 *
 * ¿Cuántos caracteres tiene, como mínimo, una contraseña maestra? Ocho.
 *
 * Quien lo decide es el núcleo, en `MIN_MASTER_PASSWORD_LENGTH`
 * (crates/passclock/src/secret/master_password.rs). Aquí se repite para avisar antes de mandarla:
 * si cambia allí, hay que cambiarlo aquí.
 */
const val MIN_MASTER_PASSWORD_LENGTH = 8

/**
 * # Uso
 *
 * ¿Lo escrito tiene la longitud mínima de una contraseña maestra? Las pantallas lo preguntan antes
 * de mandarla, porque al mandarla se borra lo escrito.
 *
 * Cuenta caracteres completos, como el núcleo: un emoji es uno, aunque Kotlin lo guarde en dos
 * trozos.
 *
 * # Parámetros
 *
 * - [masterPassword]: lo que escribió la persona.
 *
 * # Return
 *
 * `true` si tiene al menos [MIN_MASTER_PASSWORD_LENGTH] caracteres.
 */
fun isMasterPasswordLongEnough(masterPassword: String): Boolean =
    masterPassword.codePointCount(0, masterPassword.length) >= MIN_MASTER_PASSWORD_LENGTH
