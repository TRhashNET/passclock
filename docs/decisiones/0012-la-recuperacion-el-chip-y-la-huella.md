# 0012 · La recuperación, el chip y la huella

- **Fecha:** 2026-12-22

Hasta ahora la bóveda tenía un solo candado, el de la contraseña maestra, y su llave salía solo de
Argon2id. Quien olvidara la contraseña maestra lo perdía todo, y quien robara el archivo podía
probar contraseñas en su propio ordenador. Esta decisión fija cómo funcionan las tres piezas que
faltaban para usar passclock con seguridad: el candado de recuperación, el chip del móvil y el
candado de la huella.

Completa la [decisión 0009](0009-el-cifrado-de-la-boveda.md), que ya planteaba las tres sin decir
cómo se hacían. Los nombres son los de la [decisión 0011](0011-las-entidades-y-sus-nombres.md).

```mermaid
flowchart TD
    M["Contraseña maestra"] --> A["Argon2id + sal"]
    A --> C1["Chip del móvil"]
    C1 --> LM["Candado de la<br/>contraseña maestra"]
    N["Número al azar<br/>guardado en el candado"] --> C2["Chip del móvil<br/>pide la huella"]
    C2 --> LH["Candado de la huella"]
    R["Código de recuperación<br/>creado al azar"] --> LR["Candado de recuperación"]
    LM & LH & LR --> V["Llave de la bóveda"]
```

## Qué decidimos

### El código de recuperación

**Qué es:** una credencial de la bóveda, como la contraseña maestra o la huella. Abre la bóveda
igual que ellas, aunque por dentro funcione distinto. La crea passclock al azar, la persona la
guarda, y sirve para recuperar el acceso cuando se olvida la contraseña maestra. En el código es
`RecoveryCode`, un tipo de `VaultCredential`.

Es un secreto, no una llave. De él sale la llave de su candado, igual que la del candado de la
contraseña maestra sale de ella con Argon2id; aquí basta con leer sus caracteres. Al sacarlo del
móvil toma la forma de un archivo, el archivo de recuperación, o de un papel.

- **Recupera el acceso, no la bóveda.** El archivo no lleva las cuentas. La copia de seguridad de la
  bóveda es otra función, y las dos no deben guardarse en el mismo sitio, porque juntas lo abren
  todo.
- **Son 32 bytes al azar, escritos en hexadecimal.** No pasa por Argon2id: hacer lento cada intento
  solo ayuda cuando lo que se adivina lo inventó una persona, y 32 bytes al azar no se pueden
  adivinar.
- **Su candado no pasa por el chip, a propósito.** Es lo que permite volver a entrar cuando se
  pierde el móvil y queda una copia de la bóveda.
- **El archivo es de texto normal, `passclock.txt`**, con el nombre de la app, la versión del
  formato y el código, en 16 grupos de 4 caracteres. Se abre en cualquier aparato sin tener
  passclock, y se puede copiar a mano en un papel.
- **El archivo no dice para qué sirve.** Quien entre en un correo ajeno busca palabras como
  «contraseña» o «recuperación». Se descartó quitar también el nombre de la app: años después, su
  dueño podría no reconocer el archivo y borrarlo. La explicación la da la app, no el archivo.
- **passclock no guarda el código.** Se enseña una vez, al crearlo, y después solo lo tiene la
  persona.
- **Una bóveda no nace sin él.** La introducción enseña el código y comprueba que se guardó antes de
  crear la bóveda, que nace ya con los dos candados. Si la persona cierra la app a mitad, no se ha
  creado nada y empieza de nuevo.
- **Hay varias formas de sacarlo del móvil:** compartirlo con cualquier app instalada (Bluetooth,
  WhatsApp, Gmail…), guardarlo como archivo, por ejemplo en una USB, o copiarlo en un papel.
  passclock sigue sin usar internet: lo envía la app que elige la persona. Antes de sacarlo, la app
  recomienda el papel o la USB, guardados en casa.
- **Antes de seguir, la app comprueba que se guardó**: oculta el código y pide escribir sus dos
  últimos grupos. Android no dice si un envío terminó bien, y así se descubre en el momento, no el
  día que haga falta. Funciona igual con el archivo y con el papel.

  Lo que escribe se compara con el crate `ctutils`, de RustCrypto, que mira siempre todos los
  caracteres. Así, lo que tarda la comparación no dice cuántos coinciden. PassClock ya lo llevaba
  dentro, porque lo usan los crates de cifrado.

