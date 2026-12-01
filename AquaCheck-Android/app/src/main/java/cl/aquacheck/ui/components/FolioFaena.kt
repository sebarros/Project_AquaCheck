package cl.aquacheck.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cl.aquacheck.ui.theme.AzulMarino

@Composable
fun FolioFaena(folio: String) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(AzulMarino).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Outlined.Description, null, tint = Color.White, modifier = Modifier.size(27.dp))
        Column(Modifier.weight(1f)) {
            Text("FOLIO DE FAENA", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = .8f))
            Text(folio, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}
