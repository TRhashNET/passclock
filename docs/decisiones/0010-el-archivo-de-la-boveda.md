# 0010 · El archivo de la bóveda

- **Fecha:** 2026-12-17

Hoy la bóveda vive solo en la memoria del aparato, y todo se pierde al cerrar la app. Esta decisión
fija cómo se guarda en un archivo. Es la decisión más cara de cambiar de todo el proyecto: lo que se
fije aquí queda escrito en el archivo de cada persona, y un cambio mal pensado obliga a migrar sus
bóvedas.

Está a medias, como la [decisión 0009](0009-el-cifrado-de-la-boveda.md): recoge lo que ya está
elegido y deja escrito lo que falta. Es el camino de ahora: si al construirlo aparece una opción
mejor, se cambia, mientras no exista la primera bóveda de verdad.

```mermaid
flowchart LR
    V["Marca y versión<br/>bytes fijos"] --> C["Cerraduras<br/>a la vista"]
    C --> E["Elementos<br/>cifrados en un solo bloque"]
```

## Qué decidimos

### La regla que manda: una actualización nunca rompe una bóveda

- **Una bóveda creada hoy tiene que abrir con cualquier versión futura de passclock.** La app va a
  crecer de a poco, con ideas nuevas, mientras la gente la usa, y ninguna actualización puede dejar
  a nadie sin sus contraseñas.
- **Cada vez que cambia lo que se guarda, sube el número de versión del archivo.** Por ejemplo, al
  añadir un dato nuevo a los elementos o una clase nueva de cerradura. La app nueva sigue sabiendo
  leer todas las versiones anteriores: lo que falta en un archivo viejo toma un valor por defecto, y
  el archivo se pone al día en el siguiente guardado, sin que la persona note nada.
- **Una app no abre una bóveda de una versión más nueva que la suya**: avisa de que hay que
  actualizar passclock. Si la abriera, ignoraría los datos que no conoce y, al guardar, los borraría
  sin avisar. Pasaría, por ejemplo, con un ordenador sin actualizar que abre una bóveda en la que el
  móvil ya guarda el historial de cambios. Esta comprobación tiene que estar desde la primera
  versión de passclock, porque a una app vieja no se le puede añadir después.

### Las tres partes del archivo

1. **La marca y la versión**, unos pocos bytes fijos al principio. La marca dice que el archivo es
   una bóveda de passclock, y la versión, cómo leer todo lo demás. Por eso su sitio y su forma no
   cambian nunca; solo cambia el número. Se escriben a mano, sin depender de ninguna librería.
2. **Las cerraduras**, a la vista, fuera del cifrado, porque hacen falta para conseguir la llave de
   la bóveda antes de descifrar nada. No exponen ningún secreto: cada una guarda la llave de la
   bóveda ya cifrada y lo necesario para abrirse, que en la de la maestra son la sal y los ajustes
   de Argon2id. Que cada cerradura guarde sus propios ajustes permite subirlos en el futuro sin que
   dejen de abrir las cerraduras creadas con los de antes. Si alguien cambia esos datos en el
   archivo, la cerradura simplemente no abre. Como llegarán clases nuevas de cerradura (la huella,
   la recuperación, las personas de confianza), se guardan con el mismo formato que los elementos.
3. **Los elementos**, todos juntos, cifrados en un solo bloque con la llave de la bóveda.

### Los elementos se cifran juntos, en un solo bloque

- **Se descartó cifrar cada elemento por separado.** Un solo bloque es lo más sencillo de
  construir, porque es una sola operación de cifrar y una de descifrar. Además, quien robe el
  archivo no puede saber cuántos elementos hay, cuánto mide cada uno ni cuál cambió entre dos copias
  del archivo. Y si alguien quita o cambia cualquier elemento, el bloque entero deja de descifrar.
- **El coste es volver a cifrar todos los elementos en cada guardado**, y no importa: una bóveda de
  cientos de cuentas ocupa pocos cientos de KB como mucho, y cifrarla tarda del orden de un
  milisegundo. Lo lento, Argon2id, solo se paga al abrir la bóveda, no al guardar.
