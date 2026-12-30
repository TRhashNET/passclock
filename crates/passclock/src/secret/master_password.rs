//! # Uso
//!
//! ¿Qué es la contraseña maestra?
//!
//! Es la credencial de la bóveda que la persona sabe de memoria: con ella se abre el candado de
//! contraseña maestra. A diferencia de las contraseñas de las cuentas, se prepara antes de
//! guardarse, para que la misma contraseña maestra escrita en dos aparatos distintos dé siempre la
//! misma llave.

use icu_normalizer::ComposingNormalizerBorrowed;
use zeroize::Zeroizing;

use super::{Secret, SecretError};

/// # Uso
///
/// ¿Qué espacios se cambian por el espacio normal al preparar la contraseña maestra?
///
/// Los que Unicode 15 pone en la categoría «separador de espacio» (Zs), menos el espacio normal
/// (U+0020). Un teclado puede producir cualquiera de ellos, y en pantalla se parecen tanto al
/// normal que la persona no los distingue. Cambiarlos es lo que pide el perfil OpaqueString del
/// RFC 8265.
///
/// La lista es fija a propósito y no se le pide a una librería: Unicode a veces cambia la
/// categoría de un carácter que ya existe, y si la lista cambiara, las contraseñas maestras que
/// lleven ese carácter darían otra llave y dejarían de abrir su candado.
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

/// # Uso
///
/// ¿Cuántos caracteres tiene, como mínimo, una contraseña maestra?
///
/// Ocho. Según la decisión 0012, el chip impide probar contraseñas fuera del móvil, y este mínimo
/// frena a quien las prueba en él.
///
/// También se comprueba al abrir la bóveda. Si algún día sube, quien tenga una contraseña maestra
/// más corta dejará de poder entrar con ella, así que antes habrá que separar los dos momentos:
/// elegirla y escribirla para abrir.
pub const MIN_MASTER_PASSWORD_LENGTH: usize = 8;

/// # Uso
///
/// ¿Cómo se guarda la contraseña maestra mientras se usa?
///
/// Ya preparada, dentro de un `Secret`, que la borra de la memoria al soltarse y la oculta al
/// imprimirse.
#[derive(Debug)]
pub struct MasterPassword {
    secret: Secret,
}

impl MasterPassword {
    /// # Uso
    ///
    /// ¿Cómo se crea una contraseña maestra?
    ///
    /// A partir del texto que escribió la persona, que se prepara antes de guardarse con una
    /// versión reducida del perfil OpaqueString (RFC 8265). La preparación sigue estos pasos:
    ///
    /// 1. Se rechazan los caracteres de control.
    /// 2. Se cambian los espacios raros por el espacio normal.
    /// 3. Se aplica la forma de normalización NFC de Unicode, para que una «ñ» escrita en
    ///    cualquier teclado quede siempre igual.
    /// 4. Se comprueba que, ya preparada, tenga al menos [`MIN_MASTER_PASSWORD_LENGTH`] caracteres.
    ///
    /// Es la única forma de obtener una `MasterPassword`, así que ninguna puede quedar sin preparar
    /// ni ser más corta que el mínimo.
    ///
    ///
    /// # Parámetros
    ///
    /// - `value`: el texto de la contraseña maestra, tal como lo escribió la persona.
    ///
    /// # Errores
    ///
    /// - [`SecretError::ControlCharacter`] si el texto lleva caracteres de control, como el
    ///   tabulador o el salto de línea.
    /// - [`SecretError::Empty`] si, ya preparado, el texto está vacío o solo tiene espacios.
    /// - [`SecretError::TooShort`] si, ya preparado, el texto no llega a [`MIN_MASTER_PASSWORD_LENGTH`] caracteres.
    ///
    /// # Return
    ///
    /// La contraseña maestra preparada, lista para convertirse en llave.
    pub fn new(value: String) -> Result<Self, SecretError> {
        // 1. Envolver el texto antes de mirarlo, para que se borre de la memoria aunque se rechace.
        let original: Zeroizing<String> = Zeroizing::new(value);

        // 2. Rechazar los caracteres de control, como el tabulador o el salto de línea.
        if original
            .chars()
            .any(|character: char| character.is_control())
        {
            return Err(SecretError::ControlCharacter);
        }

        // 3. Cambiar cada espacio raro por el espacio normal. El resultado nunca es más largo que
        //    el original, porque cada espacio raro ocupa 2 o 3 bytes y el normal 1. Por eso cabe en
        //    el espacio reservado y no deja copias de la contraseña maestra al crecer.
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

        // 5. Guardarla como secreto, que además rechaza la contraseña maestra si quedó vacía o
        //    solo con espacios.
        let secret: Secret = Secret::new(normalized)?;

        // 6. Comprobar que cumple con la longitud mínima. Se cuentan caracteres y no bytes.
        let character_count: usize = secret.expose().chars().count();
        if character_count < MIN_MASTER_PASSWORD_LENGTH {
            return Err(SecretError::TooShort);
        }

        // 7. Devolver la contraseña maestra preparada.
        Ok(Self { secret })
    }

    /// # Uso
    ///
    /// ¿Cómo se lee el texto de la contraseña maestra ya preparada?
    ///
    /// Esta función lo presta. Lo necesita `derive_argon_key`, que da el primer paso para sacar de
    /// la contraseña maestra la llave de su candado.
    ///
    /// La función se llama `expose` («exponer») a propósito: el nombre le advierte a quien la llama
    /// que tiene un secreto entre manos y que no debe mostrarlo, guardarlo ni copiarlo.
    ///
    /// # Return
    ///
    /// El texto de la contraseña maestra ya preparada, prestado.
    pub fn expose(&self) -> &str {
        self.secret.expose()
    }
}
