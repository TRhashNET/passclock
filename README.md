<p align="center">
  <img src="docs/assets/logo/logo-passclock.svg" width="104" alt="Logo de passclock">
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
> passclock está en desarrollo. No lo uses con tus contraseñas reales hasta que haya una versión
> publicada.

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
| **Núcleo** (Rust) | Generar contraseñas, cifrar, guardar y buscar, cambiar la contraseña maestra, el código de recuperación y decidir qué cuenta corresponde a cada servicio |
| **Apps** (Kotlin y Swift) | Lo que depende del teléfono: las pantallas, la biometría, el chip y el portapapeles. Más adelante, el autocompletado y las notificaciones |

### Qué hay en el repositorio

```
passclock/
├── Cargo.toml                   el workspace: los crates, la versión y las dependencias de todos
├── crates/
│   ├── passclock/               el núcleo
│   │   ├── Cargo.toml           su nombre; el resto lo hereda de la raíz
│   │   └── src/
│   │       ├── lib.rs           raíz del núcleo: aquí se declaran los módulos que ven las apps
│   │       ├── random.rs        pide bytes al azar al sistema operativo, para el generador y la bóveda
│   │       ├── generator.rs     el generador: los secretos que passclock crea al azar
│   │       ├── generator/
│   │       │   ├── random_text.rs    un texto al azar: convierte los bytes en caracteres sin sesgo
│   │       │   ├── password.rs       una contraseña, con la longitud que se pida
│   │       │   ├── recovery_code.rs  un código de recuperación
│   │       │   └── error.rs          los errores del generador
│   │       ├── secret.rs        los secretos: no se muestran al imprimirlos y se borran de la memoria
│   │       ├── secret/
│   │       │   ├── password.rs         la contraseña de una cuenta: cualquier texto que no esté vacío
│   │       │   ├── master_password.rs  la contraseña maestra: se normaliza y tiene al menos 8 caracteres
│   │       │   ├── recovery_code.rs    el código de recuperación: para volver a entrar si se olvida
│   │       │   ├── recovery_code/
│   │       │   │   └── file.rs         su forma de archivo: escribir y leer el texto de passclock.txt
│   │       │   └── error.rs            por qué un texto no sirve como secreto
│   │       ├── crypto.rs        la criptografía: la llave, el cifrado y las llaves que se calculan
│   │       ├── crypto/
│   │       │   ├── encryption_key.rs   la llave: cifra y descifra sin que sus bytes salgan de este módulo
│   │       │   ├── encrypt.rs          cifrar con XChaCha20-Poly1305
│   │       │   ├── decrypt.rs          descifrar lo que se cifró
│   │       │   ├── encrypted_data.rs   el bloque cifrado: el nonce, los datos cifrados y la etiqueta
│   │       │   ├── derive.rs           sacar una llave de la contraseña maestra con Argon2id
│   │       │   ├── device_chip.rs      pedirle un cálculo al chip del aparato, sin saber de qué sistema es
│   │       │   └── error.rs            los errores de la criptografía
│   │       ├── vault.rs         la bóveda: crearla, abrirla y crear, leer, editar y borrar sus entradas
│   │       └── vault/
│   │           ├── error.rs     los errores de la bóveda
│   │           ├── recovery.rs  recuperar el acceso: qué candados cambian cuando se olvida la contraseña maestra
│   │           ├── content.rs   lo que guarda la persona, sus entradas: es lo que se cifra
│   │           ├── entry.rs     una entrada: nombre, notas y los datos de su tipo (hoy, una cuenta)
│   │           ├── entry/
│   │           │   ├── id.rs          el identificador al azar de cada entrada
│   │           │   ├── dto.rs         los formularios para crear y editar una entrada
│   │           │   ├── error.rs       por qué un formulario de entrada no es válido
│   │           │   ├── account.rs     una cuenta: servicio, usuario y contraseña
│   │           │   └── account/
│   │           │       ├── dto.rs           los formularios para crear y editar una cuenta
│   │           │       ├── service.rs       el servicio: la etiqueta del dueño de una web, una IP o una app
│   │           │       └── service/
│   │           │           ├── error.rs     por qué un texto no es un servicio válido
│   │           │           └── platform.rs  Android o iOS, cada una con sus reglas para identificar una app
│   │           ├── meta.rs      lo que sirve para gestionar la bóveda: su archivo, su llave y sus candados
│   │           ├── meta/
│   │           │   ├── vault_lock.rs  el candado: la llave de la bóveda cifrada, y la credencial que lo abre
│   │           │   └── vault_lock/
│   │           │       ├── master_password.rs  el candado de contraseña maestra
│   │           │       ├── recovery_code.rs    el candado de recuperación
│   │           │       └── biometric.rs        el candado de biometría
│   │           ├── file.rs      el archivo .trhn: guardar la bóveda en el disco y abrirla
│   │           └── file/
│   │               ├── header.rs      la cabecera: la marca de passclock y la versión del formato
│   │               ├── body.rs        el cuerpo: los candados y el contenido cifrado
│   │               └── error.rs       por qué no se pudo guardar o abrir el archivo
│   ├── passclock-mobile/        la frontera con Kotlin y Swift
│   │   └── src/
│   │       ├── lib.rs           el índice del puente
│   │       ├── error.rs         los errores que ven las apps
│   │       ├── generator_bridge.rs        el puente hacia el generador
│   │       ├── master_password_bridge.rs  comprobar si una contraseña maestra vale, antes de crear la bóveda
│   │       ├── recovery_code_bridge.rs    el código fuera de la bóveda: su archivo y si se guardó
│   │       ├── vault_bridge.rs  el puente hacia la bóveda abierta: sus candados y sus entradas
│   │       └── vault_bridge/    lo que cruza entre las apps y la bóveda, por tema, con sus traducciones
│   │           ├── credential.rs      con qué se abre: contraseña maestra, código de recuperación o biometría
│   │           ├── credential/
│   │           │   ├── master_password.rs  preparar la contraseña maestra que manda la app
│   │           │   └── recovery_code.rs    preparar el código que manda la app
│   │           ├── lock_type.rs       qué candados tiene una bóveda que está cerrada
│   │           ├── recovery.rs        de qué forma se recupera el acceso
│   │           ├── device_chip.rs     el camino al revés: el núcleo le pide un cálculo al chip del móvil
│   │           ├── device_chip/
│   │           │   ├── key.rs         con qué llave del chip hay que calcular
│   │           │   └── error.rs       por qué el chip no pudo hacer el cálculo
│   │           ├── entry.rs           una entrada y su tipo
│   │           └── entry/
│   │               ├── account.rs     una cuenta; su contraseña solo sale cuando se revelan los secretos
│   │               └── account/
│   │                   ├── service.rs       el servicio de una cuenta: una web o una app
│   │                   └── service/
│   │                       └── platform.rs  Android o iOS
│   └── uniffi-bindgen/          la herramienta que genera el Kotlin del puente
├── android/                     la app de Android, un proyecto de Android Studio
│   └── app/src/main/java/net/trhash/passclock/
│       ├── MainActivity.kt      la entrada: decide si toca el primer arranque o abrir la bóveda
│       ├── biometric/           pedir la huella o la cara, y activar, usar y quitar ese candado
│       ├── chip/                las llaves que guarda Android y los cálculos que hace con ellas
│       ├── clipboard/           copiar una contraseña y borrarla después del portapapeles
│       ├── masterpassword/      comprobar la contraseña maestra de una bóveda que ya existe
│       ├── recovery/            compartir y leer el archivo del código de recuperación
│       ├── vault/               dónde está el archivo de la bóveda
│       └── ui/                  las pantallas
│           ├── intro/           la introducción del primer arranque
│           ├── setup/           el primer arranque, paso a paso
│           ├── credentials/     elegir la contraseña maestra y guardar el código de recuperación
│           ├── recovery/        volver a entrar con el código de recuperación
│           ├── vault/           la bóveda: abrirla, la lista, el detalle y crear una cuenta
│           ├── generator/       el generador de contraseñas
│           ├── settings/        los ajustes
│           ├── components/      las piezas que comparten varias pantallas
│           └── theme/           los colores y las letras
└── docs/
    ├── el-puente.md             qué puede pedir la app y qué pasa por dentro, con sus mapas
    ├── decisiones/              qué se eligió y por qué, con las alternativas descartadas
    └── assets/                  las imágenes de la documentación
        ├── logo/                el logo de passclock
        ├── boveda/              las entidades de la bóveda: el diagrama ER
        └── puente/              el mapa del puente y sus cinco recorridos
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
- **Cada módulo que puede fallar tiene su propio tipo de error.** Una función solo puede devolver
  los errores que de verdad le pueden pasar.

| Módulo | Qué hace | Estado |
|---|---|---|
| `generator` | Genera contraseñas y códigos de recuperación con bytes aleatorios del sistema operativo, sin sesgo entre caracteres | En construcción |
| `secret` | Los secretos: la contraseña de cada cuenta, la contraseña maestra y el código de recuperación. No se muestran al imprimirlos, se borran de la memoria al soltarlos y solo se entregan cuando se piden a propósito | En construcción |
| `crypto` | Cifra con XChaCha20-Poly1305, saca una llave de la contraseña maestra con Argon2id y le pide al chip del aparato los cálculos que solo él puede hacer. Las llaves que cifran no salen de este módulo | En construcción |
| `vault` | Guarda entradas de varios tipos (hoy, cuentas) en un archivo cifrado, protegido por candados que se abren con la contraseña maestra, con el código de recuperación o con la biometría, y las borra de la memoria al soltarlas. El servicio de cada cuenta se guarda como la etiqueta del dueño de la web o la app, para no rellenar nunca en una página falsa | En construcción |

Por qué se organizó así, y qué alternativas se descartaron, está en
[`docs/decisiones/0002-estructura-de-modulos.md`](docs/decisiones/0002-estructura-de-modulos.md).
Por qué las apps son nativas, en
[`docs/decisiones/0004-apps-nativas-con-uniffi.md`](docs/decisiones/0004-apps-nativas-con-uniffi.md),
y cómo llega el núcleo a la app de Android, en
[`docs/decisiones/0005-el-nucleo-en-la-app-de-android.md`](docs/decisiones/0005-el-nucleo-en-la-app-de-android.md).
Cómo se reconoce el servicio de cada cuenta, en
[`docs/decisiones/0007-el-sitio-de-una-cuenta.md`](docs/decisiones/0007-el-sitio-de-una-cuenta.md),
y cómo se organizan las entradas de la bóveda y sus secretos, en
[`docs/decisiones/0008-los-elementos-y-sus-secretos.md`](docs/decisiones/0008-los-elementos-y-sus-secretos.md).
Cómo se cifra la bóveda, en
[`docs/decisiones/0009-el-cifrado-de-la-boveda.md`](docs/decisiones/0009-el-cifrado-de-la-boveda.md),
y cómo es su archivo, en
[`docs/decisiones/0010-el-archivo-de-la-boveda.md`](docs/decisiones/0010-el-archivo-de-la-boveda.md).
Qué es cada pieza de la bóveda, cómo se relaciona con las demás y por qué se llama así, en
[`docs/decisiones/0011-las-entidades-y-sus-nombres.md`](docs/decisiones/0011-las-entidades-y-sus-nombres.md).
Cómo se recupera el acceso y cómo protegen la bóveda el chip del móvil y la biometría, en
[`docs/decisiones/0012-la-recuperacion-el-chip-y-la-huella.md`](docs/decisiones/0012-la-recuperacion-el-chip-y-la-huella.md),
y cómo sale del móvil el código de recuperación, en
[`docs/decisiones/0013-el-codigo-de-recuperacion-fuera-del-movil.md`](docs/decisiones/0013-el-codigo-de-recuperacion-fuera-del-movil.md).

Todo lo que la app puede pedirle al núcleo, y lo que pasa por dentro en cada caso, función por
función, está dibujado en [`docs/el-puente.md`](docs/el-puente.md).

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

Hace falta un **móvil de verdad, con Android 12 o más nuevo**. La app guarda sus llaves en la zona
segura del procesador, y el emulador no la tiene: ahí se queda en el aviso de que el móvil no es
compatible.

---

<p align="center">
  <sub>Software libre bajo la licencia <a href="LICENSE">GPL-3.0</a>.</sub>
</p>