- **Se guarda en cada cambio.** Al crear, editar o borrar un elemento, la bóveda se cifra y se
  escribe en el disco en ese momento; leer no escribe nada. No se espera a cerrar la app, porque
  Android puede cerrarla sin avisar y se perdería el último cambio.

### Cada dato se guarda con su nombre, en CBOR

- **La bóveda hay que convertirla para guardarla.** En la memoria es un árbol de datos unidos por
  referencias internas que solo valen mientras la app está abierta. Para guardarla, ese árbol se
  convierte en una fila de bytes, con reglas que digan dónde empieza y acaba cada dato. Al abrir, se
  hace el camino contrario. Estas dos conversiones se llaman serializar y deserializar.
- **La conversión la hace serde**, la librería habitual en Rust, a partir de la descripción de los
  propios tipos de passclock. Se descartó escribirla a mano: obligaría a mantener dos mitades, la que
  escribe y la que lee, que tienen que coincidir siempre. Un despiste no da ningún error; cruza
  datos, por ejemplo el usuario y la contraseña, y se descubre al intentar iniciar sesión.
- **Cada dato va con su nombre.** Un formato que solo guarda los valores en un orden fijo se
  descuadra en cuanto se añade un dato nuevo: una versión nueva leería la contraseña de un archivo
  viejo como si fuera el dato añadido. Con nombres, el orden no importa y lo que falta se nota. El
  coste es un archivo algo más grande, y los nombres no revelan nada, porque van dentro del bloque
  cifrado.
- **El formato es CBOR** (RFC 8949): el mismo modelo de datos que JSON, escrito en binario, y con un
  tipo propio para bytes sueltos, como el número de cada elemento o, más adelante, las llaves
  privadas. Se descartó JSON porque su ventaja, que se lee a simple vista, no sirve dentro de un
  bloque cifrado, y porque obliga a disfrazar los bytes de texto.
- **La librería es `cbor4ii`, versión 1.2.5, con su opción para serde.** Su licencia, MIT, es
  compatible con la GPL-3.0 de passclock. La mantiene una sola persona, pero publica a menudo
  (cuatro versiones entre septiembre y noviembre de 2026), su lectura está probada con datos al
  azar para buscar fallos, y solo depende de serde. Si un día la abandona, la versión fijada sigue
  funcionando, porque CBOR es un estándar cerrado, y su licencia permite mantenerla en passclock.
- **Se descartaron otras tres opciones.** `serde_cbor` está archivada y tiene un aviso de
  seguridad que la declara abandonada (RUSTSEC-2021-0127). `ciborium` la usa muchísima gente y la
  mantiene un equipo, pero no publica ninguna versión desde enero de 2024, y en un gestor de
  contraseñas los arreglos tienen que llegar. Escribir CBOR en passclock sería mucho código propio
  donde cada fallo es una bóveda que no abre.
- **La librería es para quedarse.** CBOR es un estándar, pero la forma en que cada librería escribe
  ciertos tipos de Rust no lo es, como advierte el propio README de `cbor4ii`. Cambiarla en el
  futuro exigiría probar antes que sigue leyendo bien las bóvedas guardadas.

### La extensión: `.trhn`

Los archivos de bóveda llevan la extensión `.trhn`, propia de passclock. La extensión solo le dice
al sistema operativo qué programa abre el archivo. Lo que identifica de verdad una bóveda es la
marca del principio, así que un archivo renombrado sigue reconociéndose, y passclock rechaza
cualquier archivo que no la lleve aunque tenga su extensión.

Se descartó `.trh` porque ya la usan otros dos programas: uno de datos topográficos (Traverse PC
Handheld) y otro de hardware (TeensyROM). Una extensión de cuatro letras deja menos coincidencias.

### Cada elemento conserva su número para siempre

Cada elemento tiene un número de 128 bits al azar que lo distingue de los demás, aunque dos se
llamen igual. Ese número se guarda en el archivo y no cambia nunca. Es lo que permitirá reconocer
el mismo elemento en dos aparatos, aunque se le haya cambiado el nombre. Se descartó usar un UUID:
es casi lo mismo y aquí no aporta nada.

