//! # Uso
//!
//! ¿Cómo cruzan las cuentas entre las apps y el núcleo?
//!
//! Con los DTO de este módulo, uno por operación, con sus traducciones.

mod service;

use passclock::secret::Password;
use passclock::vault;

use crate::MobileError;

use service::Service;

// --------------------------
// |  CREACIÓN DE CUENTAS   |
// --------------------------

/// # Uso
///
/// ¿Qué manda la app para crear una cuenta?
///
/// Este DTO: su servicio, su usuario y su contraseña. En Kotlin es la *data class*
/// `CreateAccountDto`.
#[derive(uniffi::Record)]
pub struct CreateAccountDto {
    /// El servicio de la cuenta: web o app.
    pub service: Service,
    /// El nombre de usuario de la cuenta.
    pub username: String,
    /// La contraseña de la cuenta.
    pub password: String,
}

impl TryFrom<CreateAccountDto> for vault::CreateAccountDto {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierten los datos de una cuenta que manda la app en los del núcleo?
    ///
    /// Se traducen de acuerdo con los siguientes pasos:
    ///
    /// 1. Se traduce el servicio, que el núcleo valida.
    /// 2. Se protege la contraseña, que el núcleo rechaza si está vacía.
    /// 3. Se arman los datos de la cuenta del núcleo.
    ///
    /// # Parámetros
    ///
    /// - `input`: los datos de la cuenta tal como los manda la app.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] del servicio, si el servicio no es válido.
    /// - [`MobileError::EmptySecretError`] si la contraseña está vacía o solo tiene espacios.
    ///
    /// # Return
    ///
    /// Los datos de la cuenta del núcleo.
    fn try_from(input: CreateAccountDto) -> Result<Self, Self::Error> {
        // 1. Traducir el servicio: el núcleo lo valida, y el `?` convierte su error en
        //    MobileError.
        let service: vault::Service = input.service.try_into()?;

        // 2. Proteger la contraseña: el núcleo la rechaza si está vacía o solo tiene espacios, y
        //    el `?` convierte su error en MobileError. Se mueve dentro de un Password, sin
        //    copiarse.
        let password: Password = Password::new(input.password)?;

        // 3. Armar los datos de la cuenta del núcleo.
        Ok(Self {
            service,
            username: input.username.into(),
            password,
        })
    }
}

// -------------------
// |  LISTAR CUENTAS |
// -------------------

/// # Uso
///
/// ¿Qué muestra la lista de una cuenta?
///
/// Su servicio y su usuario, nunca la contraseña. En Kotlin es la *data class* `ListAccountDto`.
#[derive(uniffi::Record)]
pub struct ListAccountDto {
    /// El servicio de la cuenta: qué es y su texto.
    pub service: Service,
    /// Nombre de usuario o correo de la cuenta.
    pub username: String,
}

impl From<&vault::Account> for ListAccountDto {
    /// # Uso
    ///
    /// ¿Cómo se convierte una cuenta del núcleo en lo que muestra la lista?
    ///
    /// Se traduce su servicio y se copia su usuario. La contraseña no se toca.
    ///
    /// # Parámetros
    ///
    /// - `account`: la cuenta del núcleo, prestada.
    ///
    /// # Return
    ///
    /// Lo que la lista muestra de la cuenta.
    fn from(account: &vault::Account) -> Self {
        // 1. Traducir el servicio.
        let service: Service = account.service().into();

        // 2. Armar lo que ve la lista, con una copia del usuario. La contraseña no se toca.
        Self {
            service,
            username: account.username().to_string(),
        }
    }
}

// --------------------
// |  VER UNA CUENTA  |
// --------------------

/// # Uso
///
/// ¿Qué muestra de una cuenta la pantalla de detalle?
///
/// Su servicio y su usuario. Nunca la contraseña, que sale por su propio método. En Kotlin es la
/// *data class* `GetAccountDto`.
#[derive(uniffi::Record)]
pub struct GetAccountDto {
    /// El servicio de la cuenta: qué es y su texto.
    pub service: Service,
    /// Nombre de usuario o correo de la cuenta.
    pub username: String,
}

