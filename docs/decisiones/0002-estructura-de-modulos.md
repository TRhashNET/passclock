# 0002 · Cómo está organizado el código

- **Fecha:** 2026-11-30

## Cómo trabajamos

Primero se escribe el núcleo en su forma más simple que funcione, y después se va mejorando. La
estructura no se planea entera de antemano: cada pieza aparece cuando el código la necesita.

## Qué descubrimos

- **Un proyecto de Rust puede tener una librería y un programa.** Las apps de móvil solo pueden
  usar librerías, así que el núcleo de passclock es una librería. El programa de terminal la usa
  desde fuera, igual que lo hará una app.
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

- El núcleo es una librería, con un programa de terminal aparte para probarlo.
- El generador de contraseñas es un módulo propio. Sus errores y la parte que pide bytes al
  sistema operativo van en archivos aparte.
- El módulo elige uno por uno qué muestra hacia fuera.
- La parte que pide bytes solo es visible para el generador.

## Cómo está hoy

```
src/
├── lib.rs          la raíz del núcleo
├── main.rs         el programa de terminal
├── generator.rs    el generador de contraseñas
└── generator/
    ├── error.rs    sus errores
    └── random.rs   pedir bytes al sistema operativo
```

## Fuentes

- *The Rust Programming Language*, capítulos 6 (enums) y 7 (paquetes, crates y módulos). La versión
  instalada se abre con `rustup doc --book`.
