# 0007 · El sitio de una cuenta

- **Fecha:** 2026-12-11

Cada cuenta guarda dónde se usa: una web o una app. Ese dato es el que decidirá, cuando llegue el
autocompletado, si la contraseña se ofrece en la página o la app que se tiene delante. Por eso no
se guarda como texto libre, sino como una **etiqueta del dueño**: dos formas de escribir el mismo
sitio tienen que dar la misma etiqueta, y un sitio distinto, una etiqueta distinta. Si alguien abre
una copia falsa de la página de su banco, la etiqueta de esa copia no coincide con la guardada y
passclock no ofrece nada.

```mermaid
flowchart LR
    WEB["Una web<br/>nombre · IP · dirección completa"] --> READ["Se lee como<br/>la lee el navegador"]
    READ -->|es una IP| IP["La IP entera"]
    READ -->|es un nombre| CUT["Se recorta al<br/>dominio registrable"]
    APP["Una app<br/>identificador y plataforma"] --> RULES["Reglas de<br/>su plataforma"]
    RULES --> ID["El identificador exacto"]
```

Esta decisión cierra el pendiente «el tipo del sitio» de la
[decisión 0003](0003-la-cuenta-y-su-contrasena.md).

## Qué decidimos

### Las webs: el dueño es el dominio registrable

- **De una web se guarda su dominio registrable**, la parte del nombre que alguien compra y
  controla. De `accounts.google.com` y de `mail.google.com` se guarda `google.com`, porque todo lo
  que cuelga de ese nombre tiene el mismo dueño, y una sola cuenta sirve en todos.
- **Se acepta un riesgo a cambio:** si una empresa deja abandonado uno de sus subdominios y otra
  persona se hace con él (*subdomain takeover*), passclock lo trataría como parte del mismo sitio.
  Distinguir cada subdominio obligaría a guardar una cuenta por cada uno.
- **Para saber dónde cortar se usa la Public Suffix List**, la lista que mantiene Mozilla con las
  terminaciones bajo las que cualquiera puede registrar un nombre: no solo `.com`, también `.co.uk`
  o `github.io`. Sin ella, de `banco.co.uk` se guardaría `co.uk`, y todas las webs del Reino Unido
  serían el mismo sitio.
- **La web se puede escribir de cualquier forma razonable:** solo el nombre, que es lo que dan los
  sistemas al autocompletar, o la dirección completa copiada del navegador. Del resto de la
  dirección (el esquema, el puerto, la ruta y lo que va después de `?`) no se guarda nada, porque
  no dice quién es el dueño.
- **Se lee como la lee el navegador**, siguiendo el mismo estándar. El nombre se pasa a minúsculas
  y las letras no latinas se convierten al formato que usa internet, así que un nombre escrito con
  letras de otro alfabeto que se parecen a las nuestras da otra etiqueta y no se confunde con el
  original. Y si una dirección intenta disfrazar su dueño, por ejemplo poniendo un nombre conocido
  delante de una arroba, se queda con el dueño real, igual que el navegador.
- **Solo se aceptan direcciones web.** Una dirección de otro tipo, como la de un correo o la de una
  app, se rechaza: si no, el nombre de una app podría leerse como el de una web y dar un sitio
  equivocado.
- **Una terminación que la lista no conoce se acepta.** Hace falta para los nombres de una red
  interna, como el de un disco en red de casa. passclock no puede saber si un nombre existe sin
  preguntarle a la red, y preguntar le diría a quien la vigile en qué sitios tiene cuentas la
  persona. Un nombre inventado no entrega la contraseña a nadie: solo serviría en una página que se
  llamara exactamente igual.

### Las IP: se guardan enteras

- **Una web que se abre con su dirección IP**, como la del router de casa, una impresora o un
  servidor propio, se guarda con la IP entera. Una IP no tiene dueño que recortar: cada una es una
  máquina distinta.
- **La IP se escribe en su forma estándar**, como hace el navegador, así que dos formas de escribir
  la misma IP dan el mismo sitio.

