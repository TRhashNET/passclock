# 0011 · Las entidades de la bóveda y sus nombres

- **Fecha:** 2026-12-21

Los nombres del núcleo fueron saliendo a medida que se escribía el código. Cuando la bóveda ya se
guardaba en un archivo, muchos se parecían o no decían bien qué eran: «elemento», «caja»,
«cerradura», o una llave de la bóveda y una llave de candado que eran la misma cosa con dos formas
distintas. Lo que hoy se entiende porque se trabaja en ello a diario, dentro de un año costaría
reconstruirlo. Por eso, antes de seguir con las apps, se definió qué es cada pieza de la bóveda, se
dibujaron sus relaciones en un diagrama ER, y de ahí salieron los nombres y, al final, las
carpetas.

Las decisiones anteriores no se reescriben: cuentan lo que se decidió, con los nombres de su
momento. La tabla de «Los nombres que cambiaron» dice a qué corresponde cada uno hoy.

## Qué decidimos

### Cada pieza se define por lo que es

- **Primero las entidades, después los nombres y al final las carpetas.** De cada pieza se escribió
  qué es y qué atributos tiene. El nombre salió de esa definición, y la carpeta, del sitio que
  ocupa la entidad en el diagrama.
- **Lo que define una entidad es lo que es, no su estado.** Una bóveda abierta y una cerrada son la
  misma bóveda en dos estados; una llave que cifra datos y otra que cifra una llave son la misma
  clase de llave en dos papeles. Ni el estado, ni estar cifrado, ni vivir en un archivo hacen una
  entidad nueva.

### Los nombres que cambiaron

| Antes | Ahora |
|---|---|
| «elemento», `Item` | «entrada», `VaultEntry` |
| «clase», `ItemType` | «tipo», `VaultEntryType` |
| `ItemId` | `VaultEntryId` |
| «sitio», `Site` | «servicio», `Service` |
| «la maestra» | «contraseña maestra» |
| «caja» (decisión 0009) y «cerradura» (decisión 0010) | «candado», `VaultLock` |
| `MasterPasswordLock` | `VaultLockType::MasterPassword` |
| `VaultLockCredential` | `VaultCredential` |
| `VaultKey`, y la llave de cada candado, que eran bytes sueltos | `EncryptionKey`, en dos papeles: `vault_key` y `lock_key` |
| `storage` y `StorageError` | `file` y `FileError` |

Además, la bóveda quedó partida en dos: su metadata (`VaultMeta`, que es nueva) y su contenido
(`VaultContent`).

### Qué es cada entidad

#### Vault

**Qué es:** una bóveda. Abierta o cerrada sigue siendo la misma bóveda: abierta y cerrada son
**estados** de ella, no entidades distintas. El estado no cambia lo que tiene, sino cómo lo tiene:
cerrada, su llave y sus entradas solo existen cifradas; abierta, están en claro en la memoria.

La bóveda y su archivo son **una sola entidad en estados distintos**: cerrada, es el archivo en
disco; abierta, vive en la RAM. Por eso en el código solo existe la bóveda abierta: la cerrada es
el archivo. El archivo es la forma de su estado cerrado (`FileHeader` y `FileBody`, en «Las formas
de las entidades»), no otra entidad. Lo que solo está en el archivo, como la marca `TRHN` y
`format_version`, describe cómo está escrito, no qué es la bóveda, y se queda en `FileHeader`: al
abrir, la bóveda pasa al modelo actual, y al guardar se escribe siempre con la versión más nueva.

Una bóveda tiene **metadata** y **datos**. Los datos son su contenido (`VaultContent`); la metadata
es lo demás, como su ruta (`VaultMeta`).

**Atributos:**

- `meta`: la metadata de la bóveda, de tipo `VaultMeta`.
- `content`: los datos de la bóveda, de tipo `VaultContent`.

#### VaultMeta

**Qué es:** la metadata de una bóveda. No es la información que la bóveda guarda, sino lo que sirve
para identificarla y gestionarla.

**Atributos:**

