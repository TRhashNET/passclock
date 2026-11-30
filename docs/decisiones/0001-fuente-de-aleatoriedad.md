# 0001 · De dónde sale el azar de las contraseñas

- **Fecha:** 2026-11-30

Una contraseña solo es segura si nadie puede adivinarla. passclock no fabrica su propio azar: se lo
pide al sistema operativo, que es quien tiene acceso al hardware.

```mermaid
flowchart LR
    HW["Hardware<br/>eventos impredecibles"] -->|entropía| OS["Sistema operativo<br/>Windows · Android · iOS"]
    OS -->|bytes al azar| GR["getrandom"]
    GR -->|bytes al azar| CORE["Núcleo de passclock"]
    CORE -->|contraseña| APP["App"]
```

## Qué es la entropía

La entropía mide qué tan difícil es adivinar algo, y se cuenta en bits: cada bit duplica las
posibilidades. Por ejemplo, una contraseña de 16 caracteres elegidos entre 76 tiene unos 100 bits
de entropía, es decir, unos 2¹⁰⁰ resultados posibles. Ni probando miles de millones por segundo
alcanzaría la edad del universo para recorrerlos.

Esa imprevisibilidad no se puede calcular con una fórmula: tiene que venir del mundo físico.

- **El hardware la aporta.** El sistema operativo mide cosas que nadie controla con precisión: el
  instante exacto en que llegan las interrupciones del disco, la red o la pantalla táctil. Además,
  muchos procesadores traen un generador físico que mide ruido eléctrico.
- **El sistema operativo la mezcla y la estira.** Junta esa entropía y la usa como semilla de un
  generador criptográfico, que entrega tantos bytes como se le pidan. Ver los bytes que ya entregó
  no permite adivinar los siguientes.
- **`getrandom` es el intermediario.** Sabe cómo pedirle esos bytes a cada sistema operativo, así
  que passclock pide los bytes de la misma forma en todas las plataformas.

## Qué decidimos

- El azar se le pide al sistema operativo con `getrandom`, sin la librería `rand`.
- Ningún carácter puede salir más que otro: los bytes que romperían ese equilibrio se descartan.
- Si el sistema operativo falla, o entrega demasiados bytes inservibles seguidos, la app recibe un
  error en lugar de cerrarse o quedarse colgada.
- Una contraseña tiene entre 8 y 33 caracteres, y 16 por defecto.

## Pendiente

- Cómo borrar la contraseña de la memoria cuando deja de usarse.
- Qué opciones va a tener el usuario: qué tipos de caracteres usar y si excluir los que se
  confunden, como la O y el 0.

## Fuentes

- [`getrandom`](https://docs.rs/getrandom/0.4.3/getrandom/), el intermediario con el sistema
  operativo
- [La sección de seguridad de `ThreadRng`](https://docs.rs/rand/0.10.4/rand/rngs/struct.ThreadRng.html),
  donde `rand` explica por qué, para generar secretos, conviene pedir el azar directamente al
  sistema operativo
