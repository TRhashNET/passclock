# Entidades de passclock

Archivo de trabajo, temporal. Aquí se define cada entidad del núcleo antes de ordenar los nombres y
las carpetas. No se commitea mientras no se decida qué queda de él.

De cada entidad se apunta primero lo que es hoy en el código, como punto de partida. Al definirla
se le añaden dos cosas: **qué es** y **qué atributos tiene**. Las relaciones entre entidades se
arman después, cuando estén todas definidas.

Las rutas son relativas a `crates/passclock/src/`.

## Entidades

### Vault

Hoy (`vault.rs`): `content: VaultContent`, `vault_key: VaultKey`, `vault_locks: Vec<VaultLock>` y
`path: PathBuf`. En el código de hoy solo existe la bóveda abierta: cerrada, solo está el archivo.

**Qué es:** una bóveda. Abierta o cerrada sigue siendo la misma bóveda: abierta y cerrada son
**estados** de ella, no entidades distintas. El estado no cambia lo que tiene, sino cómo lo tiene:
cerrada, su llave y sus elementos solo existen cifrados; abierta, están en claro en la memoria.

La bóveda y su archivo son **una sola entidad en estados distintos**: cerrada, es el archivo en
disco; abierta, vive en la RAM. El archivo es la forma de su estado cerrado (`FileHeader` y
`FileBody`, en «Formas»), no otra entidad. Lo que solo está en el archivo, como la marca `TRHN` y
`format_version`, describe cómo está escrito, no qué es la bóveda, y se queda en `FileHeader`: al
abrir, la bóveda pasa al modelo actual, y al guardar se escribe siempre con la versión más nueva.

Una bóveda tiene **metadata** y **datos**. Los datos son su contenido (`VaultContent`); la metadata
es lo demás, como su ruta (`VaultMeta`).

**Atributos:**

- `meta`: la metadata de la bóveda, de tipo `VaultMeta`.
- `content`: los datos de la bóveda, de tipo `VaultContent`.

### VaultMeta

Hoy no existe en el código.

**Qué es:** la metadata de una bóveda. No es la información que la bóveda guarda, sino lo que sirve
para identificarla y gestionarla.

**Atributos:**

- `path`: dónde vive la bóveda en ese aparato, sea el móvil o el escritorio.
- `vault_key`: la llave de la bóveda, de tipo `EncryptionKey`.
- `vault_locks`: las formas de abrir la bóveda, de tipo `VaultLock`.

### VaultContent

Hoy (`vault/content.rs`): `items: HashMap<ItemId, Item>`.

**Qué es:** el contenido de una bóveda, es decir, sus datos.

**Atributos:**

- `entries`: las cuentas, tarjetas… que guarda la persona, de tipo `VaultEntry` (hoy `items`).
- `settings`: las configuraciones de la bóveda. Todavía no existen en el código.

### VaultEntry (hoy `Item`)

Hoy (`vault/item.rs`): `name`, `notes` e `item_type: ItemType`. `ItemType` dice de qué clase es el
elemento; hoy solo existe `Account`. Su identificador, `ItemId` (un número de 128 bits al azar), no
es un campo del elemento: es la clave con la que lo guarda `VaultContent`.

**Nombre:** `Item` era demasiado genérico. Una cuenta y una tarjeta solo tienen en común que están
guardadas en la bóveda; con `Vault` delante, el nombre dice a qué pertenece. Lo concreto lo da su
clase.

**Qué es:** una entrada de la bóveda: la cuenta, la tarjeta…, lo que tiene credenciales.

Una cuenta **es un tipo de entrada**, como lo será la tarjeta. Es polimorfismo, como la entidad
figura: una figura puede ser un círculo o un triángulo, y cada uno tiene sus propios atributos. Cada
tipo de entrada fija sus credenciales: la cuenta, su usuario y su contraseña; la tarjeta, su número
y su CVV.

**Atributos** (por el momento):

- `id`: el número que identifica la entrada y que no cambia nunca, de tipo `VaultEntryId` (hoy
  `ItemId`, un número de 128 bits al azar). Hoy no es un campo de la entrada, sino la clave con la
  que la guarda `VaultContent`.
- `name`: el nombre que le pone la persona, como «Google personal».
- `notes`: las notas de la persona.
- `entry_type`: de qué tipo es la entrada (cuenta, tarjeta…), de tipo `VaultEntryType`. Hoy
  se llama `item_type: ItemType`.

### Credential

Hoy existe en parte: `Password` y, por debajo, `Secret`.

**Qué es:** aquello que sirve para acceder a cada cuenta o tarjeta. Una cuenta de Google *tiene*
credenciales, como su contraseña o una llave de acceso; la cuenta no *es* una credencial.

No es solo lo secreto: en la cuenta de hoy, el usuario también es una credencial. Por eso una
credencial no siempre es un secreto: el usuario se muestra y la contraseña se tapa.

