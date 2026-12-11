<p align="center">
  <img src="docs/assets/logo-passclock.svg" width="104" alt="Logo de passclock">
</p>

<h1 align="center">passclock</h1>

<p align="center">
  <b>Gestor de contraseñas local y multiplataforma</b><br>
  Genera tus contraseñas y las guarda cifradas en tu propio dispositivo, sin servidores ni nube.
</p>

<p align="center">
  <img alt="En desarrollo" src="https://img.shields.io/badge/estado-en%20desarrollo-C2410C?style=flat-square">
  <img alt="Rust 1.100, edición 2024" src="https://img.shields.io/badge/Rust-1.100%20%C2%B7%20edici%C3%B3n%202024-12606B?style=flat-square">
  <img alt="Licencia GPL-3.0" src="https://img.shields.io/badge/licencia-GPL--3.0-12606B?style=flat-square">
  <img alt="Los datos se quedan en tu dispositivo" src="https://img.shields.io/badge/datos-solo%20en%20tu%20dispositivo-5A6B7B?style=flat-square">
</p>

> [!WARNING]
> passclock está en desarrollo y todavía no guarda nada. No lo uses con tus contraseñas reales
> hasta que haya una versión publicada.

---

## Estructura del proyecto

passclock tiene **un solo núcleo, escrito en Rust**, que hace todo lo que es igual en cualquier
sistema: generar, cifrar, guardar y buscar contraseñas. Alrededor de él van capas delgadas que solo
ponen la parte propia de cada plataforma: la app de Android, en Kotlin, y la de iOS, en Swift. Entre
el núcleo y las apps hay una frontera, `passclock-mobile`, que usa UniFFI para que Kotlin y Swift
puedan llamar a Rust. Ninguna capa repite la lógica: todas llaman al mismo núcleo.

```mermaid
flowchart TD
    AND["App de Android · Kotlin<br/>en construcción"]
    IOS["App de iOS · Swift<br/>cuando haya un Mac"]
    MOB["Frontera · crates/passclock-mobile<br/>UniFFI traduce entre Kotlin, Swift y Rust"]
    CORE["Núcleo · crates/passclock<br/>generar, cifrar, guardar y buscar"]
    OS["Sistema operativo<br/>bytes aleatorios"]
    AND --> MOB
    IOS -.-> MOB
    MOB --> CORE
    CORE --> OS
```

| Dónde | Qué hace |
|---|---|
| **Núcleo** (Rust) | Generar contraseñas, cifrar, guardar y buscar, cambiar la contraseña maestra, el código de recuperación y decidir qué cuenta corresponde a cada sitio |
| **Apps** (Kotlin y Swift) | Lo que depende del teléfono: la huella, el autocompletado, el portapapeles y las notificaciones |

### Qué hay en el repositorio

```
passclock/
├── Cargo.toml                   el workspace: los crates, la versión y las dependencias de todos
├── crates/
│   ├── passclock/               el núcleo
│   │   ├── Cargo.toml           su nombre; el resto lo hereda de la raíz
│   │   ├── src/
│   │   │   ├── lib.rs           raíz del núcleo: aquí se declaran los módulos que ven las apps
│   │   │   ├── random.rs        pide bytes al azar al sistema operativo, para el generador y la bóveda
│   │   │   ├── generator.rs     generador de contraseñas: convierte los bytes en caracteres sin sesgo
│   │   │   ├── generator/
│   │   │   │   └── error.rs     los errores del generador
│   │   │   ├── vault.rs         la bóveda: crear, leer, editar y borrar cuentas
│   │   │   └── vault/
│   │   │       ├── error.rs     los errores de la bóveda
│   │   │       ├── account.rs   una cuenta: nombre, sitio, usuario, contraseña y notas
│   │   │       ├── account/
│   │   │       │   ├── id.rs          el identificador al azar de cada cuenta
│   │   │       │   ├── input.rs       el formulario con los datos de una cuenta
│   │   │       │   ├── password.rs    la contraseña, que nunca se muestra al imprimirla
│   │   │       │   └── password/
│   │   │       │       └── error.rs   reservado para los errores de la contraseña
│   │   │       ├── site.rs      el sitio de una cuenta: la etiqueta del dueño de una web, una IP o una app
│   │   │       └── site/
│   │   │           ├── error.rs       por qué un texto no es un sitio válido
│   │   │           └── platform.rs    Android o iOS, cada una con sus reglas para identificar una app
│   │   └── tests/
│   │       └── generator.rs     pruebas del generador, usado desde fuera como lo haría una app
│   ├── passclock-mobile/        la frontera con Kotlin y Swift
│   │   └── src/
│   │       ├── lib.rs           el índice del puente
│   │       ├── error.rs         los errores que ven las apps
│   │       └── generator_bridge.rs  el puente hacia el generador
│   └── uniffi-bindgen/          la herramienta que genera el Kotlin del puente
├── android/                     la app de Android, un proyecto de Android Studio
└── docs/
    ├── CONTRIBUTING.md          ramas, commits y versiones
    ├── decisiones/              qué se eligió y por qué, con las alternativas descartadas
    └── assets/                  el logo
```

