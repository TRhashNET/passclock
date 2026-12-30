//! # Uso
//!
//! ¿Qué errores puede dar la criptografía del núcleo?
//!
//! Los de `CryptoError`, el enum de este módulo, junto con las conversiones que permiten
//! devolverlos con `?`.

/// # Uso
///
/// ¿Por qué falló una operación criptográfica?
///
/// Cada caso de este enum es un fallo distinto. Ninguno lleva una copia de la llave ni de los
/// datos.
#[derive(Debug, PartialEq, Eq)]
pub enum CryptoError {
    /// El sistema operativo no pudo entregar bytes al azar, por ejemplo para el nonce.
    OsError(getrandom::Error),

    /// Los datos que se iban a cifrar pasan de 256 GiB, el máximo que XChaCha20-Poly1305 puede
    /// cifrar con un solo nonce.
    DataTooLong,

    /// No se pudo descifrar: la llave no es la correcta, o el bloque está incompleto o alguien lo
    /// modificó. No dice cuál de las dos cosas, a propósito: para el algoritmo son indistinguibles,
    /// y contarlo solo daría pistas a un atacante.
    DecryptionFailed,

    /// No se pudo derivar la llave de la contraseña maestra con Argon2id: un ajuste está por
    /// debajo del mínimo de Argon2id, o la contraseña maestra pasa de 4 GiB. passclock nunca
    /// escribe ajustes así; si ocurre, el archivo está dañado.
    KeyDerivationFailed(argon2::Error),

    /// Unos bytes que se iban a convertir en llave no miden 32. Pasaría si lo que sale de
    /// descifrar un candado no fuera una llave de la bóveda. passclock siempre guarda llaves de 32
    /// bytes, así que no debería ocurrir nunca; si ocurre, es un fallo del programa, no de la
    /// persona.
    InvalidKey,

    /// La bóveda no tiene ningún candado del mismo tipo que la credencial presentada.
    NoCredentialMatch,

    /// Los ajustes de Argon2id de un candado pasan del tope que acepta passclock. passclock
    /// nunca los escribe así, de modo que el archivo está dañado. Se comprueba antes de calcular
    /// nada, porque con ajustes enormes Argon2id pediría más memoria de la que tiene el aparato y
    /// la app se cerraría.
    SettingsTooHigh,

    /// La llave del chip ya no existe o quedó inutilizada, así que el candado que depende de ella
    /// no se volverá a abrir. Reintentar no sirve: hay que entrar con otra credencial y rehacer el
    /// candado. Pasa, por ejemplo, con el de la huella cuando se añade una huella nueva al móvil.
    ChipKeyLost,

    /// El chip no pudo hacer el cálculo esta vez. Se puede volver a intentar.
    ChipFailed,
}

/// # Uso
///
/// ¿Cómo se devuelve con `?` un fallo del azar del sistema operativo?
///
/// Esta conversión lo envuelve en un [`CryptoError::OsError`], así que `?` lo devuelve
/// directamente, sin un `match` en cada llamada.
impl From<getrandom::Error> for CryptoError {
    fn from(err: getrandom::Error) -> Self {
        CryptoError::OsError(err)
    }
}

/// # Uso
///
/// ¿Cómo se devuelve con `?` un fallo de Argon2id?
///
/// Esta conversión lo envuelve en un [`CryptoError::KeyDerivationFailed`], así que `?` lo
/// devuelve directamente, sin un `match` en cada llamada.
impl From<argon2::Error> for CryptoError {
    fn from(err: argon2::Error) -> Self {
        CryptoError::KeyDerivationFailed(err)
    }
}