### Recuperar el acceso

La persona dice que olvidó la contraseña maestra, carga el archivo o escribe el código, y elige una
contraseña maestra nueva. Después la app le enseña un código nuevo y comprueba que lo guardó, igual
que en la introducción.

- **Se cambian los dos candados, el de la contraseña maestra y el de recuperación.** El código usado
  deja de servir, porque acaba de pasar por el móvil y ya no está tan guardado como antes.
- **Cambian los dos o ninguno.** Hasta que la persona confirma que guardó el código nuevo, el viejo
  sigue abriendo la bóveda.
- **Las cuentas no se vuelven a cifrar**, porque la llave de la bóveda no cambia.
- **No es la misma pantalla que Ajustes.** A esta se llega con la bóveda cerrada. En Ajustes, con la
  bóveda abierta, cada candado se cambia por separado.

### El chip, en el candado de la contraseña maestra

- **El resultado de Argon2id pasa por el chip del móvil, y lo que devuelve es la llave del
  candado.** Para abrir hacen falta la contraseña maestra, la sal guardada en el archivo y ese
  móvil. Con el archivo en otro aparato, ni siquiera se puede saber si una contraseña es la
  correcta.
- **La operación es HMAC-SHA256**, un hash con llave. Con los mismos datos da siempre el mismo
  resultado, así que la llave del candado no se guarda: se calcula otra vez al abrir. Además,
  devuelve justo los 32 bytes que hacen falta. No es un cifrado ni tiene camino de vuelta, y no lo
  necesita, porque crear y abrir repiten el mismo cálculo.
- **El núcleo no sabe qué chip hay detrás.** Entrega 32 bytes y recibe otros 32. Cada app usa el
  chip de su sistema y cumple dos reglas: los mismos bytes de entrada dan siempre los mismos de
  salida, y la llave no sale del chip. HMAC-SHA256 es la forma de hacerlo en Android; en otro
  sistema puede ser otra operación, que se decide y se comprueba al hacer esa app.
- **La llave del chip no llega nunca a la app.** Android la guarda cifrada, y solo se descifra
  dentro de la zona segura del procesador, o en un chip aparte si el móvil lo tiene.
- **La llave de la contraseña maestra no exige la huella**, así que cambiar las huellas o el bloqueo
  de pantalla no la estropea. Desinstalar la app o restablecer el móvil de fábrica sí la borra. En
  esos casos se vuelve a entrar con una copia de la bóveda y el archivo de recuperación.
- **Un móvil sin zona segura no puede usar passclock.** En él, la llave la guardaría el propio
  Android, y quien controlara el sistema podría sacarla. La app lo comprueba antes de la
  introducción, para que nadie guarde sus cuentas y se entere después. Se descartó dejarla
  funcionar con un aviso: un móvil tan antiguo ya es peligroso por sí mismo.
- **El mínimo es Android 12.** La zona segura no basta: un móvil de hace muchos años puede tenerla y
  llevar otros tantos sin recibir parches. Con una versión anterior, Android no deja instalar
  passclock. Además, desde Android 12 el sistema dice exactamente dónde vive cada llave, y todo lo
  que hace falta para la huella existe ya en la versión 11. No se exige el chip aparte, porque es
  opcional para los fabricantes y dejaría fuera móviles actuales que sí son seguros.
- **El emulador de Android Studio cuenta como un móvil sin zona segura.** Se comprobó con el de
  Android 17: la app se detiene en el aviso, que es lo que debe hacer. Todo lo que viene después se
  prueba en un móvil real.

### La huella

- **La huella no da ningún dato.** Android la compara dentro de la zona segura y solo responde si
  coincide, de modo que no se puede calcular una llave a partir de ella. Lo que hace es desbloquear
  una segunda llave del chip, que exige la huella cada vez que se usa.
- **El candado guarda un número al azar, y su llave es el HMAC de ese número con la llave del
  chip.** El número va a la vista, como la sal: sin el chip y sin la huella no sirve de nada. Es la
  misma operación que en la contraseña maestra, con otra llave.
