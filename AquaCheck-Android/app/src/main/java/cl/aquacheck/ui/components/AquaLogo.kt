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
        painter = painterResource(R.drawable.logo_aquachile_mark),
        contentDescription = "AquaChile",
        contentScale = ContentScale.Fit,
        modifier = modifier.width(ancho).aspectRatio(1f)
    )
}

@Composable
fun AquaMark(ancho: Dp = 42.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo_aquachile_mark),
        contentDescription = "AquaChile",
        contentScale = ContentScale.Fit,
        modifier = modifier.width(ancho).aspectRatio(1f)
    )
}

@Composable
fun AquaCheckLogo(ancho: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.logo_aquacheck), "AquaCheck", modifier.width(ancho).aspectRatio(1000f / 819f), contentScale = ContentScale.Fit)
}
@Composable
fun AquaChileLogoCompleto(ancho: Dp, modifier: Modifier = Modifier) {
    Image(painterResource(R.drawable.logo_aquachile), "AquaChile", modifier.width(ancho).aspectRatio(1128f / 240f), contentScale = ContentScale.Fit)
}