### Cómo se organiza el código

- **Un workspace con varios crates.** La raíz no es un crate, sino el grupo: todos comparten
  `Cargo.lock` y la carpeta `target/`, y `cargo build` o `cargo test` desde la raíz los recorren
  todos.
- **El núcleo es una librería** (`crates/passclock`), porque una app no puede ejecutar un programa:
  solo puede llamar funciones. No sabe nada del móvil: la frontera (`crates/passclock-mobile`)
  depende del núcleo, nunca al revés.
- **Un módulo por tema.** Cada tema tiene un archivo de entrada (`generator.rs`) y sus partes en una
  carpeta con el mismo nombre (`generator/`). El archivo de entrada decide qué se ve desde fuera,
  así que el código puede cambiar de archivo sin romper las apps.
- **Cada módulo tiene su propio tipo de error.** Una función solo puede devolver los errores que de
  verdad le pueden pasar.

| Módulo | Qué hace | Estado |
|---|---|---|
| `generator` | Genera contraseñas con bytes aleatorios del sistema operativo, sin sesgo entre caracteres | En construcción |
| `vault` | Guarda las cuentas y las borra de la memoria al soltarlas. La contraseña de cada una no se muestra al imprimirla, y su sitio se guarda como la etiqueta del dueño de la web o la app, para no rellenar nunca en una página falsa | En construcción |

Por qué se organizó así, y qué alternativas se descartaron, está en
[`docs/decisiones/0002-estructura-de-modulos.md`](docs/decisiones/0002-estructura-de-modulos.md).
Por qué las apps son nativas, en
[`docs/decisiones/0004-apps-nativas-con-uniffi.md`](docs/decisiones/0004-apps-nativas-con-uniffi.md),
y cómo llega el núcleo a la app de Android, en
[`docs/decisiones/0005-el-nucleo-en-la-app-de-android.md`](docs/decisiones/0005-el-nucleo-en-la-app-de-android.md).
Cómo se reconoce el sitio de cada cuenta, en
[`docs/decisiones/0007-el-sitio-de-una-cuenta.md`](docs/decisiones/0007-el-sitio-de-una-cuenta.md).

## Probar la app de Android

Hace falta Android Studio con el NDK, los targets de Rust para Android y cargo-ndk:

```bash
rustup target add aarch64-linux-android x86_64-linux-android
cargo install cargo-ndk
```

Antes de abrir `android/` en Android Studio, y cada vez que cambie el código de Rust, desde la raíz
del repositorio:

```bash
# 1. El puente compilado para el móvil y para el emulador → target/jniLibs/
cargo ndk -t arm64-v8a -t x86_64 -o target/jniLibs build -p passclock-mobile --release

# 2. El Kotlin que llama al puente → target/kotlin/
cargo run -p uniffi-bindgen -- generate --language kotlin --out-dir target/kotlin target/jniLibs/x86_64/libpassclock_mobile.so
```

La app los toma de `target/` al compilar. Ninguno de los dos entra en git.

---

<p align="center">
  <sub>Software libre bajo la licencia <a href="LICENSE">GPL-3.0</a>.</sub>
</p>
