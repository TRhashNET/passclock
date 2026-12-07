# 0005 · Cómo llega el núcleo a la app de Android

- **Fecha:** 2026-12-06

La [decisión 0004](0004-apps-nativas-con-uniffi.md) eligió UniFFI para unir el núcleo con las apps,
pero dejó dos cosas abiertas: qué ofrece `passclock-mobile` y cómo llega el núcleo compilado a la
app. Esta decisión las cierra para Android, con la primera función: generar una contraseña.

## La cadena completa

```
android/app · MainActivity.kt              generatePassword(16u)
   │
   │  target/kotlin/…/passclock_mobile.kt   generado por UniFFI; abre el .so con JNA
   ▼
target/jniLibs/<procesador>/libpassclock_mobile.so    el puente compilado con cargo ndk
   │
   │  crates/passclock-mobile · generator_bridge.rs   u8 → usize y traducción del error
   ▼
crates/passclock · generator::generate_password       el núcleo, sin saber nada del móvil
```

## Qué ofrece el puente

```rust
#[uniffi::export]
pub fn generate_password(length: u8) -> Result<String, MobileError>
```

En Kotlin llega como `generatePassword(length: UByte): String`, que lanza `MobileException`.

- **La longitud cruza como `u8`.** El núcleo usa `usize`, pero UniFFI no lo admite: su tamaño
  depende de la máquina, y Kotlin y Swift no tienen un tipo equivalente. Un `u8` cubre de sobra de
  8 a 33, y `usize::from` lo convierte sin poder fallar.
- **El puente tiene su propio error, `MobileError`**, con dos casos: longitud fuera de rango y fallo
  del sistema al generar. Los tres errores del núcleo se traducen a esos dos con `From`, y el `?` de
  la función aplica la traducción solo. Así:
  - el núcleo no depende de UniFFI;
  - la app no ve detalles internos, como el error de `getrandom`;
  - el `match` del `From` nombra los tres errores del núcleo uno por uno, sin `_`, así que si el
    núcleo añade uno nuevo deja de compilar hasta decidir cómo lo ve la app.
- **`MobileError` implementa `Display` porque UniFFI lo exige** para devolver un `Result`.
  Comprobado en uniffi 0.33.0: sin `#[uniffi(flat_error)]`, ese texto no cruza a Kotlin. Allí solo
  llega qué caso fue, y el `message` de la excepción queda vacío.
- **`lib.rs` solo hace de índice** (`mod`, `pub use` y `setup_scaffolding!()`). Cada módulo del
  núcleo tiene su puente en un archivo propio: `generator_bridge.rs` y, cuando llegue, `vault_bridge.rs`.
  Comprobado en uniffi 0.33.0: el nombre de cada función exportada lleva solo el nombre del crate,
  no el del módulo, así que **dos funciones exportadas no pueden llamarse igual** aunque estén en
  archivos distintos.

## Cómo se compila para Android

Rust compila a código máquina, así que hace falta una biblioteca por cada tipo de procesador. No una
por móvil ni por versión de Android:

| Procesador (ABI) | Dónde está | ¿Se compila? |
|---|---|---|
| `arm64-v8a` | Prácticamente todos los móviles actuales | Sí |
| `x86_64` | El emulador | Sí |
| `armeabi-v7a`, `x86` | Móviles y emuladores antiguos de 32 bits | No, por ahora |

```bash
cargo ndk -t arm64-v8a -t x86_64 -o target/jniLibs build -p passclock-mobile --release
```

cargo-ndk encuentra el NDK de Android Studio sin configurar nada y deja cada `.so` en la carpeta de su
procesador. `--release` porque lo que va dentro de una app es la versión optimizada.

## Cómo se genera el Kotlin

UniFFI lee la descripción que sus macros dejaron dentro del `.so` (qué funciones, qué tipos, qué
errores) y escribe el Kotlin que la usa.

La herramienta viene dentro del propio crate `uniffi`, con la feature `cli`. Por eso es un crate del
workspace, `crates/uniffi-bindgen`, que solo la arranca. Usa el `uniffi` de
`[workspace.dependencies]`, así que **siempre tiene la misma versión que el puente**. Se descartó
instalarla con `cargo install`, porque entonces su versión iría por separado y habría que acordarse
de actualizarla a mano.

```bash
cargo run -p uniffi-bindgen -- generate --language kotlin --out-dir target/kotlin target/jniLibs/x86_64/libpassclock_mobile.so
```

Las dos versiones importan: al arrancar, el Kotlin generado comprueba que el `.so` habla su misma
versión del contrato de UniFFI y que cada función tiene la firma que espera. Si no, la app se
detiene con un error claro en vez de llamar a una función con datos equivocados.

## Cómo entra en la app

**Gradle lee el `.so` y el Kotlin directamente de `target/`**, sin copiarlos:

```kotlin
val rustTarget = rootDir.parentFile.resolve("target")

android {
    sourceSets {
        getByName("main") {
            jniLibs.directories.add(rustTarget.resolve("jniLibs").path)
            kotlin.directories.add(rustTarget.resolve("kotlin").path)
        }
    }
}
```

- **Copiarlos dentro de `android/app/src/main/` se descartó.** Había que repetirlo a mano en cada
  cambio, y los `.so` acabarían en git: binarios que nadie puede revisar en un PR, por donde podría
  colarse uno modificado.
- `rustTarget` parte de `rootDir`, la raíz del proyecto de Android, en vez de contar `../..`.
- En AGP 9.5, `srcDir` está obsoleto y la forma actual es `directories`.
- **La app depende de JNA en su versión `.aar`**, la que trae su parte nativa compilada para
  Android. El `.jar` normal compila, pero la app se cae al abrirse.

## Lo que cuesta

Un clon nuevo del repositorio no tiene nada en `target/`. Antes de abrir la app en Android Studio
hay que correr los dos comandos de arriba, y repetirlos cada vez que cambia el código de Rust.

## Pendiente

- **Automatizarlo:** una tarea de Gradle que compile Rust y regenere el Kotlin al pulsar *Run*.
- **De dónde sale el texto de los errores en la app:** un texto por cada caso en Kotlin, que se
  puede traducir con los recursos de Android, o el de `Display` con `#[uniffi(flat_error)]`.
- **Reglas de R8 para la versión *release*:** JNA y el código generado se usan por reflexión, y la
  optimización podría quitarlos.
- Dónde se guarda la llave con la que se firma la app, que sigue pendiente desde la decisión 0004.

## Fuentes

- [UniFFI](https://mozilla.github.io/uniffi-rs/), la guía oficial. Los detalles marcados como
  comprobados se leyeron en el código de la versión 0.33.0 instalada.
- [cargo-ndk](https://github.com/bbqsrc/cargo-ndk).
- [JNA](https://github.com/java-native-access/jna), *Java Native Access*.
