# 0013 · El código de recuperación, fuera del móvil

- **Fecha:** 2026-12-28

El código de recuperación abre la bóveda por sí solo. Si se queda en el mismo móvil, quien lo coja
desbloqueado entra sin la contraseña maestra, y quien lo pierda se queda también sin el código.
passclock no puede impedir que alguien lo guarde ahí, pero tampoco debe ponérselo fácil.

Cambia tres puntos de la [decisión 0012](0012-la-recuperacion-el-chip-y-la-huella.md). Todo lo demás
sigue igual: cómo es el código, el nombre del archivo y la comprobación de que se guardó.

| Antes | Ahora |
|---|---|
| El código se comparte, se guarda como archivo o se copia en un papel | Se comparte como archivo o se copia en un papel |
| El código se enseña una vez, al crearlo | Igual, y si la persona vuelve atrás se genera otro |
| El archivo lleva el nombre de la app, la versión y el código | Lleva también, al final, la frase «No modifiques este archivo.» |

## Qué decidimos

- **La app no ofrece guardar el archivo.** La ventana de Android para guardar deja elegir una USB,
  pero lo normal es aceptar la carpeta de descargas, que está en el mismo móvil. Quien quiera el
  archivo en una USB lo comparte con su ordenador y lo copia desde allí.
- **Un código que ya se enseñó no se vuelve a enseñar.** Si al comprobarlo la persona dice que no lo
  guardó, o vuelve atrás, la app genera otro y el anterior deja de valer. Volver a enseñar el mismo
  permitiría pasar la comprobación sin haberlo guardado.
- **El archivo pide que no se modifique.** Si cambia la primera línea o el código, deja de servir, y
  su dueño no lo sabría hasta necesitarlo. La frase no cuenta para qué sirve el archivo. Lo que
  alguien escriba debajo de ella no se lee, para que una nota no lo estropee. Sigue siendo la
  versión 1 del formato, porque todavía no existe ningún archivo de verdad.

## Lo que se descartó

- **Pasar el código con un QR.** Un QR solo lleva texto, y es la cámara del otro aparato la que
  decide qué hacer con él: no crea un archivo por sí solo. Los QR quedan para más adelante, para
  sincronizar la bóveda o llevarla a otro aparato.
- **Guardar el QR en la galería del móvil.** Un QR no esconde nada, porque cualquiera puede
  escanearlo, y muchas galerías se copian solas a la nube.
