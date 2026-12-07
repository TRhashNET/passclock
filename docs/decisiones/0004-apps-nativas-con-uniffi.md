# 0004 · Las apps: Kotlin y Swift nativos sobre el núcleo en Rust

- **Fecha:** 2026-12-03

El núcleo está escrito en Rust y las apps del teléfono tienen que poder llamarlo. Había que decidir
con qué se hacen las apps y cómo se conectan con el núcleo.

## Qué es FFI

**FFI** son las siglas de *Foreign Function Interface*, «interfaz de funciones externas»: el
mecanismo que permite que un lenguaje llame a funciones escritas en otro.

Hace falta porque Rust y Kotlin (o Swift) no se entienden directamente:

- **Viven en mundos distintos.** Rust se compila a código máquina. Kotlin corre dentro de la
  máquina virtual de Android.
- **Guardan los datos de forma distinta.** Un `String` de Rust y uno de Kotlin no ocupan la memoria
  igual, así que uno no puede leer el del otro sin traducirlo.
- **Manejan los errores distinto.** Rust devuelve un `Result`, y Kotlin y Swift lanzan
  excepciones.

FFI es el idioma común entre los dos, y en la práctica es el de C: funciones muy simples que se
pasan números, punteros y bytes. Escribir ese puente a mano es delicado. Hay que convertir cada
tipo, decidir quién libera cada trozo de memoria y usar `unsafe` en Rust. Un descuido ahí es un
fallo de memoria, justo lo que Rust evita en el resto del código.

**UniFFI** escribe el puente por nosotros. En Rust se marca qué funciones se quieren ofrecer a las
apps, y UniFFI genera las dos mitades: la de Rust y la de Kotlin o Swift.

```
Kotlin:  PassClock.generatePassword(16)
           │   código generado por UniFFI (lado Kotlin)
           ▼
         ── frontera FFI: números, punteros y bytes, al estilo de C ──
           │   código generado por UniFFI (lado Rust)
           ▼
Rust:    passclock::generator::generate_password(16)
```

El crate que hace de frontera se llama `passclock-mobile` y no `passclock-ffi`. Ese nombre dice
para quién es, no la técnica que usa.

## Qué se comparó

| Opción | Cómo llega al núcleo en Rust | Resultado |
|---|---|---|
| **Kotlin y Swift nativos** | UniFFI, de Mozilla | **Elegida.** Es la combinación que usa Bitwarden en su SDK: núcleo en Rust, UniFFI y apps nativas |
| Flutter | `flutter_rust_bridge` | Descartada: el puente depende de un solo mantenedor |
| React Native | `uniffi-bindgen-react-native` | Descartada: su propio proyecto avisa que no está listo para producción |
| Kotlin Multiplatform / Compose Multiplatform | Gobley | Descartada: Compose para iOS es estable desde hace poco, y el puente con Rust es más nuevo y menos usado que UniFFI directo |
| Tauri 2 | Su propio puente | Descartada: todavía tiene huecos en móvil |

## Qué decidimos

- **Apps nativas: Kotlin en Android y Swift en iOS.** Cada app usa directamente lo de su teléfono:
  la huella, el autocompletado, el portapapeles y las notificaciones.
- **UniFFI genera el puente, en un crate aparte**, `crates/passclock-mobile`. La frontera depende
  del núcleo y nunca al revés, así que el núcleo no sabe nada del móvil.
- **Android primero.** Se puede desarrollar en Windows, y probar la app en un teléfono propio es
  gratis. iOS espera a que haya un Mac, porque Xcode solo funciona en macOS.
- **Sin programa de terminal.** Las pruebas a mano se hacen en la app de Android, y las
  automáticas siguen con `cargo test` en el ordenador.

## Lo que cuesta cada plataforma

| | Android | iOS |
|---|---|---|
| Desarrollar | Windows, Linux o macOS | Solo macOS, con Xcode |
| Probar en un teléfono propio | Gratis | Gratis con un Apple ID, pero la app caduca a los 7 días |
| Publicar en la tienda | 25 USD, un solo pago, para Google Play | 99 USD al año, el Apple Developer Program |

## Pendiente

- ~~Qué funciones del núcleo ofrece `passclock-mobile` a las apps, y con qué tipos.~~ Resuelto
  para Android en la [decisión 0005](0005-el-nucleo-en-la-app-de-android.md).
- ~~Cómo se compila el núcleo para los procesadores de los teléfonos y cómo se mete en la app.~~
  Resuelto para Android en la [decisión 0005](0005-el-nucleo-en-la-app-de-android.md).
- Dónde se guarda la llave con la que se firma la app de Android. Nunca en el repositorio: quien la
  tenga puede publicar una versión falsa que el teléfono aceptaría como actualización.

## Fuentes

- [UniFFI](https://mozilla.github.io/uniffi-rs/), la guía oficial, y su
  [repositorio](https://github.com/mozilla/uniffi-rs).
- [Comparación de membresías de Apple](https://developer.apple.com/support/compare-memberships/),
  qué permite el Apple ID gratuito y qué el Developer Program.
