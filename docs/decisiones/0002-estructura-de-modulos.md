# 0002 · Cómo está organizado el código

- **Fecha:** 2026-11-30
- **Actualizada:** 2026-12-03, el código pasa a ser un workspace y desaparece el programa de terminal
- **Actualizada:** 2026-12-06, el puente con las apps, la herramienta que genera su Kotlin y la app de Android

## Cómo trabajamos

Primero se escribe el núcleo en su forma más simple que funcione, y después se va mejorando. La
estructura no se planea entera de antemano: cada pieza aparece cuando el código la necesita.

## Qué descubrimos

- **Un proyecto de Rust puede tener una librería y un programa.** Las apps de móvil solo pueden
  usar librerías, así que el núcleo de passclock es una librería.
- **Varios crates pueden vivir juntos en un workspace.** La raíz no es un crate: solo dice cuáles
  forman el grupo. Todos comparten un `Cargo.lock` y una carpeta `target/`, y los comandos de
  Cargo lanzados desde la raíz los recorren todos.
- **El código se reparte en módulos, que funcionan como habitaciones.** Todo es privado salvo lo
  que se marca como público, y para llegar a algo hay que pasar por todas las puertas del camino.
  Un módulo puede elegir qué muestra hacia fuera sin revelar cómo está repartido en archivos,
  parecido a un `index.ts` en TypeScript.
- **La visibilidad tiene niveles intermedios:** algo puede verse solo dentro de su módulo, también
  desde el módulo que lo contiene, en toda la librería o desde cualquier lugar.
- **Conviene que cada módulo tenga su propio tipo de error.** Así una función solo puede devolver
  los errores que de verdad le pueden pasar. Un tipo de error puede agrupar otros dentro, de forma
  parecida a una jerarquía de clases.
- **Las constantes viven junto al código que las usa**, no en un archivo general de constantes.
- **En un tipo que guarda secretos, el compilador no debe escribir solo cómo imprimirlo o
  compararlo.** Lo imprimiría tal cual, y lo compararía de una forma que deja pistas a un
  atacante.

## Qué decidimos

- El núcleo es una librería.
- **El código es un workspace con dos crates** (2026-12-03): `crates/passclock`, el núcleo, y
  `crates/passclock-mobile`, la frontera con las apps. La frontera depende del núcleo y nunca al
  revés, así que el núcleo no sabe nada del móvil. Las apps irán fuera de `crates/`, en `android/`
  e `ios/`. Por qué son nativas está en la
  [decisión 0004](0004-apps-nativas-con-uniffi.md).
- **Todo lo común se escribe una vez, en la raíz** (2026-12-03). La versión, la edición y la
  licencia van en `[workspace.package]`, y las dependencias en `[workspace.dependencies]`. Cada
  crate solo pone su nombre y hereda el resto. passclock es un solo producto y nadie usará sus
  crates por separado, así que tiene una sola versión, una etiqueta y un CHANGELOG.
- **Sin programa de terminal** (2026-12-03). Al principio el núcleo tenía uno para probarlo a
  mano. Se quitó: las pruebas a mano se harán en la app de Android, y las automáticas siguen con
  `cargo test`.
- **Un tercer crate, `crates/uniffi-bindgen`, es una herramienta y no una parte de passclock**
  (2026-12-06). Genera el Kotlin del puente con la misma versión de UniFFI que usa
  `passclock-mobile`. Por qué, en la [decisión 0005](0005-el-nucleo-en-la-app-de-android.md).
- **El puente copia la forma del núcleo** (2026-12-06). Su `lib.rs` solo hace de índice, y cada
  módulo del núcleo tiene su puente en un archivo propio: `generator_bridge.rs` para el generador.
- El generador de contraseñas es un módulo propio. Sus errores y la parte que pide bytes al
  sistema operativo van en archivos aparte.
- La bóveda (`vault`) es otro módulo, con la cuenta y su contraseña en archivos aparte. Por qué la
  contraseña tiene su propio tipo está en la [decisión 0003](0003-la-cuenta-y-su-contrasena.md).
- Cada módulo elige uno por uno qué muestra hacia fuera.
- La parte que pide bytes solo es visible para el generador.

## Cómo está hoy

```
Cargo.toml                  el workspace, con la versión y las dependencias de todos
crates/
├── passclock/              el núcleo
│   └── src/
│       ├── lib.rs          la raíz del núcleo
│       ├── generator.rs    el generador de contraseñas
│       ├── generator/
│       │   ├── error.rs    sus errores
│       │   └── random.rs   pedir bytes al sistema operativo
│       ├── vault.rs        la bóveda
│       └── vault/
│           ├── account.rs  una cuenta
│           └── password.rs su contraseña
├── passclock-mobile/       la frontera con las apps
│   └── src/
│       ├── lib.rs          el índice del puente
│       ├── error.rs        los errores que ven las apps
│       └── generator_bridge.rs  el puente hacia el generador
└── uniffi-bindgen/         la herramienta que genera el Kotlin del puente
android/                    la app de Android, un proyecto de Android Studio
```

## Fuentes

- *The Rust Programming Language*, capítulos 6 (enums), 7 (paquetes, crates y módulos) y 14.3
  (workspaces). La versión instalada se abre con `rustup doc --book`.