- `path`: dónde vive la bóveda en ese aparato, sea el móvil o el escritorio.
- `vault_key`: la llave de la bóveda, de tipo `EncryptionKey`.
- `vault_locks`: los candados de la bóveda, de tipo `VaultLock`. Siempre hay al menos uno.

#### VaultContent

**Qué es:** el contenido de una bóveda, es decir, sus datos. Al guardar se cifra entero, en un
solo bloque.

**Atributos:**

- `entries`: las cuentas, tarjetas… que guarda la persona, de tipo `VaultEntry`.
- `settings`: las configuraciones de la bóveda. Llegarán más adelante; todavía no existen en el
  código.

#### VaultEntry

**Qué es:** una entrada de la bóveda: la cuenta, la tarjeta…, lo que tiene credenciales.

Una cuenta **es un tipo de entrada**, como lo será la tarjeta. Es polimorfismo, como la entidad
figura: una figura puede ser un círculo o un triángulo, y cada uno tiene sus propios atributos. Cada
tipo de entrada fija sus credenciales: la cuenta, su usuario y su contraseña; la tarjeta, su número
y su CVV.

**Nombre:** se descartó `Item`, que era demasiado genérico. Una cuenta y una tarjeta solo tienen en
común que están guardadas en la bóveda; con `Vault` delante, el nombre dice a qué pertenecen. Lo
concreto lo da su tipo.

**Atributos** (por el momento):

- `id`: el número que identifica la entrada y que no cambia nunca, de tipo `VaultEntryId`: un
  número de 128 bits al azar.
- `name`: el nombre que le pone la persona, como «Google personal».
- `notes`: las notas de la persona.
- `entry_type`: de qué tipo es la entrada (cuenta, tarjeta…), de tipo `VaultEntryType`, con los
  datos propios de ese tipo.

#### Credential

**Qué es:** aquello que sirve para acceder a cada cuenta o tarjeta. Una cuenta de Google *tiene*
credenciales, como su contraseña o una llave de acceso; la cuenta no *es* una credencial.

No es solo lo secreto: en la cuenta, el usuario también es una credencial. Por eso una credencial
no siempre es un secreto: el usuario se muestra y la contraseña se tapa.

Es una **categoría**, no un tipo del código: el usuario, la contraseña, el número de la tarjeta y
el CVV son credenciales. Cuáles tiene una entrada lo fija su tipo, cada una como un atributo
propio, y no una lista igual para todos: así no puede existir una tarjeta sin número ni una cuenta
con CVV.

No hay que confundirla con `VaultCredential`, que es lo que abre la bóveda, no una entrada.

#### Account

**Qué es:** un tipo de entrada (`VaultEntry`). Tiene credenciales: hoy, el usuario y la contraseña.

**Atributos:**

- `service`: dónde se usa la cuenta: una web, una dirección IP o una app, de tipo `Service`.
- `username`: credencial: el usuario con el que la persona entra. Se muestra.
- `password`: credencial: la contraseña, de tipo `Password`. Es secreta: se tapa.

#### Service

**Qué es:** el servicio donde se usa una cuenta, como Google, WhatsApp o el router. Le dice a la
persona de qué servicio es la cuenta y, en la Fase 4, lo comparará el autocompletado para no
rellenar la contraseña en una página falsa. Cómo se reconoce está en la
[decisión 0007](0007-el-sitio-de-una-cuenta.md), que todavía lo llama «sitio».

**Nombre:** se descartó `Site`, que era ambiguo: hace pensar en una web, y también puede ser una IP
o una app. En la pantalla ya se llamaba «Servicio».

**Formas:**

- `Web`: una web, guardada por su dominio registrable: de `https://accounts.google.com/signin` se
  guarda `google.com`.
- `Ip`: una web que se abre con su dirección IP, como `192.168.1.1`. Se guarda entera.
- `App`: una app, con `platform` (Android o iOS) e `id`, su identificador, como `com.whatsapp`.

#### EncryptionKey

