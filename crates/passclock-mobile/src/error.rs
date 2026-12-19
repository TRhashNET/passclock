//! Errores que el puente devuelve a las apps.

use std::fmt;

use passclock::generator::{GeneratePasswordError, MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH};
use passclock::secret::SecretError;
use passclock::vault::{CryptoError, ItemError, ItemField, SiteError, StorageError, VaultError};

/// Errores que el puente devuelve a las apps. En Kotlin llegan como `MobileException`.
#[derive(Debug, uniffi::Error)]
pub enum MobileError {
    // --------------------
    // | ERRORES GENERALES|
    // --------------------
    /// La bóveda no se puede usar porque otro hilo falló mientras la estaba usando.
    /// Esto no debería pasar nunca, pero si pasa, la app puede avisar al usuario y reiniciar la bóveda.
    VaultUnavailableError,

    /// El sistema operativo no pudo entregar los bytes aleatorios que hacían falta.
    SystemError,

    // -----------------------------------
    // | ERRORES PARA ITEMS (ITEM ERRORS)|
    // -----------------------------------
    /// No hay ningún elemento con ese identificador en la bóveda.
    ItemNotFoundError,

    /// El nombre del elemento es demasiado corto.
    ItemNameTooShortError,

    /// El texto recibido no es un identificador de elemento válido.
    InvalidItemIdError,

    // ------------------------------------------
    // | ERRORES DE CONTRASEÑA (PASSWORD ERRORS)|
    // ------------------------------------------
    //
    // Error de longitud de contraseña
    InvalidPasswordLengthError,

    // Error de generacion (sistema) de contraseña
    PasswordGenerationError,

    // ---------------------------------
    // | ERRORES DE SITIO (SITE ERRORS)|
    // ---------------------------------
    //
    /// El sitio no es un nombre de web ni una IP: tiene espacios, caracteres prohibidos o está
    /// vacío.
    InvalidSiteNameError,

    /// El sitio parece una dirección IP, pero está mal escrita.
    InvalidIpAddressError,

    /// El sitio no tiene dominio registrable, como `localhost`.
    InvalidDomainError,

    /// La dirección del sitio no empieza por `http` ni por `https`.
    InvalidSchemeError,

    /// El identificador de la app no cumple las reglas de su plataforma.
    InvalidPlatformIdentifierError,

    // ---------------------------------------
    // | ERRORES DE SECRETOS (SECRET ERRORS) |
    // ---------------------------------------
    /// Un secreto está vacío o solo tiene espacios. Hoy el único secreto es la contraseña de una
    /// cuenta.
    EmptySecretError,

    /// La contraseña maestra lleva caracteres de control, como el tabulador o el salto de línea.
    ControlCharacterError,

    // ------------------------------------------
    // | ERRORES DEL ARCHIVO (STORAGE ERRORS)   |
    // ------------------------------------------
    /// La credencial no abre la bóveda. También sale si alguien modificó el archivo: el cifrado no
    /// puede distinguir los dos casos, y lo normal es que la maestra esté mal escrita.
    InvalidCredentialError,

    /// El archivo de la bóveda está dañado, o no es una bóveda de passclock.
    InvalidVaultFileError,

    /// La bóveda es de una versión de passclock más nueva que esta app.
    IncompatibleVersionError,

    /// Ya existe una bóveda en esa ruta, y crear otra la sustituiría.
    VaultAlreadyExistsError,

    /// No se pudo leer o escribir el archivo de la bóveda en el disco.
    DiskError,
}

/// Implementación de `Display` para `MobileError`, para que se pueda mostrar un mensaje de error legible.
impl fmt::Display for MobileError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            MobileError::VaultUnavailableError => write!(
                f,
                "La bóveda no está disponible por un error interno. Cierra la app y vuelve a abrirla."
            ),
            MobileError::SystemError => write!(f, "Error del sistema. Intenta de nuevo."),
            MobileError::ItemNotFoundError => {
                write!(f, "Ese elemento ya no existe en la bóveda.")
            }
            MobileError::ItemNameTooShortError => {
                write!(f, "El nombre debe tener al menos 3 caracteres.")
            }
            MobileError::InvalidItemIdError => {
                write!(f, "El identificador del elemento no es válido.")
            }
            MobileError::InvalidPasswordLengthError => write!(
                f,
                "La longitud de la contraseña debe estar entre {} y {} caracteres.",
                MIN_PASSWORD_LENGTH, MAX_PASSWORD_LENGTH
            ),
            MobileError::PasswordGenerationError => write!(
                f,
                "Error del sistema al generar la contraseña. Intenta de nuevo."
            ),
            MobileError::InvalidSiteNameError => write!(
                f,
                "La dirección del sitio no es válida: revisa que no tenga espacios ni esté vacía."
            ),
            MobileError::InvalidIpAddressError => write!(f, "La dirección IP está mal escrita."),
            MobileError::InvalidDomainError => write!(
                f,
                "La dirección no tiene un dominio válido, como ejemplo.com."
            ),
            MobileError::InvalidSchemeError => write!(
                f,
                "Solo se aceptan direcciones web que empiecen por http o https."
            ),
            MobileError::InvalidPlatformIdentifierError => {
                write!(f, "El identificador de la app no es válido.")
            }
            MobileError::EmptySecretError => {
                write!(f, "El secreto no puede estar vacío ni tener solo espacios.")
            }
            MobileError::ControlCharacterError => write!(
                f,
                "La contraseña maestra no puede tener caracteres de control, como el tabulador."
            ),
            MobileError::InvalidCredentialError => {
                write!(f, "La contraseña maestra no es correcta.")
            }
            MobileError::InvalidVaultFileError => {
                write!(f, "El archivo de la bóveda está dañado.")
            }
            MobileError::IncompatibleVersionError => write!(
                f,
                "Esta bóveda es de una versión más nueva de passclock. Actualiza la app para abrirla."
            ),
            MobileError::VaultAlreadyExistsError => {
                write!(f, "Ya existe una bóveda en este aparato.")
            }
            MobileError::DiskError => {
                write!(f, "No se pudo leer o escribir la bóveda en el disco.")
            }
        }
    }
}

