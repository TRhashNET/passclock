//! La contraseña maestra: el secreto que abre la caja de la maestra. A diferencia de las
//! contraseñas de las cuentas, se prepara antes de guardarse, para que la misma maestra escrita en
//! dos aparatos distintos dé siempre la misma llave.

use icu_normalizer::ComposingNormalizerBorrowed;
use zeroize::Zeroizing;

use super::{Secret, SecretError};

/// Los espacios que no son el espacio normal (U+0020): los que Unicode 15 pone en la categoría
/// «separador de espacio» (Zs), menos él. Un teclado puede producir cualquiera de ellos, y en
/// pantalla se parecen tanto al normal que la persona no los distingue. Al preparar la maestra,
/// cada uno se cambia por el espacio normal, como pide el perfil OpaqueString del RFC 8265.
///
/// La lista es fija a propósito y no se le pide a una librería: Unicode a veces cambia la
/// categoría de un carácter que ya existe, y si la lista cambiara, las maestras que lleven ese
/// carácter darían otra llave y dejarían de abrir.
const NON_ASCII_SPACES: [char; 16] = [
    '\u{00A0}', // espacio de no separación
    '\u{1680}', // espacio ogam
    '\u{2000}', // cuadratín de media
    '\u{2001}', // cuadratín
    '\u{2002}', // espacio de media
    '\u{2003}', // espacio de cuadratín
    '\u{2004}', // espacio de un tercio
    '\u{2005}', // espacio de un cuarto
    '\u{2006}', // espacio de un sexto
    '\u{2007}', // espacio de cifra
    '\u{2008}', // espacio de puntuación
    '\u{2009}', // espacio fino
    '\u{200A}', // espacio ultrafino
    '\u{202F}', // espacio estrecho de no separación
    '\u{205F}', // espacio matemático
    '\u{3000}', // espacio ideográfico
];

/// La contraseña maestra, ya preparada. Su texto va dentro de un `Secret`, que lo borra de la
/// memoria al soltarse y lo oculta al imprimirse.
#[derive(Debug)]
pub struct MasterPassword {
    secret: Secret,
}

impl MasterPassword {
    /// # Uso
    ///
    /// ¿Cómo se crea una contraseña maestra? Con esta función, a partir del texto que escribió la
    /// persona. Antes de guardarlo lo prepara con una versión reducida del perfil OpaqueString
    /// (RFC 8265): cambia los espacios raros por el espacio normal y aplica la forma de
    /// normalización NFC de Unicode, para que una «ñ» escrita en cualquier teclado quede siempre
    /// igual. Es la única forma de obtener una maestra, así que ninguna puede quedar sin preparar.
    ///
    /// No comprueba su longitud: eso se decide al crear o cambiar la maestra, no cada vez que se
    /// escribe para abrir la bóveda.
    ///
    /// # Parámetros
    ///
    /// - `value`: el texto de la maestra, tal como lo escribió la persona.
    ///
    /// # Errores
    ///
    /// - [`SecretError::ControlCharacter`] si el texto lleva caracteres de control, como el
    ///   tabulador o el salto de línea.
    /// - [`SecretError::Empty`] si, ya preparado, el texto está vacío o solo tiene espacios.
    ///
    /// # Return
    ///
    /// La maestra preparada, lista para convertirse en llave.
    pub fn new(value: String) -> Result<Self, SecretError> {
        // 1. Envolver el texto antes de mirarlo, para que se borre de la memoria aunque se rechace.
        let original: Zeroizing<String> = Zeroizing::new(value);

        // 2. Rechazar los caracteres de control, como el tabulador o el salto de linea.
        if original
            .chars()
            .any(|character: char| character.is_control())
        {
            return Err(SecretError::ControlCharacter);
        }

        // 3. Cambiar cada espacio raro por el espacio normal. El resultado nunca es más largo que
        //    el original, porque cada espacio raro ocupa 2 o 3 bytes y el normal 1. Por eso cabe en
        //    el espacio reservado y no deja copias de la maestra al crecer.
        let mut spaced: Zeroizing<String> = Zeroizing::new(String::with_capacity(original.len()));
        for character in original.chars() {
            if NON_ASCII_SPACES.contains(&character) {
                spaced.push(' ');
            } else {
                spaced.push(character);
            }
        }

        // 4. Aplicar NFC, para que cada letra con tilde quede siempre de la misma forma. En casos
        //    raros, NFC alarga el texto y puede dejar una copia sin borrar: es la limitación de
        //    las «copias al crecer» de la decisión 0006.
        let normalized: String = ComposingNormalizerBorrowed::new_nfc()
            .normalize(&spaced)
            .into_owned();

        // 5. Guardarla como secreto, que además rechaza la maestra si quedó vacía o solo con
        //    espacios.
        let secret: Secret = Secret::new(normalized)?;

        Ok(Self { secret })
    }

    /// # Uso
    ///
    /// ¿Cómo se obtiene el texto de la maestra ya preparada? Con esta función. Lo necesita el paso
    /// que convierte la maestra en la llave de su caja.
    ///
    /// La función se llama `expose` («exponer») a propósito: el nombre le advierte a quien la llama
    /// que tiene un secreto entre manos y que no debe mostrarlo, guardarlo ni copiarlo.
    ///
    /// # Return
    ///
    /// El texto de la maestra ya preparada.
    pub fn expose(&self) -> &str {
        self.secret.expose()
    }
}
