//! # Uso
//!
//! ¿Qué forma tiene el código de recuperación fuera del móvil?
//!
//! La de un texto: el del archivo `passclock.txt`, que también se puede copiar en un papel. Aquí se
//! define cómo está escrito ese texto. Crear el archivo, compartirlo o abrirlo es cosa de la app.

use zeroize::Zeroizing;

use crate::secret::SecretError;

use super::{RECOVERY_CODE_LENGTH, RecoveryCode};

/// # Uso
///
/// ¿Cuántos caracteres del código tiene cada grupo?
///
/// Cuatro, para que se pueda copiar a mano sin perderse.
const GROUP_LENGTH: usize = 4;

/// # Uso
///
/// ¿Cuántos caracteres del código van en cada línea?
///
/// 32: 8 grupos de 4. Los espacios que los separan no cuentan.
const LINE_LENGTH: usize = 8 * GROUP_LENGTH;

/// # Uso
///
/// ¿Con qué empieza el archivo?
///
/// Con el nombre de la app, para que su dueño lo reconozca años después.
const APP_NAME: &str = "PassClock";

/// # Uso
///
/// ¿Qué versión del formato se escribe?
///
/// La 1. Solo sube si cambia la forma de escribir este texto, no con cada versión de la app ni con
/// la del archivo de la bóveda. Un papel no se actualiza, así que las versiones viejas habrá que
/// saber leerlas siempre.
const FILE_VERSION: &str = "1";

/// # Uso
///
/// ¿Cómo sabe la persona que no debe cambiar el archivo?
///
/// Se lo dice esta frase, que va al final, debajo del código. No cuenta para qué sirve el archivo,
/// para no dar pistas a quien lo encuentre.
///
/// Es parte de la versión 1 del formato: al leer un archivo, marca dónde termina el código. Para
/// cambiarla hace falta una versión nueva, o los archivos ya guardados dejarían de leerse.
const FILE_NOTICE: &str = "No modifiques este archivo.";

impl RecoveryCode {
    /// # Uso
    ///
    /// ¿Cómo se saca el código de recuperación del texto de su archivo?
    ///
    /// El texto se lee de acuerdo con los siguientes pasos:
    ///
    /// 1. Se protege el texto que llega, para que se borre de la memoria al terminar.
    /// 2. Se separa la primera línea del resto.
    /// 3. Se comprueba que la primera línea empieza por el nombre de la app.
    /// 4. Se mira la versión del formato, y el resto se lee como corresponde a esa versión.
    ///
    /// La primera línea tiene que ser igual en todas las versiones: el nombre de la app, un espacio
    /// y el número. Es lo que permite saber cómo leer lo demás. Una versión nueva añade su caso, y
    /// los anteriores no se quitan nunca, porque un archivo guardado hace años tiene que servir.
    ///
    /// En la versión 1, el código es lo que hay entre la primera línea y la frase final. Lo que haya
    /// debajo de la frase no se mira, así que una nota añadida al final no estropea el archivo. Si
    /// alguien borró la frase, el código es todo lo que hay debajo de la primera línea.
    ///
    /// Solo sirve para el texto de un archivo. Si la persona escribe el código a mano, porque lo
    /// tiene en un papel, no hay primera línea que comprobar, y se usa [`RecoveryCode::new`].
    ///
    /// # Parámetros
    ///
    /// - `value`: el texto completo del archivo. Se entrega por valor.
    ///
    /// # Errores
    ///
    /// - [`SecretError::InvalidRecoveryFile`] si la primera línea no es la de un archivo de
    ///   recuperación.
    /// - [`SecretError::IncompatibleVersionRecoveryFile`] si esta app no conoce la versión del
    ///   archivo.
    /// - [`SecretError::Empty`] si debajo de la primera línea no hay ningún código.
    /// - [`SecretError::InvalidRecoveryCode`] si el código está incompleto o mal escrito.
    ///
    /// # Return
    ///
    /// El código de recuperación, bien escrito. Si es el de esta bóveda solo se sabe al intentar
    /// abrir con él su candado.
    pub fn from_file_text(value: String) -> Result<Self, SecretError> {
        // 1. Envolver el texto que llega, para que se borre de la memoria al terminar.
        let text: Zeroizing<String> = Zeroizing::new(value);

        // 2. Separar la primera linea del resto.
        let Some((first_line, payload)) = text.split_once('\n') else {
            return Err(SecretError::InvalidRecoveryFile);
        };

        // 3. Separar el nombre y la version para comprobar que el archivo es de PassClock.
        let Some((name, version)) = first_line.trim().split_once(' ') else {
            return Err(SecretError::InvalidRecoveryFile);
        };
        if name != APP_NAME {
            return Err(SecretError::InvalidRecoveryFile);
        }

        // 4. Leer el código según la versión del formato. Las versiones viejas no se quitan nunca:
        //    quien guardó un archivo hace años tiene que poder usarlo.
        match version {
            "1" => {
                // Quedarse con lo que hay encima de la frase final.
                let code: &str = match payload.split_once(FILE_NOTICE) {
                    Some((code, _)) => code,
                    None => payload,
                };

                RecoveryCode::new(code.to_string())
            }
            _ => Err(SecretError::IncompatibleVersionRecoveryFile),
        }
    }

