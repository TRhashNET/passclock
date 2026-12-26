# El puente, por dentro

La app está escrita en Kotlin y el núcleo, en Rust. Entre los dos está el puente, que es la única
puerta: todo lo que la app puede pedirle a PassClock pasa por una de sus funciones, como los
endpoints de una API. El puente no decide nada. Recibe lo que manda la app, lo traduce, llama al
núcleo y traduce la respuesta.

Aquí están el mapa de todas esas funciones y, después, el recorrido completo de cada una.

## Cómo leer los mapas

Cada color es una zona: azul la app, amarillo el puente y verde el núcleo. El rosa es el chip del
móvil, y el celeste, el archivo donde se guarda la bóveda.

La línea roja discontinua es el límite de confianza. Dentro están las tres partes de PassClock, que
viajan juntas en la app instalada. Fuera quedan la persona, el chip y el archivo: PassClock los usa,
pero no los controla.

Lo que tiene el borde punteado todavía está por hacer.

## El mapa general

Se lee de izquierda a derecha. La app llama a una función del puente, y esa función llama a una del
núcleo. A la derecha se ve cuáles leen o guardan el archivo, y cuáles trabajan solo en la memoria.

Hay un solo camino que va al revés, el del chip. El núcleo necesita que el chip haga un cálculo, pero
solo la app sabe hablar con él. Por eso el núcleo se lo pide a la app a través del puente, y la
respuesta vuelve por el mismo sitio.

![Mapa de las funciones del puente, con la función del núcleo a la que llama cada una](assets/puente/mapa-del-puente.svg)

## Los recorridos

Se leen de arriba abajo, siguiendo los números. Dentro del núcleo, una tarjeta metida hacia la
derecha es una función a la que llama la de arriba. Lo que devuelve cada una está a la derecha,
después de la flecha.

### Preparar el código de recuperación

El código se crea antes que la bóveda, para que nadie se quede sin él. La app lo enseña, la persona
lo guarda fuera del móvil y después escribe sus últimos caracteres para demostrar que lo tiene. Si
algún día olvida su contraseña maestra, la app lee ese mismo archivo y saca el código.

Ninguna de estas funciones toca la bóveda. El orden lo pone la app en sus pantallas.

![Recorrido del código de recuperación: generarlo, guardarlo, confirmarlo y leerlo de su archivo](assets/puente/el-codigo-de-recuperacion.svg)

### Crear la bóveda

La bóveda nace con una llave al azar, que cifra las entradas, y con dos candados que guardan cada uno
una copia cifrada de esa llave. El de la contraseña maestra pasa por el chip, así que solo se abre en
ese móvil. El del código de recuperación no, para que sirva también si el móvil se pierde.

![Recorrido de crear la bóveda, desde la app hasta el archivo](assets/puente/crear-la-boveda.svg)

### Entrar en la bóveda

Se entra con la contraseña maestra, con el código de recuperación o con la huella. Las tres usan la
misma función, y solo cambia cómo se consigue la llave del candado. Si la credencial no es la
correcta, sale una llave distinta y el candado no se abre: no hay ninguna comprobación que saltarse.

![Recorrido de abrir la bóveda, con un camino para cada credencial](assets/puente/entrar.svg)

### Cambiar los candados

Con la bóveda abierta se puede activar la huella, quitarla o recuperar el acceso. Las cuentas no
cambian, porque los candados solo guardan la llave. Los de la contraseña maestra y el código de
recuperación son obligatorios: se pueden cambiar, pero no quitar.

Recuperar el acceso ocupa varias pantallas, pero es una sola llamada, la última. La app reúne la
contraseña maestra y el código nuevos, y los dos candados cambian juntos. Si la persona lo deja a
medias, la bóveda no ha cambiado y su código de antes sigue sirviendo.

![Recorrido de activar la huella, quitarla y recuperar el acceso](assets/puente/los-candados.svg)

### Trabajar con las entradas

Mientras la bóveda está abierta, sus entradas están en la memoria. Verlas no toca el archivo. Crear,
editar o borrar una lo vuelve a guardar entero. La contraseña de una cuenta solo sale hacia la app
cuando la persona pulsa el ojo o la copia.

![Recorrido de crear, editar, borrar y ver las entradas](assets/puente/las-entradas.svg)
