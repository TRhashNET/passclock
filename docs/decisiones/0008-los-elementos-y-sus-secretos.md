# 0008 · Los elementos de la bóveda y sus secretos

- **Fecha:** 2026-12-11

La bóveda ya no guarda solo cuentas: guardará también tarjetas y, más adelante, llaves SSH y llaves
de acceso. Por eso cada cosa guardada es un **elemento**: lo que todos tienen en común, un nombre y
unas notas, más los datos propios de su **clase**. Hoy la única clase es la cuenta. Aparte, todo lo
que es secreto (una contraseña, un PIN, un CVV, una llave privada) se protege con una misma pieza
común, escrita una sola vez.

```mermaid
flowchart TD
    V["Bóveda"] --> E["Elemento<br/>nombre · notas"]
    E --> A["Cuenta<br/>sitio · usuario · contraseña"]
    E -.-> T["Tarjeta<br/>por diseñar"]
    E -.-> K["Llaves SSH y de acceso<br/>más adelante"]
    A --> P["Contraseña"]
    P --> S["Pieza común de los secretos<br/>no se muestra · se borra al soltarse"]
```

Esta decisión cambia dos puntos de la [decisión 0003](0003-la-cuenta-y-su-contrasena.md): el nombre
y las notas dejan de ser de la cuenta y pasan al elemento, y lo que protege a la contraseña pasa a
la pieza común de los secretos.

## Qué decidimos

### Un elemento con lo común, una clase con lo propio

- **Cada elemento tiene un nombre y unas notas**, sea de la clase que sea. El nombre es con el que
  la persona lo reconoce en la lista, y debe tener al menos tres caracteres sin contar los espacios
  de los extremos.
- **Los datos de cada clase van dentro del elemento.** Una cuenta guarda el sitio, el usuario y la
  contraseña. El usuario puede quedar vacío, porque hay cuentas que no lo tienen, como la del
  router de casa.
- **La tarjeta no cabía dentro de la cuenta.** No tiene sitio ni usuario, y tiene datos que la
  cuenta no tiene. Lo mismo pasará con las llaves. Con una clase para cada cosa, cada una lleva solo
  los datos que le corresponden.
- **Todas las clases se guardan juntas.** La bóveda tiene un solo listado de elementos, sean
  cuentas o tarjetas, así que la lista, la búsqueda y el historial se escriben una vez para todas.
  Cuando llegue una clase nueva, el propio lenguaje señala cada parte del código que tiene que
  atenderla, y no se puede olvidar ninguna.

### Crear y editar con formularios

- **Los elementos solo los crea la bóveda.** La app le entrega un formulario con los datos, y la
  bóveda revisa las reglas y arma el elemento. Ninguna regla se puede saltar, porque no hay otra
  forma de crearlo.
- **Para crear, el formulario trae todos los datos. Para editar, cada dato es opcional:** solo
  cambia lo que llega, y lo que no llega se queda como está. Así, cambiar el nombre de una cuenta
  no obliga a la app a mandar otra vez la contraseña: el secreto viaja entre la app y el núcleo solo
  cuando de verdad cambia. Para vaciar un dato se manda vacío, que no es lo mismo que no mandarlo.
- **El valor viejo se borra de la memoria al reemplazarlo**, como ya fijó la
  [decisión 0006](0006-borrar-de-la-memoria.md).
- **El sitio y los secretos no van como formulario: llegan ya construidos.** Cada uno se revisa a
  sí mismo al crearse, así que la app sabe que un sitio está mal en cuanto la persona lo escribe,
  antes de guardar, y el error le llega directo, sin atravesar la cuenta y el elemento. La regla que
  queda: lo que solo puede crear la bóveda entra como formulario; lo que se revisa solo entra ya
  hecho.

### Los secretos: una pieza común y una clase para cada uno

- **Todos los secretos comparten tres promesas:** no se muestran por accidente (al imprimirlos para
  depurar sale `***`), se borran de la memoria al soltarse y solo se entregan cuando alguien los
  pide a propósito. Esas tres cosas están escritas una sola vez, en una pieza común.
- **Cada clase de secreto es un tipo propio que lleva esa pieza dentro** y solo añade su forma. La
  contraseña acepta cualquier texto, también una que no generó passclock. El PIN, cuando llegue,
  solo aceptará dígitos.
- **Un tipo para cada clase, y no un solo tipo con una etiqueta.** Con una etiqueta, el PIN y el
  CVV de una tarjeta serían la misma cosa para el lenguaje, y cambiarlos de sitio por error pasaría
  sin aviso. Con un tipo para cada uno, ese error no compila. Los elementos sí llevan una etiqueta
  de clase porque la bóveda tiene que guardarlos todos juntos; un secreto, en cambio, siempre va en
  un campo que ya dice qué es.
- **Solo las clases de secreto pueden crear la pieza común.** Nadie de fuera puede fabricar un
  secreto suelto y saltarse la forma de su clase.
- **Cada clase se imprime con lo que imprime su pieza común**, sin repetir la protección en cada
  una. La condición es que todo texto secreto de una clase vaya dentro de la pieza común, nunca
  suelto.
- **Los secretos viven fuera de la bóveda**, al mismo nivel que ella y que el generador, porque el
  generador también los usará. Así el generador no depende de la bóveda para fabricar una
  contraseña.

## Lo que no protege

- **Un secreto fuera de la pieza común no avisa.** Si algún día una clase guarda un texto secreto
  suelto, saldría en claro al imprimirla y nada lo detectaría. Lo protege la condición de arriba,
  no el lenguaje.
- **Al imprimir una cuenta para depurar, el sitio y el usuario salen en claro.** Solo se oculta la
  contraseña, como decidió la [decisión 0006](0006-borrar-de-la-memoria.md).

## Pendiente

- **La tarjeta:** sus datos y las reglas del PIN y del CVV.
- **Qué pasa si llegan cambios de otra clase**, por ejemplo datos de una tarjeta para editar una
  cuenta. Hoy no puede ocurrir, porque la cuenta es la única clase.
- **El historial de cambios.** Editar reemplaza el dato, y ahí es donde se guardará la versión
  anterior.
- **Que el generador entregue cada clase de secreto**, una contraseña o un PIN, en vez de texto
  suelto. Las llaves no salen de caracteres al azar sino de un algoritmo criptográfico, y se
  decidirán junto con la criptografía.
- **Guardar la bóveda cifrada en un archivo.** Su formato tendrá que aceptar clases nuevas sin
  migrar las bóvedas ya guardadas.
- **Las pruebas de los elementos y los secretos**, cuando haya una versión estable.

## Fuentes

- *The Rust Programming Language*, capítulo 6 (los enums y `match`: la etiqueta de clase de cada
  elemento), capítulo 7 (los módulos y la privacidad: quién puede crear la pieza común), capítulo 9,
  en la sección sobre tipos propios para validar (por qué el sitio llega ya construido), y apéndice
  C (lo que imprime un tipo con su impresión automática). La versión instalada se abre con
  `rustup doc --book`.
