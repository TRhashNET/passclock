# 0009 · El cifrado de la bóveda

- **Fecha:** 2026-12-15

La bóveda se guardará en un archivo, y ese archivo puede acabar donde no debe: en un backup, en la
nube, en un USB o dentro de un móvil robado. El cifrado es lo que hace que ese archivo, fuera de
las manos de su dueño, no sirva de nada.

Esta decisión está a medias: recoge lo que ya está elegido y deja escrito lo que falta, para no
tener que recordarlo de memoria. Es el camino de ahora, no uno definitivo: si al construirlo
aparece una opción mejor, se cambia. Lo que fija cómo se guarda una bóveda, como la preparación de
la maestra, solo es libre hasta que exista la primera bóveda de verdad; después, cambiarlo obliga
a migrar las que ya existan.

```mermaid
flowchart TD
    M["Contraseña maestra"] --> KM["Argon2id + sal<br/>+ chip del aparato"]
    KM --> CM["Caja de la maestra"]
    H["Huella"] --> CH["Caja de la huella<br/>chip del aparato"]
    R["Archivo de recuperación"] --> CR["Caja de la recuperación"]
    P["Dos personas de confianza<br/>una parte cada una"] --> CP["Caja de las personas"]
    CM & CH & CR & CP --> LB["Llave de la bóveda<br/>al azar"]
    LB --> E["Elementos cifrados<br/>XChaCha20-Poly1305"]
```

## Qué decidimos

### De qué protege el cifrado

- **Protege el archivo guardado**, esté donde esté. Por eso la llave nunca se guarda junto al
  archivo: sale de la contraseña maestra, que vive en la memoria de la persona.
- **No protege la bóveda abierta.** Mientras está abierta, los datos están en claro en la memoria
  del aparato, y ahí el cifrado ya no actúa. Eso lo cubre el **cierre automático**: la bóveda se
  cierra tras un minuto sin uso, siempre, esté la app delante o en segundo plano, y esté el móvil
  bloqueado o no.

### Una llave al azar y una caja por cada forma de abrir

- **Los elementos se cifran con una llave al azar**, creada una sola vez, al crear la bóveda. Nadie
  la elige ni la escribe, así que no se puede adivinar.
- **Cada forma de abrir la bóveda guarda su propia copia de esa llave, dentro de su caja**: la
  maestra, la huella, el archivo de recuperación y las personas de confianza. Abrir cualquiera de
  las cajas da la misma llave.
- **Cambiar la maestra solo rehace su caja.** Los elementos no se vuelven a cifrar, porque la llave
  de la bóveda no cambia. Lo mismo vale para recuperar el acceso con una maestra nueva.
- **Para cambiar la maestra hay que escribir la actual.** La huella abre la bóveda, pero no basta
  para cambiar la maestra. Quien la olvidó entra por la recuperación, no por la huella.
- **Si pasan 7 días sin escribir la maestra, la app la pide** y la huella deja de servir hasta que
  se escriba. La huella es un atajo, no una puerta propia. Así la persona no olvida la maestra, y
  si la olvidó, lo descubre mientras todavía tiene el aparato, que es cuando recuperar es fácil, y
  no el día que lo pierde. Si no la recuerda, entra por la recuperación. Sin el archivo de
  recuperación ni las personas a mano, la bóveda queda cerrada hasta conseguirlos.

### El algoritmo: XChaCha20-Poly1305

- **Es un cifrado autenticado**: además de esconder los datos, detecta cualquier cambio en el
  archivo. Con una llave equivocada, el descifrado simplemente falla. Por eso no hace falta guardar
  ningún resumen de la maestra para comprobar si es la correcta.
- **Cada guardado usa un número de un solo uso (nonce) nuevo, elegido al azar.** Ese número va en
  claro dentro del archivo y no es secreto, pero nunca debe repetirse con la misma llave. La misma
  llave cifrará la bóveda durante años y miles de guardados. Con 192 bits, elegirlo al azar no
  tiene ningún riesgo práctico de repetición, y no hace falta llevar la cuenta de cuántas veces se
  ha usado.
