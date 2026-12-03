# 0001 · De dónde sale el azar de las contraseñas

- **Fecha:** 2026-11-30
- **Actualizada:** 2026-12-03, con qué caracteres se usan y cómo se comprueba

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
- El usuario no elige qué caracteres usar: siempre entran los 76. Si pudiera quedarse solo con
  algunos, por ejemplo solo letras, debilitaría la contraseña sin darse cuenta.

## Cómo se comprueba

La probabilidad de que una contraseña se adivine, o de que dos se repitan, sale de una fórmula. Pero
esa fórmula solo vale si cada carácter tiene la misma probabilidad de salir. Medirla generando
contraseñas no sirve: para ver repeticiones habría que generar tantas como para atacarlas. Por eso
se prueba la pieza de la que depende la fórmula.

- **La conversión de byte a carácter no tiene sesgo.** Un byte solo puede valer de 0 a 255, así que
  el test los prueba todos: cada uno de los 76 caracteres sale exactamente 3 veces, y se descartan
  28 bytes. Es una prueba completa, no una estimación.
- **La longitud es la pedida.** De 8 a 33 caracteres sale exactamente esa longitud, y con 0, 7, 34
  o el número más grande posible el generador devuelve un error.
- **El generador no está roto.** Un millón de contraseñas no se repiten. No mide la probabilidad de
  repetición, pero detecta un generador que reutiliza bytes o devuelve siempre lo mismo.

Ningún test puede probar que el azar del sistema operativo sea impredecible. Por eso se le pide a
él, y no a un generador propio.

## Pendiente

- Cómo borrar la contraseña de la memoria cuando deja de usarse.
- Si conviene quitar del conjunto los caracteres que se confunden, como la O y el 0.
- Cómo probar los errores: el fallo del sistema operativo y demasiados descartes seguidos.

## Fuentes

- [`getrandom`](https://docs.rs/getrandom/0.4.3/getrandom/), el intermediario con el sistema
  operativo
- [La sección de seguridad de `ThreadRng`](https://docs.rs/rand/0.10.4/rand/rngs/struct.ThreadRng.html),
  donde `rand` explica por qué, para generar secretos, conviene pedir el azar directamente al
  sistema operativo