Es una **categoría**: el usuario, la contraseña, el número de la tarjeta y el CVV son credenciales.
Cuáles tiene una entrada lo fija su tipo, cada una como un atributo propio, y no una lista igual
para todos: así no puede existir una tarjeta sin número ni una cuenta con CVV.

Como `Credential` pasa a ser este, el `VaultLockCredential` de hoy (lo que la persona presenta para
abrir un candado) pasa a llamarse `VaultCredential`.

### Account

Hoy (`vault/account.rs`): `site: Site`, `username` y `password: Password`.

**Qué es:** un tipo de entrada (`VaultEntry`). Tiene credenciales: hoy, el usuario y la contraseña.

**Atributos:**

- `service`: dónde se usa la cuenta: una web, una dirección IP o una app, de tipo `Service` (hoy
  `site: Site`).
- `username`: credencial: el usuario con el que la persona entra. Se muestra.
- `password`: credencial: la contraseña. Es secreta: se tapa.

### Service (hoy `Site`)

Hoy (`vault/site.rs`): una de tres formas. `Web` guarda un dominio registrable, `Ip` una dirección
IP, y `App { platform, id }` el identificador de una app en `Platform::Android` o `Platform::Ios`.

**Nombre:** `Site` era ambiguo: hace pensar en una web, y también puede ser una IP o una app. En
la pantalla ya se llamaba «Servicio».

**Qué es:** el servicio donde se usa una cuenta, como Google, WhatsApp o el router. Le dice a la
persona de qué servicio es la cuenta y, en la Fase 4, lo comparará el autocompletado para no
rellenar la contraseña en una página falsa.

**Formas:**

- `Web`: una web, guardada por su dominio registrable: de `https://accounts.google.com/signin` se
  guarda `google.com`.
- `Ip`: una web que se abre con su dirección IP, como `192.168.1.1`. Se guarda entera.
- `App`: una app, con `platform` (Android o iOS) e `id`, su identificador, como `com.whatsapp`.

### EncryptionKey (hoy `VaultKey` y la llave del candado)

Hoy son dos cosas distintas en el código. La `VaultKey` (`crypto/vault_key.rs`) es un tipo propio con
`bytes`, 32 bytes al azar. La llave del candado son 32 bytes sueltos (`Zeroizing<[u8; 32]>`) que
devuelven `create_lock_key`, `calculate_lock_key` y `derive_master_key`.

**Qué es:** una llave: 32 bytes que cifran y descifran. Las dos llaves de hoy son la misma cosa y
solo cambia lo que protegen, así que se agrupan en un solo tipo; lo que distingue a cada una es el
nombre del atributo o de la variable que la guarda:

- `vault_key` (en `VaultMeta`): la llave que cifra y descifra el contenido de la bóveda. Se crea al
  azar cuando nace la bóveda y no cambia nunca. En disco está siempre cifrada; cuando se descifra es
  porque vive en la RAM, y se necesita para leer los datos. En criptografía, la DEK (*data
  encryption key*).
- `lock_key`: la llave de un candado. Descifra la copia de la `vault_key` que guarda ese candado.
  No se guarda en ningún sitio: se calcula cada vez, como la de la contraseña maestra con Argon2id.
  En criptografía, la KEK (*key encryption key*).

La contraseña maestra **no es** una llave: es aquello de lo que se calcula la llave de su candado.
La llave del chip del móvil (para la huella) tampoco es de este tipo, porque nunca sale del chip:
`EncryptionKey` agrupa las llaves que pasan por la memoria de passclock.

**Nombre:** `Key` a secas chocaba con las llaves que la persona guarda (llaves SSH y de acceso, que
serán tipos de entrada) y con la clave del mapa. `CryptoKey` también podía confundirse con ellas,
porque son llaves criptográficas; pero esas firman, y esta cifra los datos de passclock.

**Atributos:**

- `bytes`: los 32 bytes que forman la llave.

### VaultLock

Hoy (`crypto/vault_lock.rs`): `encrypted_vault_key: EncryptedData` y
`vault_lock_type: VaultLockType`. `VaultLockType` dice de qué clase es; hoy solo existe
`MasterPasswordLock { salt, settings }`, donde `settings` es un `Argon2idSettings` con
`memory_kib`, `passes` y `lanes`.

**Qué es:** un candado o mecanismo de protección de la bóveda. Existen varios tipos de candados
con diferentes tipos de llaves, pero todos guardan la misma `vault_key`, solo que cifrada.

**Atributos:**

- `encrypted_vault_key`: la copia cifrada de la `vault_key` que guarda el candado.
- `vault_lock_type`: el tipo de candado, de tipo `VaultLockType`, que dice con qué credencial se
  abre.

**Tipos de candado** (`VaultLockType`): cada uno forma pareja, con el mismo nombre, con la
`VaultCredential` que lo abre.

