package cl.aquacheck.ui.components

 

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import coil.compose.AsyncImage

@Composable
fun EvidenciaCard(
    titulo: String,
    descripcion: String,
    fotoUri: String,
    error: Boolean,
    onTomar: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true
) {
    val colorBorde = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
    AquaCard(
        modifier = modifier,
        borde = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
        espacio = 10.dp
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Text("Fotografía obligatoria", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(descripcion, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        if (fotoUri.isBlank()) {
            Column(
                Modifier
                .fillMaxWidth()
                .aspectRatio(2.2f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .drawBehind {
                drawRoundRect(
                    color = colorBorde,
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f,
                        12f)))
                )
                }
                .clickable(enabled = habilitado, onClickLabel = "Tomar foto", onClick = onTomar),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (habilitado) {
                    Icon(Icons.Outlined.AddAPhoto, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Tomar foto", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp))
                } else {
                    Text("Sin foto adjunta", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (error && habilitado) MensajeError("Adjunta la fotografía para continuar")
        } else {
            Box(Modifier.fillMaxWidth().aspectRatio(2.2f).clip(RoundedCornerShape(14.dp))) {
                AsyncImage(
                    model = fotoUri,
                    contentDescription = titulo,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(2.2f)
                )
                if (habilitado) Row(
                    Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable(onClickLabel = "Cambiar foto", onClick = onTomar)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Cambiar", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }
    }
}
