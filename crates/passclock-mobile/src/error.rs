//! Errores que el puente devuelve a las apps.

use std::fmt;

use passclock::generator::{GeneratorError, MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH};
use passclock::secret::SecretError;
use passclock::vault::{
    CryptoError, FileError, ServiceError, VaultEntryError, VaultEntryField, VaultError,
};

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

    // -----------------------------------------
    // | ERRORES DE ENTRADAS (ENTRY ERRORS)    |
    // -----------------------------------------
    /// No hay ninguna entrada con ese identificador en la bóveda.
    EntryNotFoundError,

    /// El nombre de la entrada es demasiado corto.
    EntryNameTooShortError,

    /// El texto recibido no es un identificador de entrada válido.
    InvalidEntryIdError,

    // ------------------------------------------
    // | ERRORES DE CONTRASEÑA (PASSWORD ERRORS)|
    // ------------------------------------------
    //
    // Error de longitud de contraseña
    InvalidPasswordLengthError,

    // Error de generacion (sistema) de contraseña
    PasswordGenerationError,

    // -----------------------------------------
    // | ERRORES DE SERVICIO (SERVICE ERRORS)  |
    // -----------------------------------------
    //
    /// El servicio no es un nombre de web ni una IP: tiene espacios, caracteres prohibidos o está
    /// vacío.
    InvalidServiceNameError,

    /// El servicio parece una dirección IP, pero está mal escrita.
    InvalidIpAddressError,

    /// El servicio no tiene dominio registrable, como `localhost`.
    InvalidDomainError,

    /// La dirección del servicio no empieza por `http` ni por `https`.
    InvalidSchemeError,

    /// El identificador de la app no cumple las reglas de su plataforma.
    InvalidPlatformIdentifierError,

    // ---------------------------------------
    // | ERRORES DE SECRETOS (SECRET ERRORS) |
    // ---------------------------------------
    /// Un secreto está vacío o solo tiene espacios: la contraseña de una cuenta o la contraseña
    /// maestra.
    EmptySecretError,

    /// La contraseña maestra lleva caracteres de control, como el tabulador o el salto de línea.
    ControlCharacterError,

    /// La contraseña maestra tiene menos caracteres de los permitidos.
    SecretTooShortError,

    /// El código de recuperación está mal escrito: no tiene 64 caracteres, o alguno no es válido.
    InvalidRecoveryCodeError,

    /// El archivo que se cargó no es un archivo de recuperación de PassClock.
    InvalidRecoveryFileError,

    /// El archivo de recuperación tiene una versión que esta app no sabe leer.
    IncompatibleRecoveryFileError,

    // ---------------------------------------
    // | ERRORES DE CANDADOS (LOCK ERRORS)   |
    // ---------------------------------------
    /// La bóveda no tiene ningún candado que se abra con esa credencial. Pasa, por ejemplo, al
    /// querer entrar con la huella sin haberla activado.
    LockNotFoundError,

    /// La bóveda ya tiene un candado de ese tipo.
    LockAlreadyExistsError,

    /// Se quiso quitar un candado obligatorio.
    LockRequiredError,

    /// La llave del chip ya no existe o quedó inutilizada. Hay que entrar con otra credencial y
    /// rehacer el candado.
    ChipKeyLostError,

    /// El chip no pudo hacer el cálculo esta vez. Se puede volver a intentar.
    ChipFailedError,

    // ------------------------------------------
    // | ERRORES DEL ARCHIVO (FILE ERRORS)      |
    // ------------------------------------------
    /// La credencial no abre la bóveda. También sale si alguien modificó el archivo: el cifrado no
    /// puede distinguir los dos casos, y lo normal es que la contraseña maestra esté mal escrita.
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
            MobileError::EntryNotFoundError => {
                write!(f, "Esa entrada ya no existe en la bóveda.")
            }
            MobileError::EntryNameTooShortError => {
                write!(f, "El nombre debe tener al menos 3 caracteres.")
            }
            MobileError::InvalidEntryIdError => {
                write!(f, "El identificador de la entrada no es válido.")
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
            MobileError::InvalidServiceNameError => write!(
                f,
                "La dirección del servicio no es válida: revisa que no tenga espacios ni esté vacía."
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
                "La contraseña maestra no puede tener caracteres invisibles, como tabuladores o saltos de línea."
            ),
            MobileError::SecretTooShortError => {
                write!(f, "La contraseña maestra es demasiado corta.")
            }
            MobileError::InvalidRecoveryCodeError => {
                write!(f, "El código de recuperación está mal escrito.")
            }
            MobileError::InvalidRecoveryFileError => {
                write!(f, "El archivo no es un archivo de recuperación.")
            }
            MobileError::IncompatibleRecoveryFileError => {
                write!(
                    f,
                    "Esta app no sabe leer esa versión del archivo de recuperación."
                )
            }
            MobileError::LockNotFoundError => {
                write!(f, "La bóveda no se abre con ese tipo de credencial.")
            }
            MobileError::LockAlreadyExistsError => {
                write!(f, "La bóveda ya tiene un candado de ese tipo.")
            }
            MobileError::LockRequiredError => write!(f, "Ese candado no se puede quitar."),
            MobileError::ChipKeyLostError => write!(f, "La llave del chip ya no existe."),
            MobileError::ChipFailedError => write!(f, "El chip no pudo hacer el cálculo."),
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
                write!(f, "Ya existe una bóveda en este dispositivo.")
            }
            MobileError::DiskError => {
                write!(f, "No se pudo leer o escribir la bóveda en el disco.")
            }
        }
    }
}

