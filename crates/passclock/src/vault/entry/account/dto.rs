//! # Uso
//!
//! ¿Con qué datos se crea o se edita una cuenta?
//!
//! Con los DTO de este módulo. Llevan solo los datos que escribió la persona, sin la lógica de la
//! cuenta, que es [`Account`](super::Account).

use zeroize::Zeroizing;

use crate::secret::Password;
use crate::vault::Service;

/// # Uso
///
/// ¿Qué datos hacen falta para crear una cuenta?
///
/// El servicio, el usuario y la contraseña. Sus campos son públicos porque solo transporta datos,
/// y cada texto va dentro de un [`Zeroizing`], para que se borre de la memoria al soltarse, también
/// cuando los datos se rechazan.
pub struct CreateAccountDto {
    /// El servicio donde se usa la cuenta, ya comprobado.
    pub service: Service,

    /// El usuario o el correo con el que la persona inicia sesión.
    pub username: Zeroizing<String>,

    /// La contraseña de la cuenta.
    pub password: Password,
}

/// # Uso
///
/// ¿Qué datos hacen falta para editar una cuenta?
///
/// Solo los que cambian. Cada campo es opcional: `None` significa «no lo cambies» y `Some` trae el
/// valor nuevo. Así, editar solo el usuario no obliga a mandar otra vez la contraseña.
pub struct UpdateAccountDto {
    /// Servicio nuevo, ya comprobado, o `None` para dejar el que tiene.
    pub service: Option<Service>,

    /// Usuario o correo nuevo, o `None` para dejar el que tiene. `Some("")` lo deja vacío.
    pub username: Option<Zeroizing<String>>,

    /// Contraseña nueva, o `None` para dejar la que tiene.
    pub password: Option<Password>,
}
