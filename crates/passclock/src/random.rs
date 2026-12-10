//! La fuente de aleatoriedad del núcleo: pide bytes al azar al sistema operativo.

/// Pide un byte al azar al sistema operativo.
///
/// # Errors
///
/// - [`getrandom::Error`] si el sistema operativo no pudo entregarlo.
pub(crate) fn byte() -> Result<u8, getrandom::Error> {
    let mut bytes: [u8; 1] = [0; 1];
    getrandom::fill(&mut bytes)?;

    Ok(bytes[0])
}

/// Pide un número de 128 bits al azar al sistema operativo.
///
/// # Errors
///
/// - [`getrandom::Error`] si el sistema operativo no pudo entregar los 16 bytes.
pub(crate) fn u128() -> Result<u128, getrandom::Error> {
    let mut bytes: [u8; 16] = [0; 16];
    getrandom::fill(&mut bytes)?;

    Ok(u128::from_le_bytes(bytes))
}