/// Implementación de `From<GeneratorError>` para `MobileError`, para traducir los errores
/// del generador de contraseñas a errores que el puente pueda devolver a las apps.
impl From<GeneratorError> for MobileError {
    fn from(error: GeneratorError) -> Self {
        match error {
            GeneratorError::InvalidLength(_) => MobileError::InvalidPasswordLengthError,
            GeneratorError::OsError(_) => MobileError::PasswordGenerationError,
            GeneratorError::TooManyRejections => MobileError::PasswordGenerationError,
        }
    }
}

/// # Uso
///
/// ¿Cómo llega a las apps el error de un servicio? Con esta traducción, que convierte cada
/// [`ServiceError`] del núcleo en el error del puente que le corresponde.
impl From<ServiceError> for MobileError {
    fn from(error: ServiceError) -> Self {
        match error {
            ServiceError::InvalidName => MobileError::InvalidServiceNameError,
            ServiceError::InvalidIpAddress => MobileError::InvalidIpAddressError,
            ServiceError::InvalidDomain => MobileError::InvalidDomainError,
            ServiceError::InvalidScheme => MobileError::InvalidSchemeError,
            ServiceError::InvalidPlatformIdentifier => MobileError::InvalidPlatformIdentifierError,
        }
    }
}

/// # Uso
///
/// ¿Cómo llega a las apps el error de una entrada? Con esta traducción, que convierte cada
/// [`VaultEntryError`] del núcleo en el error del puente que le corresponde.
impl From<VaultEntryError> for MobileError {
    fn from(error: VaultEntryError) -> Self {
        match error {
            VaultEntryError::FieldTooShort(VaultEntryField::Name) => {
                MobileError::EntryNameTooShortError
            }
            VaultEntryError::InvalidVaultEntryId => MobileError::InvalidEntryIdError,
        }
    }
}

/// # Uso
///
/// ¿Cómo llega a las apps un error de la bóveda? Con esta traducción, que convierte cada
/// [`VaultError`] del núcleo en el error del puente que le corresponde. Los que traen dentro el
/// error de otra pieza se traducen con la traducción de esa pieza.
impl From<VaultError> for MobileError {
    fn from(error: VaultError) -> Self {
        match error {
            VaultError::OsError(_) => MobileError::SystemError,
            VaultError::EntryNotFound(_) => MobileError::EntryNotFoundError,
            VaultError::InvalidEntry(entry_error) => MobileError::from(entry_error),
            VaultError::CryptoFailed(crypto_error) => MobileError::from(crypto_error),
            VaultError::FileFailed(file_error) => MobileError::from(file_error),
            VaultError::LockAlreadyExists => MobileError::LockAlreadyExistsError,
            VaultError::LockRequired => MobileError::LockRequiredError,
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
            SecretError::TooShort => MobileError::SecretTooShortError,
            SecretError::InvalidRecoveryCode => MobileError::InvalidRecoveryCodeError,
            SecretError::InvalidRecoveryFile => MobileError::InvalidRecoveryFileError,
            SecretError::IncompatibleVersionRecoveryFile => {
                MobileError::IncompatibleRecoveryFileError
            }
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
            CryptoError::InvalidKey
            | CryptoError::KeyDerivationFailed(_)
            | CryptoError::SettingsTooHigh => MobileError::InvalidVaultFileError,
            CryptoError::OsError(_) | CryptoError::DataTooLong => MobileError::SystemError,
            CryptoError::NoCredentialMatch => MobileError::LockNotFoundError,
            CryptoError::ChipKeyLost => MobileError::ChipKeyLostError,
            CryptoError::ChipFailed => MobileError::ChipFailedError,
        }
    }
}

/// # Uso
///
/// ¿Cómo llega a las apps un error del archivo? Con esta traducción, que agrupa los casos de
/// [`FileError`] según lo que puede hacer la persona.
impl From<FileError> for MobileError {
    fn from(error: FileError) -> Self {
        match error {
            FileError::InvalidFormat | FileError::DecodeFailed => {
                MobileError::InvalidVaultFileError
            }
            FileError::IncompatibleVersion => MobileError::IncompatibleVersionError,
            FileError::AlreadyExists => MobileError::VaultAlreadyExistsError,
            FileError::ReadFailed(_) | FileError::WriteFailed(_) => MobileError::DiskError,
            FileError::EncodeFailed => MobileError::SystemError,
        }
    }
}