- **Se descartó AES-256-GCM.** Es igual de seguro, pero su número de un solo uso mide 96 bits, y
  elegido al azar obliga a vigilar cuántas veces se usa cada llave. XChaCha20 además es rápido en
  cualquier procesador, tenga o no instrucciones especiales para cifrar.
- **Resiste a los ordenadores cuánticos.** Un cifrado simétrico de 256 bits conserva un margen de
  sobra frente a ellos. Lo que llaman «postcuántico» afecta a la criptografía de llave pública, que
  llegará con las llaves SSH y quizá con la transferencia entre aparatos.

### El crate: `chacha20poly1305`, versión 0.11.0, con la opción `zeroize`

- **Lo mantiene RustCrypto**, como `zeroize` (ver la [decisión 0006](0006-borrar-de-la-memoria.md)).
  Está escrito en Rust puro, así que compila igual en Android, iOS y escritorio.
- **Su licencia** (Apache-2.0 o MIT, a elegir) es compatible con la GPL-3.0 de passclock. Pide
  Rust 1.85 o posterior.
- **Tuvo una auditoría de seguridad**, de NCC Group, publicada el 26 de febrero de 2020, sin
  hallazgos importantes. Revisó una versión muy anterior a la 0.11.0: lo que ha cambiado desde
  entonces no lo ha revisado nadie de fuera. A cambio, el proyecto sigue vivo: en diciembre de 2026
  seguía recibiendo cambios.
- **Funciona en tiempo constante** en los procesadores de passclock (ARM en los móviles, x86_64 en
  los ordenadores). Su propia documentación avisa de que no lo garantiza en procesadores que tardan
  distinto al multiplicar según los números, como algunos PowerPC de 32 bits.
- **Se activa su opción `zeroize`**, que no viene por defecto: borra de la memoria la llave que el
  cifrador guarda dentro cuando deja de usarse.
- **Se descartó escribir el algoritmo a mano.** Es corto y pasaría las pruebas, pero sus fallos
  peligrosos no se ven al usarlo: una multiplicación que tarda distinto según la llave, una
  comparación que filtra información por el tiempo, o un compilador que quita una protección al
  optimizar. Por eso la regla del proyecto es no escribir criptografía propia.

### La maestra se convierte en llave con Argon2id

La maestra no es una llave: es un texto que eligió una persona. **Argon2id** la convierte en la
llave de su caja.

- **Lento a propósito.** Argon2id llena un bloque grande de memoria y lo recorre varias veces, de
  forma que no haya atajo. No esconde nada: el algoritmo es público, y sus ajustes van en claro en
  el archivo. La seguridad sale del precio de cada intento, no del secreto. El objetivo es que
  tarde alrededor de un segundo al abrir la bóveda.
- **La memoria es lo que más frena a un atacante.** Una tarjeta gráfica tiene miles de núcleos
  para probar contraseñas a la vez, pero poca memoria para cada uno. Si cada intento exige mucha
  memoria, la mayoría de esos núcleos se queda sin trabajo.
- **La sal es un número al azar guardado junto al archivo.** Impide preparar el trabajo antes y
  obliga a atacar cada bóveda por separado, pero no encarece cada intento contra una bóveda.
- **El límite:** el atacante siempre tendrá un aparato más rápido que el de la persona. Argon2id
  multiplica el precio de cada intento, pero cuántos intentos hacen falta lo decide la maestra.
