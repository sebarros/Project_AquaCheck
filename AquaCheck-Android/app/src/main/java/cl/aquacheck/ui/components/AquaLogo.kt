package cl.aquacheck.ui.components

 

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.aquacheck.R

 
@Composable
fun AquaLogo(ancho: Dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo_aquacheck),
        contentDescription = "AquaCheck",
        contentScale = ContentScale.Fit,
        modifier = modifier.width(ancho).aspectRatio(1000f / 819f)
    )
}

 
@Composable
fun AquaMark(ancho: Dp = 34.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo_aquacheck_mark),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = modifier.width(ancho).aspectRatio(600f / 497f)
    )
}