- **Hasta dónde llega el núcleo.** Garantiza que, sin la llave exacta, el candado de la huella no se
  abre. No puede saber de dónde salió esa llave: que el chip exija la huella lo garantiza cada app
  al crearla, y se prueba en un aparato real pidiendo el cálculo sin poner el dedo. El chip tiene
  que negarse.
- **Si se añade una huella nueva al móvil, el candado de la huella deja de servir.** Android
  inutiliza la llave del chip, para que quien conozca el PIN no pueda añadir su dedo y entrar. La
  app quita ese candado, explica por qué, pide la contraseña maestra y ofrece activar la huella otra
  vez.
- **Es opcional.** Si el móvil no tiene lector o no hay huellas registradas, la introducción se
  salta ese paso.

### Los candados son de cada aparato

Una copia de la bóveda lleva los candados del móvil donde se hizo. Fuera de él, la contraseña
maestra y la huella no la abren, porque falta su chip; solo la abre la recuperación. Al llevar la
bóveda a otro aparato, passclock crea allí candados nuevos, con el chip de ese aparato.

### Cada cambio de seguridad explica los pasos para no perder el acceso

Cada vez que se cambia algo que afecta a cómo se abre la bóveda, la app dice qué hay que hacer para
no quedarse fuera. Hace falta porque cambiar un candado no cambia las copias ya hechas: una copia
antigua se sigue abriendo con los candados que tenía. Si se cambia el archivo de recuperación, por
ejemplo, hay que hacer una copia nueva y borrar la anterior.

## Lo que no protege

- **El archivo de recuperación al alcance desde el mismo móvil.** Si está en un chat o en el correo,
  quien tenga el móvil desbloqueado puede usarlo para entrar sin la contraseña maestra.
- **Lo que pasa por la memoria de la app.** El resultado del chip y el código de recuperación cruzan
  un instante por la parte de Android, donde no se puede garantizar que se borren como en el
  núcleo. La llave de la bóveda sigue sin cruzar nunca.

## Lo que cambia para las bóvedas guardadas

El candado de la contraseña maestra calcula su llave de otra forma, así que las bóvedas de prueba
creadas antes dejan de abrir y hay que borrarlas. No se sube la versión del formato, por el mismo
motivo que en la decisión 0011: todavía no existe ninguna bóveda de verdad.

## Pendiente

- **El cierre al minuto sin uso**, en su propia rama, después de esta.
- **La copia de seguridad y los niveles de seguridad.** El camino propuesto: nivel 1, contraseña
  maestra y recuperación; nivel 2, la bóveda también fuera del móvil, en una copia o en passclock
  para ordenador; nivel 3, las personas de confianza. La introducción solo menciona la copia,
  porque al principio la bóveda está vacía; la app la recomienda cuando ya hay cuentas y avisa
  cuando se queda atrasada.
- **Las personas de confianza.** Tendrán su propio candado, con un código distinto del de
  recuperación y dividido en dos QR. Así se puede cambiar uno sin tocar el otro. Las dos partes
  juntas valen lo mismo que el archivo de recuperación. Falta elegir cómo se divide el código.
- **Si cada aparato tiene su propio archivo de recuperación**: se decide con la transferencia.

## Fuentes

- [El Keystore de Android](https://developer.android.com/privacy-and-security/keystore): la llave no
  entra en la app, dónde se guarda y cómo saberlo.
- [Las operaciones del Keystore](https://developer.android.com/reference/android/security/keystore/KeyProperties):
  HMAC-SHA256 desde Android 6.
- [La versión mínima de Android](https://developer.android.com/studio/publish/versioning): el sistema
  impide instalar la app en una versión anterior.
- [Cuándo se inutiliza una llave](https://developer.android.com/reference/android/security/keystore/KeyPermanentlyInvalidatedException).
- [El Keystore por dentro](https://source.android.com/docs/security/features/keystore), en la
  documentación del propio sistema.
- El código de Android 17 (API 37) instalado con el SDK: la ventana de la huella acepta un HMAC, y
  una huella nueva inutiliza por defecto las llaves que la exigen.
- [RFC 2104](https://www.rfc-editor.org/rfc/rfc2104), que define HMAC.