- **El crate: `argon2`, versión 0.6.0, con la opción `zeroize`.** Lo mantiene RustCrypto, su
  licencia (MIT o Apache-2.0, a elegir) es compatible con la GPL-3.0 de passclock y pide Rust 1.85
  o posterior. Su README no menciona ninguna auditoría. El riesgo es menor que con el cifrador por
  dos motivos: en Argon2 un fallo cambia la llave que sale, así que lo delatan los vectores de
  prueba oficiales del estándar; y gracias al chip, ni con un fallo se podría atacar el archivo en
  otra máquina. Se desactivan las dos opciones que trae por defecto: `password-hash`, que sirve
  para guardar un resumen de la contraseña y compararlo después, cuando aquí no se guarda nada de
  la maestra; y `getrandom`, porque la sal se pide al sistema operativo por la misma vía que el
  resto del azar de passclock.
- **La memoria de trabajo se borra al terminar.** Los 64 MiB que recorre Argon2id guardan, al
  final del cálculo, lo necesario para rehacer la llave sin conocer la maestra. El crate ofrece
  una forma cómoda de calcular que reserva esa memoria por su cuenta, pero la suelta sin borrarla,
  aun con su opción `zeroize`. Por eso passclock la reserva y la borra al terminar, como los demás
  secretos (ver la [decisión 0006](0006-borrar-de-la-memoria.md)). Sin este borrado, quien leyera
  la memoria del aparato después de cerrar la bóveda, y tuviera el aparato a mano, podría abrir la
  caja de la maestra usando el chip, sin saber la maestra.
- **Los ajustes: la segunda opción recomendada del estándar** (RFC 9106): 64 MiB de memoria,
  3 pasadas, 4 carriles, una sal de 128 bits y una salida de 256 bits, que es lo que mide la llave
  de XChaCha20. La primera opción recomendada pide 2 GiB, y el ejemplo del estándar para cifrar un
  disco pide 6 GiB: ninguna de las dos cabe en un móvil. Como el chip ya impide atacar el archivo
  en otra máquina, no hace falta apurar más.
- **Antes de Argon2id, la maestra se prepara con una versión reducida del perfil OpaqueString**
  del estándar de contraseñas (RFC 8265), escrita en passclock. Una «ñ» puede guardarse por dentro
  como un solo carácter o como una «n» con una tilde encima, según el teclado: sin preparar, la
  misma maestra escrita en dos aparatos daría dos llaves distintas, y la caja no abriría. La
  preparación convierte los espacios raros en el espacio normal, respeta las mayúsculas y aplica la
  forma de normalización NFC de Unicode, que deja la ñ siempre igual. Rechaza la maestra si lleva
  caracteres de control, como el tabulador, o si queda vacía después de prepararla.
  - **La diferencia con el estándar:** no rechaza los demás caracteres que prohíbe el RFC, como los
    de uso privado o los que Unicode aún no ha asignado. Ningún teclado normal los produce, y el
    RFC completo exige clasificar cada carácter de Unicode con unas tablas propias, donde un error
    ya no se podría corregir.
  - **NFC lo hace el crate `icu_normalizer`**, versión 2.4.0, parte de ICU4X, el proyecto del
    propio Consorcio Unicode. Ya venía dentro de passclock, porque lo usa el crate que lee el sitio
    de las cuentas, así que no añade nada al tamaño de la app. Su licencia, Unicode-3.0, es
    permisiva. Se descartó `unicode-normalization`, que habría sido una dependencia nueva. Unicode
    garantiza que la forma NFC de un carácter ya asignado no cambia en sus versiones futuras, así
    que actualizar el crate no cambia ninguna maestra. Lo demás es poco código, escrito en
    passclock.
  - **Los espacios raros son una lista fija, escrita en passclock**: los 16 caracteres que Unicode
    15 pone en la categoría «separador de espacio», menos el espacio normal. Un teclado puede
    producir cualquiera de ellos; en un Mac, por ejemplo, Opción + espacio escribe el espacio de no
    separación. Se descartó preguntarle la categoría al crate `icu_properties`, también de ICU4X,
    porque Unicode a veces cambia la categoría de un carácter que ya existe: el espacio de ancho
    cero era un «separador de espacio» en Unicode 3.2 y hoy ya no lo es. Con el crate, una
    actualización así cambiaría la llave de las maestras que llevan ese carácter, y dejarían de
    abrir. La lista fija tiene un coste menor: si Unicode añade un espacio nuevo, no se convierte y
    se trata como cualquier otro carácter, así que la maestra que lo lleve abre siempre que se
    escriba igual.
  - **Se descartaron dos crates que implementan el RFC.** `precis-profiles` lo implementa entero,
    pero lo mantiene una sola persona. `opaque-string` casi no lo usa nadie.
  - **Solo se prepara la maestra.** Las contraseñas de las cuentas se guardan tal cual las escribió
    la persona, porque quien las compara es cada sitio.
  - **Esta preparación no puede cambiar nunca.** Con otra, las maestras de las bóvedas ya creadas
    darían otra llave y dejarían de abrir.

