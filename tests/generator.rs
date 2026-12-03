//! Pruebas del generador de contraseñas.

use std::collections::HashSet;

use passclock::generator::{
    DEFAULT_PASSWORD_LENGTH, GeneratePasswordError, MAX_PASSWORD_LENGTH, MIN_PASSWORD_LENGTH,
    generate_password,
};

// Cantidad de contraseñas a generar para la prueba de no repetición.
const PASSWORDS_TO_GENERATE: usize = 1_000_000;

/// Un millón de contraseñas no se repiten. No mide la probabilidad de repetición, que no se
/// puede medir generando contraseñas, sino que detecta un generador roto: uno que reutiliza
/// bytes en vez de pedir uno nuevo para cada carácter, o que devuelve siempre la misma
/// contraseña. Con 16 caracteres, un generador correcto fallaría por azar con una probabilidad
/// de 4 × 10⁻¹⁹.
#[test]
fn passwords_do_not_repeat() {
    let mut seen: HashSet<String> = HashSet::new();

    for _ in 0..PASSWORDS_TO_GENERATE {
        let password: String = generate_password(DEFAULT_PASSWORD_LENGTH).unwrap();
        assert!(seen.insert(password), "Se generó una contraseña repetida");
    }
}

/// Prueba que el generador de contraseñas produce contraseñas de la longitud correcta.
#[test]
fn password_have_correct_length() {
    for length in MIN_PASSWORD_LENGTH..=MAX_PASSWORD_LENGTH {
        let password: String = generate_password(length).unwrap();
        assert_eq!(
            password.len(),
            length,
            "La contraseña generada no tiene la longitud correcta"
        );
    }
}

/// Prueba que el generador de contraseñas produce un error cuando se le pide una longitud inválida.
#[test]
fn password_lengths_out_of_bounds() {
    let invalid_lengths: [usize; 4] = [
        0,
        MIN_PASSWORD_LENGTH - 1,
        MAX_PASSWORD_LENGTH + 1,
        usize::MAX,
    ];

    for length in invalid_lengths {
        assert_eq!(
            generate_password(length),
            Err(GeneratePasswordError::InvalidLength(length))
        )
    }
}