### Las apps: el identificador exacto y su plataforma

- **Android e iOS identifican cada app con un nombre al revés**, como `com.banco.app`. No existe una
  lista que diga quién es el dueño de cada uno, así que se guarda exacto: la versión de pruebas de
  una app es otra app.
- **Se guarda también la plataforma**, por dos razones. La primera: cada plataforma tiene sus
  reglas. Android acepta guion bajo y exige al menos un punto; iOS acepta guion, no exige puntos y
  no distingue mayúsculas de minúsculas. La segunda: cada tienda reparte los nombres por su cuenta,
  así que el mismo identificador puede ser de personas distintas en Android y en iOS. Sin la
  plataforma, una bóveda pasada de un Android a un iPhone podría ofrecer la contraseña a la app de
  otra persona. Añadirla más tarde habría obligado a migrar las bóvedas ya guardadas.
- **En iOS el identificador se guarda en minúsculas**, porque allí las mayúsculas dan igual. En
  Android se guarda tal cual.

### Las librerías

- **`url`, versión 2.5.9**, para leer nombres, IP y direcciones. Sigue el mismo estándar que los
  navegadores y la mantiene el proyecto Servo. Trae unas treinta dependencias, casi todas para
  entender los nombres con letras de otros alfabetos: es el precio de leer las direcciones igual
  que el navegador.
- **`psl`, versión 2.1.276**, para la Public Suffix List. Lleva la lista dentro, así que no necesita
  red, y publica una versión nueva cada vez que la lista cambia.
- Las dos tienen licencia MIT o Apache-2.0, a elegir, compatible con la GPL-3.0 de passclock.
- **Se descartaron `publicsuffix` y `addr`**, que hacen lo mismo que `psl` pero llevan dos y cuatro
  años sin una versión nueva.

## Lo que no protege

- **La lista se congela en cada versión.** passclock conoce las terminaciones que había cuando se
  compiló. Una terminación nueva no se reconoce hasta que se actualiza `psl`.
- **Las copias internas de `url`.** Mientras lee un nombre, la librería hace copias que passclock
  no controla, y esas no se borran de la memoria. La [decisión 0006](0006-borrar-de-la-memoria.md)
  solo cubre las copias propias.
- **El sitio no dice si la conexión es segura.** No guarda si la página usaba `https` ni en qué
  puerto estaba. Si se rellena en una página sin cifrar, y si el puerto importa en las IP, se
  decide con el autocompletado.
- **Las IP de las redes de casa se repiten.** El router de una casa y el de una cafetería pueden
  tener la misma IP y ser máquinas distintas, y casi nunca tienen un certificado que lo aclare.
  Cómo se rellena en una IP también se decide con el autocompletado.
- **El identificador no prueba que la app sea la auténtica.** Otra app instalada por fuera de la
  tienda puede usar el mismo nombre. Comprobarlo necesita la firma de la app, y se hará con el
  autocompletado.

## Pendiente

- **Las pruebas del sitio**, cuando haya una versión estable.
- **Cada cuánto se actualiza `psl`**, para que la lista no envejezca.
- **Con el autocompletado:** si se rellena en páginas sin cifrar, si el puerto distingue dos sitios
  en una IP, cómo se rellena en una IP y cómo se comprueba la firma de una app.

## Fuentes

- [La Public Suffix List](https://publicsuffix.org/), de Mozilla.
- [El estándar de URL de WHATWG](https://url.spec.whatwg.org/), el que siguen los navegadores y
  `url`.
- [`url` 2.5.9](https://docs.rs/url/2.5.9/url/) y [`psl` 2.1.276](https://docs.rs/psl/2.1.276/psl/).
- Las reglas del identificador en Android: [«Set the application ID»](https://developer.android.com/build/configure-app-module#set-application-id).
- Las reglas del identificador en iOS: [«CFBundleIdentifier»](https://developer.apple.com/documentation/bundleresources/information-property-list/cfbundleidentifier).
