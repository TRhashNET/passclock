# 0003 · La cuenta y cómo protege su contraseña

- **Fecha:** 2026-12-03

Una cuenta guarda los datos para iniciar sesión en un sitio o una app: un nombre, el sitio, el
usuario, la contraseña y unas notas. La contraseña no se guarda como texto suelto sino dentro de un
tipo propio, para que no pueda salir por descuido: ni al imprimir la cuenta, ni en un log, ni en un
mensaje de error.

```
Account
├── name       "Cuenta de prueba"
├── site       "example.com"
├── username   "usuario-de-prueba"
├── password   Password ──► se imprime como ***
└── notes      "Notas de prueba"
```

## Qué decidimos

- **La contraseña tiene su propio tipo, `Password`.** Al imprimirlo con `{:?}` muestra `***`. Su
  `Debug` está escrito a mano porque el automático imprimiría el texto tal cual.
- **Para ver el texto hay que llamar a `expose()`.** El nombre es un aviso: cada sitio del código
  que lo usa está exponiendo el secreto, y basta con buscar `expose` para encontrarlos todos.
- **La cuenta usa el `Debug` automático.** Imprime cada campo con su propio `Debug`, así que en el
  de la contraseña usa el de `Password` y muestra `***`.
- **Los campos de la cuenta son privados.** Nadie de fuera puede cambiarlos directamente. Se leen
  con un método por campo, que los devuelve prestados. `password()` devuelve el `Password`, no el
  texto: para verlo hay que escribir `account.password().expose()`.
- **La cuenta se queda con la contraseña, no la copia.** `Account::new` recibe el `Password` sin
  `&`, así que pasa a ser de la cuenta y la variable que se le pasó deja de servir. Hay una sola
  copia del secreto, y un solo momento en que deja de existir: cuando se suelta la cuenta.
- **`Password` no se puede comparar con `==`.** No hace falta todavía, y cuando haga falta será
  con una comparación en tiempo constante.
- **El sitio es, de momento, texto.** Reconocer a qué cuenta corresponde una web o una app necesita
  un tipo propio, que se diseñará junto con esa búsqueda.

## Cómo se comprueba

- **`Password`:** al imprimirla no aparece su texto, y `expose()` devuelve el mismo texto con el
  que se creó.
- **`Account`:** cada método devuelve el dato con el que se creó la cuenta, y al imprimir la cuenta
  no aparece la contraseña. Este último test protege a la cuenta aunque el de `Password` siga
  pasando: si algún día el campo volviera a ser texto, o el `Debug` de la cuenta se escribiera a
  mano usando `expose()`, fallaría.

## Pendiente

- **Borrar el texto de la memoria al soltar la contraseña.** Liberar la memoria no la borra: las
  letras siguen ahí hasta que algo las sobrescriba. Es lo mismo que quedó pendiente en la
  [decisión 0001](0001-fuente-de-aleatoriedad.md).
- **Las notas salen al imprimir la cuenta.** Pueden guardar datos sensibles, como respuestas de
  seguridad, y hoy se imprimen como texto.
- **El tipo del sitio.** Tiene que estar diseñado antes de guardar la bóveda en disco, para no
  tener que migrar los datos de nadie.

## Fuentes

- *The Rust Programming Language*, capítulos 4 (propiedad y préstamos) y 5 (structs y métodos). La
  versión instalada se abre con `rustup doc --book`.
- [`std::fmt::Debug`](https://doc.rust-lang.org/std/fmt/trait.Debug.html), cómo se escribe un
  `Debug` a mano.
- [Rust API Guidelines, C-GETTER](https://rust-lang.github.io/api-guidelines/naming.html#getter-names-follow-rust-convention-c-getter),
  por qué los métodos que leen un campo se llaman como el campo, sin `get_`.
