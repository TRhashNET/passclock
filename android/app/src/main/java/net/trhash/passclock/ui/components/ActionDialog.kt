package net.trhash.passclock.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy

/**
 * # Uso
 *
 * ¿Cómo se le pide a la persona que confirme algo sin salir de la pantalla? Con esta ventana, que
 * sale en el centro: un título, el contenido, «Cancelar» y el botón que lo confirma. También se
 * cancela al tocar fuera de ella o con el botón «atrás» del móvil.
 *
 * Es el `AlertDialog` de Material con el aspecto del boceto: el fondo oscuro de las tarjetas, un
 * borde fino y las esquinas redondas.
 *
 * # Parámetros
 *
 * - [title]: el título de la ventana.
 * - [confirmLabel]: lo que dice el botón que confirma.
 * - [onConfirm]: se llama al pulsarlo.
 * - [onDismiss]: se llama al cancelar, de cualquiera de las tres maneras.
 * - [isConfirmEnabled]: si se puede confirmar. Por defecto, sí.
 * - [hasSecret]: si dentro se escribe un secreto. La ventana no sale entonces en las capturas de
 *   pantalla, ni aunque el secreto esté tapado.
 * - [content]: lo que va entre el título y los botones, en una columna. Los textos toman la letra
 *   de la ventana si no se les pone otra.
 */
@Composable
fun ActionDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isConfirmEnabled: Boolean = true,
    hasSecret: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape: Shape = RoundedCornerShape(28.dp)
    val buttonModifier: Modifier = Modifier.heightIn(min = 48.dp)

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = onConfirm, modifier = buttonModifier, enabled = isConfirmEnabled) {
                Text(text = confirmLabel)
            }
        },
        modifier = Modifier
            // El ancho del boceto: la pantalla menos un margen a cada lado. El tope es para las
            // tabletas.
            .padding(horizontal = 24.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .border(width = 1.dp, color = colors.outlineVariant, shape = shape),
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = buttonModifier) {
                Text(text = "Cancelar", color = colors.onSurfaceVariant)
            }
        },
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            // La letra del boceto: algo más pequeña y junta que la de las pantallas, porque aquí
            // las líneas son más cortas.
            val textStyle: TextStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                lineHeight = 22.5.sp,
                letterSpacing = 0.sp,
            )
            ProvideTextStyle(textStyle) {
                Column(
                    // Se puede deslizar, por si no cabe con el teclado abierto o con la letra
                    // grande.
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = content,
                )
            }
        },
        shape = shape,
        // Los colores, explícitos: el fondo de las tarjetas y el texto sobre él.
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceVariant,
        // Una ventana como esta es distinta de la de la app, así que se protege aparte.
        properties = DialogProperties(
            securePolicy = if (hasSecret) SecureFlagPolicy.SecureOn else SecureFlagPolicy.Inherit,
            // Sin esto, Android estrecha la ventana y no llega al ancho del boceto.
            usePlatformDefaultWidth = false,
        ),
    )
}