**Qué es:** una llave: 32 bytes que cifran y descifran. La llave de la bóveda y la de cada candado
son la misma cosa y solo cambia lo que protegen, así que comparten un solo tipo; lo que distingue a
cada una es el nombre del atributo o de la variable que la guarda:

- `vault_key` (en `VaultMeta`): la llave que cifra y descifra el contenido de la bóveda. Se crea al
  azar cuando nace la bóveda y no cambia nunca. En disco está siempre cifrada; cuando se descifra es
  porque vive en la RAM, y se necesita para leer los datos. En criptografía, la DEK (*data
  encryption key*).
- `lock_key`: la llave de un candado. Descifra la copia de la `vault_key` que guarda ese candado.
  No se guarda en ningún sitio: se calcula cada vez, como la de la contraseña maestra con Argon2id.
  En criptografía, la KEK (*key encryption key*).

Sus bytes no salen nunca del módulo de criptografía: quien tiene una llave le pide que cifre o
descifre datos, o que cifre otra llave, como hace cada candado con la `vault_key`.

La contraseña maestra **no es** una llave: es aquello de lo que se calcula la llave de su candado.
La llave del chip del móvil (para la huella) tampoco es de este tipo, porque nunca sale del chip:
`EncryptionKey` agrupa las llaves que pasan por la memoria de passclock.

**Nombre:** `Key` a secas chocaba con las llaves que la persona guarda (llaves SSH y de acceso, que
serán tipos de entrada) y con la clave del mapa. `CryptoKey` también podía confundirse con ellas,
porque son llaves criptográficas; pero esas firman, y esta cifra los datos de passclock.

**Atributos:**

- `bytes`: los 32 bytes que forman la llave.

#### VaultLock

**Qué es:** un candado o mecanismo de protección de la bóveda. Existen varios tipos de candados
con diferentes tipos de llaves, pero todos guardan la misma `vault_key`, solo que cifrada.

**Atributos:**

- `encrypted_vault_key`: la copia cifrada de la `vault_key` que guarda el candado.
- `vault_lock_type`: el tipo de candado, de tipo `VaultLockType`, que dice con qué credencial se
  abre.

**Tipos de candado** (`VaultLockType`): cada uno forma pareja, con el mismo nombre, con la
`VaultCredential` que lo abre.

- `MasterPassword { salt, settings }`: se abre con `VaultCredential::MasterPassword`. Guarda la sal
  y los ajustes de Argon2id con los que se calcula su `lock_key` a partir de la contraseña maestra.
- Más adelante, `Biometric` y `RecoveryCode`, con sus campos por decidir.

#### Argon2idSettings

**Qué es:** los ajustes con los que Argon2id calcula la `lock_key` a partir de la contraseña
maestra: cuánta memoria usa, cuántas pasadas da y en cuántos carriles trabaja. Cada candado de
contraseña maestra guarda los suyos, así que, si passclock sube los ajustes en una versión futura,
los candados viejos se siguen abriendo con los ajustes con que se crearon.

**Atributos:**

- `memory_kib`: la memoria que usa, en KiB.
- `passes`: cuántas pasadas da sobre esa memoria.
- `lanes`: en cuántos carriles trabaja.

#### VaultCredential

**Qué es:** un tipo de credencial, pero para la bóveda: lo que presenta la persona para acceder a
ella abriendo uno de sus candados. No es una llave: es aquello de lo que sale la `lock_key`. Hoy, la
contraseña maestra; más adelante, la huella y el código de recuperación.

**Nombre:** la credencial de la bóveda. El prefijo la separa de las credenciales de las entradas,
como `VaultEntry`. Se lee `VaultCredential::MasterPassword`, y más adelante
`VaultCredential::Biometric` y `VaultCredential::RecoveryCode`.

#### Secret

**Qué es:** un dato que debe estar oculto para las personas no autorizadas. Se borra de la memoria
al soltarse y no se muestra al imprimirlo. Ni vacío ni con solo espacios es un secreto.

**Atributos:**

- `value`: el texto secreto.

#### Password

**Qué es:** la contraseña de una cuenta. Es una credencial secreta, y se guarda exactamente como la
escribió la persona.

