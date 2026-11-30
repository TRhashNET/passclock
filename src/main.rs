use passclock::generator::{DEFAULT_PASSWORD_LENGTH, generate_password};

fn main() {
    for number in 1..=20 {
        match generate_password(DEFAULT_PASSWORD_LENGTH) {
            Ok(password) => println!("{number}. {password}"),
            Err(error) => println!("{number}. No se pudo generar la contraseña: {error:?}"),
        }
    }
}
