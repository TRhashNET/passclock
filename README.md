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
ponen la parte propia de cada plataforma. Hoy esa capa es un programa de terminal para probar el
núcleo. Más adelante vendrán las apps de Android y de iOS. Ninguna capa repite la lógica: todas
llaman al mismo núcleo.

```mermaid
flowchart TD
    CLI["Programa de terminal · src/main.rs<br/>para probar el núcleo"]
    AND["App de Android · Kotlin<br/>más adelante"]
    IOS["App de iOS · Swift<br/>más adelante"]
    CORE["Núcleo · src/lib.rs<br/>generar, cifrar, guardar y buscar"]
    OS["Sistema operativo<br/>bytes aleatorios"]
    CLI --> CORE
    AND -.-> CORE
    IOS -.-> CORE
    CORE --> OS
```

| Dónde | Qué hace |
|---|---|
| **Núcleo** (Rust) | Generar contraseñas, cifrar, guardar y buscar, cambiar la contraseña maestra, el código de recuperación y decidir qué cuenta corresponde a cada sitio |
| **Apps** (Kotlin y Swift) | Lo que depende del teléfono: la huella, el autocompletado, el portapapeles y las notificaciones |

### Qué hay en el repositorio

```
passclock/
├── Cargo.toml             dependencias y versión
├── src/
│   ├── lib.rs             raíz del núcleo: aquí se declaran los módulos que ven las apps
│   ├── main.rs            programa de terminal; usa el núcleo igual que una app
│   ├── generator.rs       generador de contraseñas: convierte los bytes en caracteres sin sesgo
│   ├── generator/
│   │   ├── error.rs       los errores del generador
│   │   └── random.rs      pide bytes al azar al sistema operativo
│   ├── vault.rs           la bóveda: las cuentas y sus contraseñas
│   └── vault/
│       ├── account.rs     una cuenta: nombre, sitio, usuario, contraseña y notas
│       └── password.rs    la contraseña, que nunca se muestra al imprimirla
├── tests/
│   └── generator.rs       pruebas del generador, usado desde fuera como lo haría una app
└── docs/
    ├── CONTRIBUTING.md    ramas, commits y versiones
    ├── decisiones/        qué se eligió y por qué, con las alternativas descartadas
    └── assets/            el logo
```

### Cómo se organiza el código

- **El núcleo es una librería** (`src/lib.rs`), porque una app no puede ejecutar un programa: solo
  puede llamar funciones. `src/main.rs` usa la librería por su nombre, `passclock::...`, como lo
  haría cualquier app.
- **Un módulo por tema.** Cada tema tiene un archivo de entrada (`src/generator.rs`) y sus partes
  en una carpeta con el mismo nombre (`src/generator/`). El archivo de entrada decide qué se ve
  desde fuera, así que el código puede cambiar de archivo sin romper las apps.
- **Cada módulo tiene su propio tipo de error.** Una función solo puede devolver los errores que de
  verdad le pueden pasar.

| Módulo | Qué hace | Estado |
|---|---|---|
| `generator` | Genera contraseñas con bytes aleatorios del sistema operativo, sin sesgo entre caracteres | En construcción |
| `vault` | Guarda las cuentas. La contraseña de cada una vive en un tipo propio que no se muestra al imprimirlo | En construcción |

Por qué se organizó así, y qué alternativas se descartaron, está en
[`docs/decisiones/0002-estructura-de-modulos.md`](docs/decisiones/0002-estructura-de-modulos.md).

---

<p align="center">
  <sub>Software libre bajo la licencia <a href="LICENSE">GPL-3.0</a>.</sub>
</p>
