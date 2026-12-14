//! Las cuentas tal como cruzan entre las apps y el núcleo, con sus traducciones.

use passclock::secret::Password;
use passclock::vault;

use super::site::Site;
use crate::MobileError;

// --------------------------
// |  CREACIÓN DE CUENTAS   |
// --------------------------

/// Los datos para crear una cuenta.
#[derive(uniffi::Record)]
pub struct CreateAccountDto {
    /// El sitio de la cuenta: web o app.
    pub site: Site,
    /// El nombre de usuario de la cuenta.
    pub username: String,
    /// La contraseña de la cuenta.
    pub password: String,
}

/// Traduce los datos de una cuenta a los del núcleo.
///
/// # Errors
///
/// - El [`MobileError`] del sitio, si el sitio no es válido.
/// - [`MobileError::EmptySecretError`] si la contraseña está vacía o solo tiene espacios.
impl TryFrom<CreateAccountDto> for vault::CreateAccountDto {
    type Error = MobileError;

    fn try_from(input: CreateAccountDto) -> Result<Self, Self::Error> {
        // 1. Traducir el sitio: el núcleo lo valida, y el `?` convierte su error en MobileError.
        let site: vault::Site = input.site.try_into()?;

        // 2. Proteger la contraseña: el núcleo la rechaza si está vacía o solo tiene espacios, y
        // el `?` convierte su error en MobileError. Se mueve dentro de un Password, sin copiarse.
        let password: Password = Password::new(input.password)?;

        // 3. Armar los datos de la cuenta del núcleo.
        Ok(Self {
            site,
            username: input.username.into(),
            password,
        })
    }
}

// -------------------
// |  LISTAR CUENTAS |
// -------------------

/// Lo que la lista muestra de una cuenta: su sitio y su usuario, nunca la contraseña. En
/// Kotlin es la *data class* `ListAccountDto`.
#[derive(uniffi::Record)]
pub struct ListAccountDto {
    /// El sitio o la app de la cuenta: qué es y su texto.
    pub site: Site,
    /// Nombre de usuario o correo de la cuenta.
    pub username: String,
}

/// Traduce una cuenta del núcleo a lo que muestra la lista: su sitio y su usuario, sin la
/// contraseña.
impl From<&vault::Account> for ListAccountDto {
    fn from(account: &vault::Account) -> Self {
        // 1. Traducir el sitio.
        let site: Site = account.site().into();

        // 2. Armar lo que ve la lista, con una copia del usuario. La contraseña no se toca.
        Self {
            site,
            username: account.username().to_string(),
        }
    }
}

// --------------------
// |  VER UNA CUENTA  |
// --------------------

/// Lo que la pantalla de detalle muestra de una cuenta: su sitio y su usuario. Nunca la
/// contraseña, que sale por su propio método. En Kotlin es la *data class* `GetAccountDto`.
#[derive(uniffi::Record)]
pub struct GetAccountDto {
    /// El sitio o la app de la cuenta: qué es y su texto.
    pub site: Site,
    /// Nombre de usuario o correo de la cuenta.
    pub username: String,
}

/// Traduce una cuenta del núcleo a lo que muestra el detalle: su sitio y su usuario, sin la
/// contraseña.
impl From<&vault::Account> for GetAccountDto {
    fn from(account: &vault::Account) -> Self {
        // 1. Traducir el sitio.
        let site: Site = account.site().into();

        // 2. Armar lo que ve el detalle, con una copia del usuario. La contraseña no se toca.
        Self {
            site,
            username: account.username().to_string(),
        }
    }
}

// -----------------------
// |  EDITAR UNA CUENTA  |
// -----------------------

/// Los cambios que manda la app para editar una cuenta. Cada campo es opcional: `None` (en
/// Kotlin, `null`) significa «no lo cambies» y `Some` trae el valor nuevo.
///
/// Así, editar solo el usuario no obliga a mandar la contraseña otra vez desde la app.
#[derive(uniffi::Record)]
pub struct UpdateAccountDto {
    /// Sitio nuevo, o `None` para dejar el que tiene.
    pub site: Option<Site>,
    /// Usuario o correo nuevo, o `None` para dejar el que tiene. Un texto vacío lo deja vacío.
    pub username: Option<String>,
    /// Contraseña nueva, o `None` para dejar la que tiene.
    pub password: Option<String>,
}

/// Traduce los cambios de una cuenta a los del núcleo.
///
/// # Errors
///
/// - El [`MobileError`] del sitio, si llega un sitio nuevo y no es válido.
/// - [`MobileError::EmptySecretError`] si llega una contraseña nueva vacía o solo con espacios.
impl TryFrom<UpdateAccountDto> for vault::UpdateAccountDto {
    type Error = MobileError;

    fn try_from(input: UpdateAccountDto) -> Result<Self, Self::Error> {
        // 1. Traducir el sitio, si llegó uno nuevo: el núcleo lo valida y puede rechazarlo.
        let site: Option<vault::Site> = match input.site {
            Some(site) => Some(site.try_into()?),
            None => None,
        };

        // 2. Traducir el usuario, si llegó uno nuevo.
        let username = input.username.map(|username| username.into());

        // 3. Proteger la contraseña, si llegó una nueva: el núcleo la rechaza si está vacía o
        // solo tiene espacios. Se mueve dentro de un Password, sin copiarse.
        let password: Option<Password> = match input.password {
            Some(password) => Some(Password::new(password)?),
            None => None,
        };

        // 4. Armar los cambios del núcleo.
        Ok(Self {
            site,
            username,
            password,
        })
    }
}

// ----------------------------
// |  SECRETOS DE UNA CUENTA  |
// ----------------------------

/// Los secretos de una cuenta: lo que la app muestra al pulsar el ojo. En Kotlin es la *data
/// class* `ExposeAccountDto`.
#[derive(uniffi::Record)]
pub struct ExposeAccountDto {
    /// La contraseña de la cuenta, en claro.
    pub password: String,
}

/// Saca los secretos de una cuenta del núcleo para entregarlos a la app.
///
/// Es el único sitio del puente que expone la contraseña. La copia que sale hacia la app ya no se
/// borra de la memoria al soltarse (decisión 0006); por eso solo se pide al pulsar el ojo.
impl From<&vault::Account> for ExposeAccountDto {
    fn from(account: &vault::Account) -> Self {
        // 1. Exponer la contraseña: el núcleo la presta como texto, sin copiarla.
        let password: &str = account.password().expose();

        // 2. Copiarla para la app: esta es la copia que cruza a Kotlin.
        Self {
            password: password.to_string(),
        }
    }
}