### La caja de la maestra, atada al chip del aparato

La llave de la caja de la maestra sale de Argon2id **y** de una operación que solo puede hacer el
chip de seguridad del aparato: el Keystore en Android, el Secure Enclave en Apple, el TPM en un
ordenador. Ese chip guarda una llave propia que no deja sacar
de ninguna forma: solo la usa.

Así, el archivo robado no se puede atacar en otra máquina, porque cada intento necesita el chip de
ese aparato. Las otras cajas tampoco se pueden adivinar, siempre que el código de recuperación y
las partes de las personas sean números al azar suficientemente largos. El coste es que la maestra
ya no abre una copia del archivo en otro aparato.

**Recuperar: la persona perdió algo.** «Recuperación» es el archivo de recuperación o las dos
personas de confianza.

| Qué pasó | Sin chip | Con chip |
|---|---|---|
| Cambia de móvil y aún tiene el viejo | Transferencia y maestra | Igual |
| Pierde el móvil, pero tiene el ordenador | Transferencia desde el ordenador | Igual |
| Olvida la maestra, pero tiene el aparato | Recuperación y maestra nueva | Igual |
| Pierde su único aparato, tiene una copia del archivo y recuerda la maestra | Copia y maestra | **Copia y recuperación**: el coste |
| Pierde su único aparato y olvida la maestra, pero tiene una copia | Copia y recuperación | Igual |
| No tiene ni aparato ni copia | Perdida | Perdida |

**Proteger: el atacante consigue algo.**

| Qué consigue el atacante | Sin chip | Con chip |
|---|---|---|
| Una copia del archivo (backup, nube, USB) | La ataca en su máquina; lo frenan Argon2id y la fuerza de la maestra | **Nada que atacar** |
| Una copia del archivo y la maestra (filtrada, o vista al escribirla) | **Abre todo** | **No le basta**: le falta el aparato |
| El móvil, y logra sacar el archivo | Se lo lleva a su máquina | Cada intento tiene que pasar por ese móvil, a su velocidad |
| El móvil con la bóveda abierta | Cierre automático al minuto | Igual |
| Una copia del archivo y la recuperación | Abre todo | Igual |

Con el chip se pierde una vía de recuperación y se ganan las tres primeras filas de protección:
mucha más seguridad por un precio barato.

Antes de este camino se descartaron otros tres:

- **Los mismos ajustes en todos los aparatos, pensados para el más débil.** Todos pagan el precio
  del móvil más lento, y aun así el atacante sigue atacando en su máquina.
- **Medir cada aparato y darle sus propios ajustes.** El ordenador queda mejor protegido, pero la
  maestra es la misma en todos: el atacante elige el archivo del aparato más débil.
- **Una clave secreta extra, guardada en el aparato y mezclada con la maestra.** Protege una copia
  del archivo que salga sin el aparato, pero quien se lleva el aparato se lleva las dos cosas.

### Dónde vive en el código

- **Todo el cifrado vive en el núcleo**, el que comparten todas las apps: Android, iPhone, Mac,
  Windows y Linux. Se escribe una sola vez y se comporta igual en todas. Si cada app hiciera su
  parte, serían cinco implementaciones y cinco sitios donde equivocarse.