**Nombre:** es la palabra que todos usan. Solo la tiene la cuenta: el PIN y el CVV de una tarjeta
tendrán sus propios tipos.

**Atributos:**

- `secret`: la contraseña, guardada como `Secret`.

#### MasterPassword

**Qué es:** la contraseña maestra. Es la credencial de la bóveda que la persona sabe de memoria.
Antes de usarse se prepara: se rechazan los caracteres de control y se unifican los espacios y la
forma Unicode, para que la misma contraseña maestra dé siempre la misma `lock_key`.

**Nombre:** es el término común en los gestores de contraseñas, y una contraseña maestra es un
tipo de contraseña. Se lee `VaultCredential::MasterPassword(MasterPassword)`.

**Atributos:**

- `secret`: la contraseña maestra ya preparada, guardada como `Secret`.

### Las formas de las entidades

Tipos que no son una entidad, sino la forma que toma una entidad en un momento concreto: en el
archivo, cifrada o al llegar desde un formulario.

- `FileHeader`: el principio del archivo de la bóveda, escrito a mano: la marca `TRHN` y
  `format_version`, la versión del formato.
- `FileBody`: el resto del archivo: `vault_locks`, los candados a la vista, y `data`, el contenido
  de la bóveda cifrado.
- `EncryptedData`: cualquier cosa ya cifrada, sea lo que sea que había antes, con su `nonce`, su
  `ciphertext` y su `tag`. Lo que hay dentro lo dice el nombre del atributo que la guarda, como
  `encrypted_vault_key` o `data`.
- `CreateVaultEntryDto`, `UpdateVaultEntryDto`, `CreateVaultEntryTypeDto`,
  `UpdateVaultEntryTypeDto`, `CreateAccountDto` y `UpdateAccountDto`: los formularios para crear y
  editar una entrada y los datos de su tipo. Crear pide todos los datos; editar, solo los que
  cambian.

### Cómo se organiza el código

Las carpetas del núcleo siguen a las entidades: cada una vive dentro de la que la contiene, como en
el diagrama. La cuenta vive dentro de la entrada y el servicio dentro de la cuenta; los candados,
dentro de la metadata de la bóveda. El puente hacia las apps copia esa misma forma.

El archivo vive también dentro de la bóveda y se llama `file`, no `storage`, porque es la bóveda en
su forma de archivo, no un almacenamiento genérico: abrir lleva la bóveda del archivo a la RAM, y
guardar escribe en el archivo lo que hay en la RAM.

La llave y el cifrado viven aparte, en `crypto`, y los secretos en `secret`, porque no dependen de
la bóveda.

El árbol completo, con lo que hace cada archivo, está en el [README](../../README.md).

### Las relaciones: el diagrama ER

El diagrama trae su propia guía para leerlo, arriba a la derecha.

![Diagrama ER de la bóveda de passclock](../assets/boveda/diagrama-er.svg)

## Lo que cambia para las bóvedas guardadas

Las bóvedas creadas antes de esta decisión ya no abren. El archivo guarda cada dato con su nombre
(ver la [decisión 0010](0010-el-archivo-de-la-boveda.md)), y varios de esos nombres cambiaron. No
se subió la versión del formato ni se escribió una conversión, porque todavía no existe ninguna
bóveda de verdad: la 0010 deja cambiar el formato libremente hasta entonces. Las bóvedas de prueba
hay que borrarlas.

## Pendiente

- **La tarjeta**, el siguiente tipo de entrada: sus credenciales y sus reglas.
- **Los ajustes de la bóveda**, que irán en su contenido, al lado de las entradas.
- **Los candados de la huella y del código de recuperación**, y lo que guarde cada uno.

## Fuentes

- *The Rust Programming Language*, capítulo 6 (los enums: cada tipo de entrada y cada tipo de
  candado es una variante con sus propios datos) y capítulo 7 (los módulos: la carpeta de cada
  entidad es también la frontera de su privacidad). La versión instalada se abre con
  `rustup doc --book`.