- `MasterPassword { salt, settings }` (hoy `MasterPasswordLock`): se abre con
  `VaultCredential::MasterPassword`. Guarda la sal y los ajustes de Argon2id con los que se calcula
  su `lock_key` a partir de la contraseña maestra.
- Más adelante, `Biometric` y `RecoveryCode`, con sus campos por decidir.

### Argon2idSettings

Hoy (`crypto/derive.rs`): `memory_kib`, `passes` y `lanes`.

**Qué es:** los ajustes con los que Argon2id calcula la `lock_key` a partir de la contraseña
maestra: cuánta memoria usa, cuántas pasadas da y en cuántos carriles trabaja. Cada candado de
contraseña maestra guarda los suyos, así que, si passclock sube los ajustes en una versión futura,
los candados viejos se siguen abriendo con los ajustes con que se crearon.

**Nombre:** se queda.

### VaultCredential (hoy `VaultLockCredential`)

Hoy (`crypto/vault_lock.rs`): una de sus clases; hoy solo existe `MasterPassword(MasterPassword)`.

**Qué es:** un tipo de credencial, pero para la bóveda: lo que presenta la persona para acceder a
ella abriendo uno de sus candados. No es una llave: es aquello de lo que sale la `lock_key`. Hoy, la
contraseña maestra; más adelante, la huella y el código de recuperación.

**Nombre:** la credencial de la bóveda. El prefijo la separa de las credenciales de las entradas,
como `VaultEntry`. Se lee `VaultCredential::MasterPassword`, y más adelante
`VaultCredential::Biometric` y `VaultCredential::RecoveryCode`.

### Secret

Hoy (`secret.rs`): `value`, un texto que se borra de la memoria y no se muestra.

**Qué es:** un dato que debe estar oculto para las personas no autorizadas.

**Nombre:** se queda; dice exactamente lo que es.

### Password

Hoy (`secret/password.rs`): `secret: Secret`.

**Qué es:** la contraseña de una cuenta. Es una credencial secreta, y se guarda exactamente como la
escribió la persona.

**Nombre:** se queda: es la palabra que todos usan, y solo la cuenta la tiene (el PIN y el CVV de
una tarjeta tendrán sus propios tipos).

### MasterPassword

Hoy (`secret/master_password.rs`): `secret: Secret`, con la contraseña maestra ya preparada (sin
caracteres de control y normalizada).

**Qué es:** la contraseña maestra. Es la credencial de la bóveda que la persona sabe de memoria.
Antes de usarse se prepara: se quitan los caracteres de control y se unifican los espacios y la
forma Unicode, para que la misma contraseña maestra dé siempre la misma `lock_key`.

**Nombre:** se queda: es el término común en los gestores de contraseñas, y una contraseña maestra
es un tipo de contraseña. Se lee `VaultCredential::MasterPassword(MasterPassword)`.

## Formas de las entidades

Tipos que no son una entidad, sino la forma que toma una entidad en un momento concreto. Cada uno
se cuelga de su entidad cuando lleguemos a ella.

- `FileHeader` (`vault/storage/header.rs`): `format_version`.
- `FileBody` (`vault/storage/body.rs`): `vault_locks` y `data: EncryptedData`.
- `EncryptedData` (`crypto/encrypted_data.rs`): `nonce`, `ciphertext` y `tag`. Es cualquier cosa
  ya cifrada, sea lo que sea que había antes. Lo que hay dentro lo dice el nombre del atributo que
  la guarda, como `encrypted_vault_key` o `data`. El nombre se queda.
- `CreateItemDto`, `UpdateItemDto`, `CreateItemTypeDto` y `UpdateItemTypeDto`
  (`vault/item/dto.rs`); `CreateAccountDto` y `UpdateAccountDto` (`vault/account/dto.rs`).

## Organización del código

Se arma por partes, a medida que se cierran las entidades.

**La bóveda y su archivo:**

```text
vault.rs                Vault { meta, content }
vault/meta.rs           VaultMeta { path, vault_key, vault_locks }   (nuevo)
vault/content.rs        VaultContent { entries, settings }
vault/file.rs           open y save                                  (hoy storage.rs)
vault/file/header.rs    FileHeader: TRHN + format_version
vault/file/body.rs      FileBody: vault_locks + data
vault/file/error.rs     FileError                                    (hoy StorageError)
```

`storage` pasa a `file` porque es la bóveda en su forma de archivo, no un almacenamiento genérico.
`open` lleva la bóveda del archivo a la RAM y `save` escribe en el archivo lo que hay en la RAM.

## Relaciones (diagrama ER)

Es el diagrama aprobado en el lienzo de diseño. Trae su propia guía para leerlo, arriba a la
derecha.

![Diagrama ER de la bóveda de passclock](assets/diagrama-er.svg)
