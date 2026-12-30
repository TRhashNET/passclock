//! # Uso
//!
//! ¿Qué es el código de recuperación?
//!
//! Es una credencial de la bóveda, como la contraseña maestra o la huella. La persona la guarda
//! fuera del móvil, y sirve para recuperar el acceso cuando se olvida la contraseña maestra.
//!
//! El código nace de acuerdo con los siguientes pasos:
//!
//! 1. El generador elige al azar 64 caracteres hexadecimales: del 0 al 9 y de la A a la F.
//! 2. Ese texto es el código de recuperación. Equivale a 32 bytes al azar, porque en hexadecimal
//!    cada byte se escribe con dos caracteres: el byte 10 es `0A`, y el 255, `FF`.
//!
//! Este módulo no lo genera: recibe el texto, comprueba que está bien escrito y lo guarda.

mod file;

use ctutils::CtEq;
use zeroize::Zeroizing;

use super::{Secret, SecretError};

/// # Uso
///
/// ¿Cuántos caracteres se piden para confirmar que el código se guardó?
///
/// Los 8 últimos: dos grupos de 4.
const CONFIRMATION_LENGTH: usize = 8;

/// # Uso
///
/// ¿Cuántos caracteres tiene un código de recuperación?
///
/// 64: son 32 bytes escritos en hexadecimal, y cada byte ocupa dos caracteres.
pub(crate) const RECOVERY_CODE_LENGTH: usize = 64;

/// # Uso
///
/// ¿Cómo se guarda el código de recuperación mientras se usa?
///
/// Dentro de un `Secret`, que lo borra de la memoria al soltarse y lo oculta al imprimirse. Está
/// siempre escrito de la misma forma: 64 caracteres, sin espacios y en mayúsculas.
#[derive(Debug)]
pub struct RecoveryCode {
    secret: Secret,
}

impl RecoveryCode {
    /// # Uso
    ///
    /// ¿Cómo se convierte un texto en un código de recuperación?
    ///
    /// El texto puede venir del generador, que acaba de crearlo, o de la persona, que lo carga del
    /// archivo o lo copia del papel. En los dos casos se siguen los mismos pasos:
    ///
    /// 1. Se protege el texto que llega, para que se borre de la memoria al terminar.
    /// 2. Se quitan los espacios y los saltos de línea, y las letras se pasan a mayúsculas. Eso
    ///    solo cambia la presentación: `0a3f 91bc` y `0A3F91BC` son el mismo código.
    /// 3. Se guarda como secreto.
    /// 4. Se comprueba que tiene 64 caracteres y que todos son hexadecimales.
    ///
    /// Que el texto esté bien escrito no significa que sea el código correcto. Eso solo se sabe al
    /// intentar abrir con él el candado de recuperación.
    ///
    /// # Parámetros
    ///
    /// - `value`: el texto del código, con o sin espacios y en mayúsculas o minúsculas.
    ///
    /// # Errores
    ///
    /// - [`SecretError::Empty`] si el texto está vacío o solo tiene espacios.
    /// - [`SecretError::InvalidRecoveryCode`] si no quedan 64 caracteres, o si alguno no es
    ///   hexadecimal (del 0 al 9 y de la A a la F).
    ///
    /// # Return
    ///
    /// El código de recuperación, ya comprobado y siempre escrito de la misma forma.
    pub fn new(value: String) -> Result<Self, SecretError> {
        // 1. Envolver el texto que llega, para que se borre de la memoria al terminar.
        let original: Zeroizing<String> = Zeroizing::new(value);

        // 2. Copiar el código sin espacios y en mayúsculas. Nunca es más largo que el original,
        //    así que cabe en el espacio reservado y no deja copias al crecer.
        let mut clean: String = String::with_capacity(original.len());
        for character in original.chars() {
            if !character.is_whitespace() {
                clean.push(character.to_ascii_uppercase());
            }
        }

        // 3. Guardarlo como secreto antes de comprobarlo, para que se borre aunque se rechace.
        let secret: Secret = Secret::new(clean)?;

        // 4. Comprobar que está bien escrito.
        let has_valid_length: bool = secret.expose().len() == RECOVERY_CODE_LENGTH;
        let has_valid_characters: bool = secret
            .expose()
            .chars()
            .all(|character: char| character.is_ascii_hexdigit());

        if !has_valid_length || !has_valid_characters {
            return Err(SecretError::InvalidRecoveryCode);
        }

        // 5. Devolver el código de recuperación.
        Ok(Self { secret })
    }

    /// # Uso
    ///
    /// ¿Cómo se sabe si la persona guardó su código de recuperación?
    ///
    /// Se le piden los 8 últimos caracteres, con el código ya oculto: para escribirlos tiene que
    /// mirar el archivo o el papel donde lo guardó. Se comprueban de acuerdo con los siguientes
    /// pasos:
    ///
    /// 1. Se protege lo que escribió y se pasa a mayúsculas, como está escrito el código.
    /// 2. Se toman los 8 últimos caracteres del código.
    /// 3. Se comparan en tiempo constante: se miran siempre todos los caracteres, para que lo que
    ///    tarda no diga cuántos coinciden.
    ///
    /// Se usa antes de crear la bóveda y antes de cambiar sus candados, para no dejar a nadie con un
    /// código que no tiene.
    ///
    /// # Parámetros
    ///
    /// - `value`: los 8 caracteres que escribió la persona, sin espacios y en mayúsculas o
    ///   minúsculas. Se entrega por valor.
    ///
    /// # Return
    ///
    /// `true` si coinciden con el final del código.
    pub fn confirm_saved(&self, value: String) -> bool {
        // 1. Envolver el texto que llega, para que se borre de la memoria al terminar.
        let mut typed: Zeroizing<String> = Zeroizing::new(value);
        typed.make_ascii_uppercase();

        // 2. Tomar los últimos caracteres del código. Hay que saltarse todos los anteriores: 64 - 8 = 56.
        let confirmation_start: usize = RECOVERY_CODE_LENGTH - CONFIRMATION_LENGTH;
        let expected: &str = &self.expose()[confirmation_start..];

        // 3. Compararlos en tiempo constante, como todo secreto.
        typed.as_bytes().ct_eq(expected.as_bytes()).to_bool()
    }

    /// # Uso
    ///
    /// ¿Cómo se lee el texto de un código de recuperación?
    ///
    /// Esta función lo presta. Lo necesitan el candado de recuperación, para sacar de él su llave,
    /// y la app, para enseñárselo a la persona cuando se crea.
    ///
    /// Se llama `expose` («exponer») a propósito: el nombre le advierte a quien la llama que tiene
    /// un secreto entre manos.
    ///
    /// # Return
    ///
    /// Los 64 caracteres del código, sin espacios, prestados.
    pub fn expose(&self) -> &str {
        self.secret.expose()
    }
}
