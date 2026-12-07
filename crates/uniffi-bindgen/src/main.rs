//! Herramienta que genera el codigo Kotlin y Swift del puente a partir de
//! la biblioteca compilada de passclock.
//!
//! Usa el `uniffi` del workspace, así que siempre tiene la misma versión que `passclock-mobile`.

fn main() {
    uniffi::uniffi_bindgen_main();
}
