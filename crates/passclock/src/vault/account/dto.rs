//! El formulario de una cuenta: los datos para crearla o editarla.

use zeroize::Zeroizing;

use crate::secret::Password;
use crate::vault::Site;

/// Los datos para crear una cuenta.
///
/// Sus campos son públicos porque solo transporta datos. La cuenta guardada es
/// [`Account`](super::Account).
///
/// Cada texto va dentro de un [`Zeroizing`], para que se borre de la memoria al soltarse,
/// también cuando el formulario se rechaza.
pub struct CreateAccountDto {
    /// Sitio o app al que pertenece la cuenta, ya validado.
    pub site: Site,
    /// Nombre de usuario o correo con el que iniciar sesión en el sitio o app.
    pub username: Zeroizing<String>,
    /// Contraseña de la cuenta.
    pub password: Password,
}

/// Los datos para editar una cuenta. Cada campo es opcional: `None` significa «no lo cambies» y
/// `Some` trae el valor nuevo.
///
/// Así, editar solo el usuario no obliga a mandar la contraseña otra vez desde la app.
pub struct UpdateAccountDto {
    /// Sitio o app nuevo, ya validado, o `None` para dejar el que tiene.
    pub site: Option<Site>,
    /// Usuario o correo nuevo, o `None` para dejar el que tiene. `Some("")` lo deja vacío.
    pub username: Option<Zeroizing<String>>,
    /// Contraseña nueva, o `None` para dejar la que tiene.
    pub password: Option<Password>,
}
