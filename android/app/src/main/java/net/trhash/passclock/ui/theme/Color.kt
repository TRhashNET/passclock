package net.trhash.passclock.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta de colores de PassClock: los colores en bruto, con el nombre de su tono y su escala.
// Se sigue la escala de Tailwind: cuanto más alto el número, más oscuro.
//
// Las pantallas no usan estos colores directamente: usan los papeles del tema (Theme.kt), que
// reparte la paleta. La excepción son los colores de los tipos de entrada, que Material no tiene.

/*
 * ----------------------------------------------------
 * |                 COLOR ACERO                      |
 * ----------------------------------------------------
 */

/**
 * # Uso
 *
 * ¿De qué color es el fondo de toda la app? De este acero casi negro.
 */
val Steel900 = Color(0xFF111518)

/**
 * # Uso
 *
 * ¿De qué color es lo que se apoya sobre el fondo, como las barras, las hojas y las tarjetas del
 * detalle? De este acero oscuro, la superficie.
 */
val Steel800 = Color(0xFF1C2327)

/**
 * # Uso
 *
 * ¿De qué color son las tarjetas y los campos que se apoyan sobre la superficie? De este pavonado,
 * un poco más claro que ella. También es el borde discreto de las tarjetas y de los campos.
 */
val Steel700 = Color(0xFF2A3439)

/**
 * # Uso
 *
 * ¿De qué color son los separadores y los contornos discretos? De este borde.
 */
val Steel600 = Color(0xFF3A454C)

/**
 * # Uso
 *
 * ¿De qué color son los contornos visibles, el texto apagado y los símbolos de una contraseña a la
 * vista? De este acero medio.
 */
val Steel400 = Color(0xFF8B949C)

/**
 * # Uso
 *
 * ¿De qué color es el texto secundario? De esta plata.
 */
val Steel300 = Color(0xFFC0C6CC)

/**
 * # Uso
 *
 * ¿De qué color es el texto principal? De este cromo, casi blanco.
 */
val Steel100 = Color(0xFFE8ECEF)

/*
 * ----------------------------------------------------
 * |                 COLOR NARANJA                    |
 * ----------------------------------------------------
 */

/**
 * # Uso
 *
 * ¿De qué color son los botones y los elementos principales, los que dicen «aquí está la acción»?
 * De este naranja.
 */
val Orange500 = Color(0xFFF44336)

/**
 * # Uso
 *
 * ¿De qué color es el texto que va encima del naranja? De este negro cálido, que se lee bien sobre
 * él.
 */
val Orange950 = Color(0xFF17130A)

/*
 * ----------------------------------------------------
 * |                  COLOR ROJO                      |
 * ----------------------------------------------------
 */

/**
 * # Uso
 *
 * ¿De qué color son los errores y las acciones peligrosas? De este rojo de aviso. El texto que va
 * encima es Steel900.
 */
val Red400 = Color(0xFFEE5A70)

/*
 * ----------------------------------------------------
 * |                  COLOR AZUL                      |
 * ----------------------------------------------------
 */

/**
 * # Uso
 *
 * ¿De qué color son los mensajes y los iconos informativos? De este azul acero. También es el
 * color del tipo «Cuenta».
 */
val Blue400 = Color(0xFF7AA2C8)

/*
 * ----------------------------------------------------
 * |             COLORES DE LOS TIPOS                 |
 * ----------------------------------------------------
 *
 * Un color por tipo de entrada, para reconocerlo de un vistazo: en «¿Qué quieres guardar?», en
 * los títulos de la lista y en el detalle. Ninguno es naranja ni rojo, que ya dicen «acción» y
 * «error». La cuenta usa el azul de arriba.
 */

/**
 * # Uso
 *
 * ¿De qué color es el tipo «Tarjeta»? De este oro.
 */
val Gold400 = Color(0xFFD9B86C)

/**
 * # Uso
 *
 * ¿De qué color es el tipo «Llave de acceso»? De esta menta.
 */
val Mint300 = Color(0xFF6EE7B7)

/**
 * # Uso
 *
 * ¿De qué color es el tipo «Llave criptográfica»? De este violeta.
 */
val Violet300 = Color(0xFFC4B5FD)

/*
 * ----------------------------------------------------
 * |                      VELO                        |
 * ----------------------------------------------------
 */

/**
 * # Uso
 *
 * ¿Con qué se oscurece lo que queda detrás de una hoja que sube desde abajo? Con este velo: negro
 * azulado al 64 %, como en el boceto. El de Material es negro al 32 % y deja ver demasiado.
 */
val Scrim = Color(0xA306080A)