## Pendiente

- **Comprobar que ningún programa conocido usa ya la extensión `.trhn`.**
- **Los bytes exactos de la marca y cuánto ocupa el número de versión.** Se fijan al escribir el
  código y después no pueden cambiar nunca.
- **Si cada aparato tiene su propia llave de la bóveda y sus propias cerraduras.** Se decide con la
  transferencia entre aparatos; el formato no cambia por ello.
- **Sincronizar las bóvedas de varios aparatos.** Si la bóveda está en el móvil y en el ordenador y
  se añade una cuenta en uno, quedan distintas, y sin internet ninguno se entera. El camino
  propuesto, todavía sin decidir, es sincronizar a mano cuando los dos aparatos están juntos, y
  unir las bóvedas elemento por elemento gracias a su número:
  - lo que solo está en uno se copia al otro;
  - si un elemento cambió en los dos, se queda el cambio más reciente y el otro pasa al historial,
    para no perder nada;
  - lo que se borró en uno se borra en el otro, para lo que hace falta guardar una marca de
    borrado, de forma que el elemento no vuelva a aparecer.

  Además, cada aparato avisaría de los cambios que tiene sin pasar al otro. Hará falta guardar la
  fecha de modificación de cada elemento y la marca de borrado, que se añadirán subiendo la versión.
  Antes de decidirlo, hay que comprobar cómo lo resuelven otros gestores que funcionan sin
  servidor, como KeePass.
- **Saber en qué aparatos está la bóveda.** Sin internet nadie lleva la cuenta desde fuera, pero la
  propia bóveda puede llevar dentro una lista de los aparatos por los que ha pasado. El camino
  propuesto, todavía sin decidir: al instalar passclock, cada aparato recibe un número al azar y un
  nombre; cada vez que dos aparatos se pasan la bóveda o se sincronizan, los dos se apuntan en la
  lista con la fecha; y como la lista viaja dentro de la bóveda y se une al sincronizar, todos
  acaban viendo a todos. La app lo mostraría así: «Esta bóveda está en: Móvil (hoy) · Ordenador
  (sincronizado hace 10 días)». Tiene dos límites:
  - solo conoce los aparatos que recibieron la bóveda a través de passclock: una copia del archivo
    hecha a mano, en un USB, una copia de seguridad o la nube, no aparece, porque ningún programa
    puede enterarse de que se copió un archivo;
  - un aparato perdido sigue en la lista hasta que la persona lo quite, lo que también sirve para
    recordarle que hay una copia por ahí. Sin internet no se puede borrar a distancia: esa copia
    queda protegida solo por sus cerraduras.

  La lista es un dato nuevo dentro del bloque cifrado, y se añadirá subiendo la versión, como la
  sincronización.
- **Ideas que entrarán con la regla de las versiones**: la fecha de creación de cada elemento y el
  historial de cambios.
- **Que guardar no deje en la memoria copias de los elementos en claro.** Se resuelve al escribir el
  código de guardar; no afecta al formato.
- **Comprobar con pruebas de ida y vuelta** que `cbor4ii` guarda y lee bien cada tipo de dato, en
  especial el número de 128 bits de cada elemento.

## Fuentes

- [RFC 8949](https://www.rfc-editor.org/rfc/rfc8949), que define CBOR.
- [serde](https://serde.rs), la librería de serialización de Rust.
- [El crate `cbor4ii` 1.2.5](https://crates.io/crates/cbor4ii/1.2.5) y
  [su repositorio](https://github.com/quininer/cbor4ii), en especial las secciones de
  compatibilidad y robustez de su README.
- [El crate `ciborium`](https://crates.io/crates/ciborium) y
  [su repositorio](https://github.com/enarx/ciborium).
- [RUSTSEC-2021-0127](https://rustsec.org/advisories/RUSTSEC-2021-0127.html), el aviso que
  declara abandonada `serde_cbor`.
