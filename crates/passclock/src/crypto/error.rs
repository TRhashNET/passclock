//! Errores de la criptografía del núcleo.

/// # Uso
///
/// ¿Por qué falló una operación criptográfica? Este enum lo dice: cada caso es un fallo distinto.
/// Ningún caso lleva una copia de la llave ni de los datos.
#[derive(Debug, PartialEq, Eq)]
pub(crate) enum CryptoError {
    /// El sistema operativo no pudo entregar bytes al azar, por ejemplo para el nonce.
    OsError(getrandom::Error),

    /// Los datos que se iban a cifrar pasan de 256 GiB, el máximo que XChaCha20-Poly1305 puede
    /// cifrar con un solo nonce.
    DataTooLong,

    /// No se pudo descifrar: la llave no es la correcta, o el bloque está incompleto o alguien lo
    /// modificó. No dice cuál de las dos cosas, a propósito: para el algoritmo son indistinguibles,
    /// y contarlo solo daría pistas a un atacante.
    DecryptionFailed,

    /// No se pudo derivar la llave de la maestra con Argon2id: un ajuste está fuera de rango, o la
    /// maestra pasa de 4 GiB. Con los ajustes fijos de passclock no debería ocurrir nunca; si
    /// ocurre, es un fallo del programa, no de la persona.
    KeyDerivationFailed(argon2::Error),

    /// Lo que salió de descifrar una cerradura no mide 32 bytes, así que no es una llave de la
    /// bóveda. passclock siempre guarda llaves de 32 bytes, así que no debería ocurrir nunca; si
    /// ocurre, es un fallo del programa, no de la persona.
    InvalidVaultKey,
}

/// Convierte el error del azar del sistema operativo en un [`CryptoError::OsError`], para que `?`
/// lo pueda devolver directamente.
impl From<getrandom::Error> for CryptoError {
    fn from(err: getrandom::Error) -> Self {
        CryptoError::OsError(err)
    }
}

/// Convierte el error de Argon2id en un [`CryptoError::KeyDerivationFailed`], para que `?` lo
/// pueda devolver directamente.
impl From<argon2::Error> for CryptoError {
    fn from(err: argon2::Error) -> Self {
        CryptoError::KeyDerivationFailed(err)
    }
}
