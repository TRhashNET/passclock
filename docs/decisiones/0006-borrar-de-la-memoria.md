# 0006 · Borrar de la memoria los datos de las cuentas

- **Fecha:** 2026-12-10

Mientras la bóveda está abierta, los datos de cada cuenta están en claro en la memoria del
dispositivo: hace falta para mostrarlos, copiarlos o rellenarlos. Cuando un dato deja de usarse, la
memoria se libera, pero liberar no es borrar: el sistema solo la marca como libre, y el texto sigue
ahí hasta que algo escriba encima. Un volcado de memoria de la app lo encontraría aunque la cuenta
ya se haya borrado o la bóveda esté cerrada.

```mermaid
flowchart LR
    IN["Generador · formulario<br/>archivo de la bóveda (más adelante)"] --> MEM["Datos en claro<br/>en la memoria"]
    MEM -->|se usan| USE["Mostrar · copiar · guardar"]
    MEM -->|se sueltan| ZERO["Se escriben ceros encima"]
```

Esta decisión cierra dos pendientes de la [decisión 0003](0003-la-cuenta-y-su-contrasena.md):
borrar la contraseña de la memoria al soltarla, y qué hacer con las notas al imprimir la cuenta.

## Dos protecciones distintas

- **Borrar al soltar.** Cuando un dato deja de existir, se escriben ceros encima. Quien usa el dato
  no nota ninguna diferencia.
- **Ocultar.** El dato no sale al imprimir la cuenta ni en un log, y para leerlo hay que pedirlo a
  propósito. Es una molestia deliberada en cada sitio que lo usa.

No todos los datos necesitan las dos:

| Dato | Se borra al soltarlo | Se oculta |
|---|---|---|
| Nombre | Sí | No |
| Sitio | Sí | No |
| Usuario | Sí | No |
| Contraseña | Sí | Sí |
| Notas | Sí | No |

## Qué decidimos

- **Se borra toda la cuenta, no solo la contraseña.** La contraseña da acceso, pero el sitio y el
  usuario juntos dicen dónde tiene cuentas la persona y con qué correo: con eso se prepara un
  phishing dirigido, o se prueban en esos sitios contraseñas filtradas en otras brechas. Y las
  notas pueden guardar respuestas de seguridad.
- **Solo se oculta la contraseña.** El resto se muestra en pantalla todo el tiempo, y obligar a
  pedirlo a propósito no protegería nada. Las notas tampoco se ocultan.
- **Cada dato se borra por su cuenta, no la cuenta entera de una vez.** Al editar una cuenta, sus
  datos se reemplazan uno por uno y el valor viejo se suelta aunque la cuenta siga viva. Un
  formulario rechazado se suelta sin que llegue a existir ninguna cuenta. Si el borrado estuviera
  solo en la cuenta, esos datos se quedarían en la memoria. Por eso cada dato va dentro de un
  envoltorio que lo borra al soltarse, tanto en la cuenta como en el formulario.
- **Se usa el crate `zeroize`, versión 1.9.2.** Borrar a mano no sirve: al optimizar, el
  compilador ve que se escriben ceros en una memoria que nadie vuelve a leer y quita esa escritura
  por inútil. `zeroize` escribe los ceros de forma que el compilador no pueda quitarlos.
  - Lo mantiene RustCrypto, y la 1.9.2 salió el 17 de noviembre de 2026. No tiene dependencias, y
    su licencia (Apache-2.0 o MIT, a elegir) es compatible con la GPL-3.0 de passclock. Ni su
    documentación ni su repositorio mencionan una auditoría de seguridad.
  - Se usa sin su opción de anotaciones automáticas. Añadiría otro crate, y una anotación sobre la
    cuenta entera no cubriría la edición ni el formulario.
  - Se descartó `secrecy`, que oculta y borra a la vez todo lo que envuelve. Aquí solo se oculta la
    contraseña, y ella ya tiene su propio tipo para eso.
- **La contraseña del generador se arma en un espacio reservado desde el principio**, así que no
  deja copias al crecer. Sale como texto suelto, sin envoltorio, porque cruza enseguida a la app, y
  esa copia el núcleo no la puede borrar: envolverla solo añadiría una copia más, que se borraría
  sin que cambiara lo que queda expuesto.

## Lo que no protege

Borrar al soltar reduce mucho lo que encuentra un volcado de memoria, pero no lo deja en cero. La
propia documentación de `zeroize` lo presenta como higiene criptográfica, y deja fuera:

- **Las copias que deja un texto al crecer.** Cuando un texto se llena, se muda a un espacio más
  grande, y el viejo queda sin borrar. Se evita reservando el tamaño desde el principio.
- **Las copias temporales** que se hacen al mover un dato de un sitio a otro.
- **Los registros del procesador**, las casillas donde trabaja la CPU.
- **Que el sistema operativo pase esa memoria al disco** cuando le falta RAM.
- **Los fallos del propio procesador**, del tipo Spectre.
- **Las copias fuera del núcleo.** Lo que la app de Android muestra en pantalla vive en su propia
  memoria, que este crate no alcanza.

## Pendiente

- **Cómo se comprueba que un dato se borra.**

## Fuentes

- [`zeroize` 1.9.2](https://docs.rs/zeroize/1.9.2/zeroize/), en especial sus secciones sobre qué
  garantiza y sobre las copias en la pila y en el montón.
- [El historial de versiones de `zeroize`](https://github.com/RustCrypto/utils/blob/master/zeroize/CHANGELOG.md),
  en el repositorio de RustCrypto.
- *The Rust Programming Language*, capítulo 15, el trait `Drop`: el código que se ejecuta al
  soltar un valor. La versión instalada se abre con `rustup doc --book`.