    /// # Uso
    ///
    /// ¿Cómo se convierte el código de recuperación en el texto de su archivo?
    ///
    /// El texto se escribe de acuerdo con los siguientes pasos:
    ///
    /// 1. Se reserva el sitio justo para el texto completo, para que no crezca y no deje copias del
    ///    código en la memoria.
    /// 2. Se escribe la primera línea, con el nombre de la app y la versión del formato, y se deja
    ///    otra en blanco.
    /// 3. Se escribe el código en grupos de 4 caracteres, 8 en cada línea.
    /// 4. Se deja otra línea en blanco y se escribe la frase que pide no modificar el archivo.
    ///
    ///
    /// # Return
    ///
    /// El texto del archivo. Lleva el código entero, y se borra de la memoria al soltarse.
    pub fn to_file_text(&self) -> Zeroizing<String> {
        // 1. Reservar todo el sitio desde el principio, para que el texto no crezca y no deje
        //    copias del código en la memoria. Esto es lo que ocupa (↵ es un salto de línea):
        //
        //    ┌──────────────────────────────────────────┐
        //    │ PassClock 1↵                             │  11 + 1 salto
        //    │ ↵                                        │  1 salto
        //    │ 0000 1111 2222 3333 4444 5555 6666 7777↵ │  32 del código + 7 espacios + 1 salto
        //    │ 8888 9999 AAAA BBBB CCCC DDDD EEEE FFFF↵ │  32 del código + 7 espacios + 1 salto
        //    │ ↵                                        │  1 salto
        //    │ No modifiques este archivo.↵             │  27 + 1 salto
        //    └──────────────────────────────────────────┘  122 en total

        // 1.1. La primera línea: el nombre de la app, un espacio y la versión.
        let header_length: usize = APP_NAME.len() + 1 + FILE_VERSION.len();

        // 1.2. Los dos saltos que la siguen: el que la termina y el de la línea en blanco.
        let header_breaks: usize = 2;

        // 1.3. Los separadores del código: detrás de cada grupo va un espacio o un salto de línea.
        let separators: usize = RECOVERY_CODE_LENGTH / GROUP_LENGTH;

        // 1.4. La frase final: el salto de la línea en blanco, la frase y el salto que la termina.
        let notice_length: usize = 1 + FILE_NOTICE.len() + 1;

        // 1.5. Lo que mide el texto completo.
        let text_length: usize =
            header_length + header_breaks + RECOVERY_CODE_LENGTH + separators + notice_length;
        let mut text: Zeroizing<String> = Zeroizing::new(String::with_capacity(text_length));

        // 2. Escribir la primera línea y dejar otra en blanco.
        text.push_str(APP_NAME);
        text.push(' ');
        text.push_str(FILE_VERSION);
        text.push_str("\n\n");

        // 3. Escribir el código en grupos de 4, 8 por línea.
        for (index, character) in self.expose().chars().enumerate() {
            text.push(character);

            // Cuántos caracteres del código van escritos, contando este.
            let written: usize = index + 1;

            if written.is_multiple_of(LINE_LENGTH) {
                text.push('\n');
            } else if written.is_multiple_of(GROUP_LENGTH) {
                text.push(' ');
            }
        }

        // 4. Dejar otra línea en blanco y escribir la frase final.
        text.push('\n');
        text.push_str(FILE_NOTICE);
        text.push('\n');

        // 5. Devolver el texto completo.
        text
    }
}