- **La llave de la bóveda nunca cruza el puente hacia la app.** La app no la necesita: pide la
  lista, un elemento o un secreto, y el núcleo usa la llave por dentro. En la app no se podría
  borrar de la memoria, y bastaría un descuido, como un log o un informe de error, para filtrarla.
  Al cerrar la bóveda, el núcleo borra su copia en claro. En el disco solo existe dentro de las
  cajas, cifrada.
- **El chip entra al núcleo como una interfaz que cada app implementa**, igual que una estrategia.
  El núcleo define la operación que necesita y la llama sin saber quién está detrás: Android la
  cumple con el Keystore, Apple con el Secure Enclave, y Windows y Linux con el TPM. Así el núcleo
  sigue sin saber nada de ninguna plataforma.

## Lo que no protege

- **La bóveda abierta.** Sus datos están en la memoria del aparato; lo cubre el cierre automático y
  el borrado de memoria de la [decisión 0006](0006-borrar-de-la-memoria.md).
- **Una copia del archivo junto con la recuperación.** Quien tenga las dos cosas abre la bóveda,
  porque la caja de la recuperación no depende del chip, a propósito. Por eso el archivo de
  recuperación se guarda fuera del aparato, y las personas de confianza son dos.
- **Una maestra débil, con el aparato en la mano.** Quien tenga el móvil y logre usar su chip puede
  probar contraseñas en él, a la velocidad del móvil. Argon2id lo frena; solo una maestra fuerte lo
  detiene.
- **Una bóveda sin aparato y sin copia.** Se pierde para siempre: passclock no usa internet y no
  hay nube que la guarde.

## Pendiente

- **Comprobar que las pruebas del crate `argon2` usan los vectores oficiales del estándar.**
- **Medir en un móvil real** que esos ajustes de Argon2id tarden alrededor de un segundo.
- **Comprobar en la documentación de Android, Apple y Windows cómo se comporta el chip**: cuándo
  borra su llave, y qué hacer en un ordenador que no tenga.
- **Que cada aparato tenga su propia llave de la bóveda y sus propias cajas**, y cómo se rehacen al
  transferir: se decide con la transferencia, porque no cambia el formato del archivo (ver la
  [decisión 0010](0010-el-archivo-de-la-boveda.md)).
- **Qué funciones ofrece el núcleo a las apps**, y qué pasa por la interfaz del chip.
- **Comprobar en la documentación de UniFFI 0.33** que una interfaz del núcleo se puede implementar
  desde Kotlin y desde Swift.

## Fuentes

- [El crate `chacha20poly1305` 0.11.0](https://crates.io/crates/chacha20poly1305/0.11.0) y
  [su documentación](https://docs.rs/chacha20poly1305).
- [El README del crate](https://github.com/RustCrypto/AEADs/tree/master/chacha20poly1305), en
  especial su sección de seguridad: la auditoría y el aviso sobre el tiempo constante.
- [El informe de NCC Group](https://research.nccgroup.com/2020/02/26/public-report-rustcrypto-aes-gcm-and-chacha20poly1305-implementation-review/),
  del 26 de febrero de 2020.
- [RFC 8439](https://www.rfc-editor.org/rfc/rfc8439), que define ChaCha20-Poly1305.
- [El crate `argon2` 0.6.0](https://crates.io/crates/argon2/0.6.0),
  [su documentación](https://docs.rs/argon2) y
  [su README](https://github.com/RustCrypto/password-hashes/tree/master/argon2).
- [RFC 9106](https://www.rfc-editor.org/rfc/rfc9106), que define Argon2 y trae sus vectores de
  prueba. Los ajustes salen de su sección 4.
- [RFC 8265](https://www.rfc-editor.org/rfc/rfc8265#section-4), sección 4: qué es una contraseña y
  el perfil OpaqueString.