/// Implementación de `From<GeneratePasswordError>` para `MobileError`, para traducir los errores
/// del generador de contraseñas a errores que el puente pueda devolver a las apps.
impl From<GeneratePasswordError> for MobileError {
    fn from(error: GeneratePasswordError) -> Self {
        match error {
            GeneratePasswordError::InvalidLength(_) => MobileError::InvalidPasswordLengthError,
            GeneratePasswordError::OsError(_) => MobileError::PasswordGenerationError,
            GeneratePasswordError::TooManyRejections => MobileError::PasswordGenerationError,
        }
    }
}

/// Traduce los errores del sitio a errores que el puente pueda devolver a las apps.
impl From<SiteError> for MobileError {
    fn from(error: SiteError) -> Self {
        match error {
            SiteError::InvalidName => MobileError::InvalidSiteNameError,
            SiteError::InvalidIpAddress => MobileError::InvalidIpAddressError,
            SiteError::InvalidDomain => MobileError::InvalidDomainError,
            SiteError::InvalidScheme => MobileError::InvalidSchemeError,
            SiteError::InvalidPlatformIdentifier => MobileError::InvalidPlatformIdentifierError,
        }
    }
}

/// Traduce los errores de un elemento (ITEM) a errores que el puente pueda devolver a las apps.
impl From<ItemError> for MobileError {
    fn from(error: ItemError) -> Self {
        match error {
            ItemError::FieldTooShort(ItemField::Name) => MobileError::ItemNameTooShortError,
            ItemError::InvalidItemId => MobileError::InvalidItemIdError,
        }
    }
}

/// Traduce los errores de la bóveda a errores que el puente pueda devolver a las apps.
impl From<VaultError> for MobileError {
    fn from(error: VaultError) -> Self {
        match error {
            VaultError::OsError(_) => MobileError::SystemError,
            VaultError::ItemNotFound(_) => MobileError::ItemNotFoundError,
            VaultError::InvalidItem(item_error) => MobileError::from(item_error),
            VaultError::CryptoFailed(crypto_error) => MobileError::from(crypto_error),
            VaultError::StorageFailed(storage_error) => MobileError::from(storage_error),
        }
    }
}

/// # Uso
///
/// ¿Cómo llega a las apps el error de un secreto? Con esta traducción, que convierte cada
/// [`SecretError`] del núcleo en el error del puente que le corresponde. Gracias a ella, el `?`
/// del puente hace la conversión solo.
impl From<SecretError> for MobileError {
    fn from(error: SecretError) -> Self {
        match error {
            SecretError::Empty => MobileError::EmptySecretError,
            SecretError::ControlCharacter => MobileError::ControlCharacterError,
        }
    }
}

/// # Uso
///
/// ¿Cómo llega a las apps un error del cifrado? Con esta traducción, que agrupa los casos de
/// [`CryptoError`] según lo que puede hacer la persona.
impl From<CryptoError> for MobileError {
    fn from(error: CryptoError) -> Self {
        match error {
            CryptoError::DecryptionFailed => MobileError::InvalidCredentialError,
            CryptoError::InvalidVaultKey
            | CryptoError::KeyDerivationFailed(_)
            | CryptoError::NoCredentialMatch
            | CryptoError::SettingsTooHigh => MobileError::InvalidVaultFileError,
            CryptoError::OsError(_) | CryptoError::DataTooLong => MobileError::SystemError,
        }
    }
}

/// # Uso
///
/// ¿Cómo llega a las apps un error del archivo? Con esta traducción, que agrupa los casos de
/// [`StorageError`] según lo que puede hacer la persona.
impl From<StorageError> for MobileError {
    fn from(error: StorageError) -> Self {
        match error {
            StorageError::InvalidFile | StorageError::DecodeFailed => {
                MobileError::InvalidVaultFileError
            }
            StorageError::IncompatibleVersion => MobileError::IncompatibleVersionError,
            StorageError::FileAlreadyExists => MobileError::VaultAlreadyExistsError,
            StorageError::ReadFailed(_) | StorageError::WriteFailed(_) => MobileError::DiskError,
            StorageError::EncodeFailed => MobileError::SystemError,
        }
    }
}