impl From<&vault::Account> for GetAccountDto {
    /// # Uso
    ///
    /// ¿Cómo se convierte una cuenta del núcleo en lo que muestra el detalle?
    ///
    /// Se traduce su servicio y se copia su usuario. La contraseña no se toca.
    ///
    /// # Parámetros
    ///
    /// - `account`: la cuenta del núcleo, prestada.
    ///
    /// # Return
    ///
    /// Lo que el detalle muestra de la cuenta.
    fn from(account: &vault::Account) -> Self {
        // 1. Traducir el servicio.
        let service: Service = account.service().into();

        // 2. Armar lo que ve el detalle, con una copia del usuario. La contraseña no se toca.
        Self {
            service,
            username: account.username().to_string(),
        }
    }
}

// -----------------------
// |  EDITAR UNA CUENTA  |
// -----------------------

/// # Uso
///
/// ¿Qué manda la app para editar una cuenta?
///
/// Este DTO, en el que cada campo es opcional: `None` (en Kotlin, `null`) significa «no lo
/// cambies» y `Some` trae el valor nuevo. Así, editar solo el usuario no obliga a mandar la
/// contraseña otra vez desde la app. En Kotlin es la *data class* `UpdateAccountDto`.
#[derive(uniffi::Record)]
pub struct UpdateAccountDto {
    /// Servicio nuevo, o `None` para dejar el que tiene.
    pub service: Option<Service>,
    /// Usuario o correo nuevo, o `None` para dejar el que tiene. Un texto vacío lo deja vacío.
    pub username: Option<String>,
    /// Contraseña nueva, o `None` para dejar la que tiene.
    pub password: Option<String>,
}

impl TryFrom<UpdateAccountDto> for vault::UpdateAccountDto {
    type Error = MobileError;

    /// # Uso
    ///
    /// ¿Cómo se convierten los cambios de una cuenta que manda la app en los del núcleo?
    ///
    /// Se traduce cada campo que llegó y se dejan en `None` los que no llegaron.
    ///
    /// # Parámetros
    ///
    /// - `input`: los cambios de la cuenta tal como los manda la app.
    ///
    /// # Errores
    ///
    /// - El [`MobileError`] del servicio, si llega un servicio nuevo y no es válido.
    /// - [`MobileError::EmptySecretError`] si llega una contraseña nueva vacía o solo con espacios.
    ///
    /// # Return
    ///
    /// Los cambios de la cuenta del núcleo.
    fn try_from(input: UpdateAccountDto) -> Result<Self, Self::Error> {
        // 1. Traducir el servicio, si llegó uno nuevo: el núcleo lo valida y puede rechazarlo.
        let service: Option<vault::Service> = match input.service {
            Some(service) => Some(service.try_into()?),
            None => None,
        };

        // 2. Traducir el usuario, si llegó uno nuevo.
        let username = input.username.map(|username| username.into());

        // 3. Proteger la contraseña, si llegó una nueva: el núcleo la rechaza si está vacía o
        //    solo tiene espacios. Se mueve dentro de un Password, sin copiarse.
        let password: Option<Password> = match input.password {
            Some(password) => Some(Password::new(password)?),
            None => None,
        };

        // 4. Armar los cambios del núcleo.
        Ok(Self {
            service,
            username,
            password,
        })
    }
}

// ----------------------------
// |  SECRETOS DE UNA CUENTA  |
// ----------------------------

/// # Uso
///
/// ¿Qué muestra la app al pulsar el ojo de una cuenta?
///
/// Sus secretos: hoy, la contraseña. En Kotlin es la *data class* `ExposeAccountDto`.
#[derive(uniffi::Record)]
pub struct ExposeAccountDto {
    /// La contraseña de la cuenta, en claro.
    pub password: String,
}

impl From<&vault::Account> for ExposeAccountDto {
    /// # Uso
    ///
    /// ¿Cómo se sacan los secretos de una cuenta del núcleo para entregarlos a la app?
    ///
    /// Se expone la contraseña y se copia. Es el único lugar del puente que expone la contraseña.
    /// La copia que sale hacia la app ya no se borra de la memoria al soltarse (decisión 0006);
    /// por eso solo se pide al pulsar el ojo.
    ///
    /// # Parámetros
    ///
    /// - `account`: la cuenta del núcleo, prestada.
    ///
    /// # Return
    ///
    /// Los secretos de la cuenta, en claro.
    fn from(account: &vault::Account) -> Self {
        // 1. Exponer la contraseña: el núcleo la presta como texto, sin copiarla.
        let password: &str = account.password().expose();

        // 2. Copiarla para la app: esta es la copia que cruza a Kotlin.
        Self {
            password: password.to_string(),
        }
    }
}
