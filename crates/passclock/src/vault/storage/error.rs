//! # Uso
//!
//! ¿Qué puede fallar al guardar o abrir el archivo de la bóveda?
//!
//! Cada error es un motivo, y no lleva datos de la bóveda para que nunca pueda mostrar un secreto.

use std::io::ErrorKind;

/// # Uso
///
/// ¿Por qué no se pudo guardar o abrir la bóveda?
///
/// Cada variante es un motivo. Ninguna lleva datos de la bóveda, para que un error nunca pueda
/// mostrar un secreto.
#[derive(Debug, PartialEq, Eq)]
pub enum StorageError {
    /// No se pudo convertir el contenido de la bóveda a CBOR. Solo ocurre si el sistema se queda
    /// sin memoria para escribirlo.
    EncodeFailed,

    /// El cuerpo del archivo no se pudo leer: no es CBOR válido o no tiene la forma que espera
    /// esta versión. El archivo está dañado.
    DecodeFailed,

    /// No se pudo escribir el archivo en el disco: por ejemplo, porque falta permiso, porque el
    /// disco está lleno o porque otro programa lo tiene bloqueado. Guarda la clase de error que
    /// dio el sistema operativo.
    WriteFailed(ErrorKind),

    /// No se pudo leer el archivo del disco: por ejemplo, porque no existe, porque falta permiso
    /// o porque otro programa lo tiene bloqueado. Guarda la clase de error que dio el sistema
    /// operativo.
    ReadFailed(ErrorKind),

    /// Ya hay un archivo en la ruta donde se iba a crear una bóveda nueva. Se rechaza para no
    /// sustituir una bóveda que ya existe por una vacía.
    FileAlreadyExists,

    /// El archivo no es una bóveda de passclock: es más corto que la cabecera, no empieza por la
    /// marca `TRHN` o lleva una versión que passclock no ha escrito nunca.
    InvalidFile,

    /// La bóveda se guardó con una versión del formato más nueva que la de esta app. Hay que
    /// actualizar passclock para abrirla.
    IncompatibleVersion,
}
