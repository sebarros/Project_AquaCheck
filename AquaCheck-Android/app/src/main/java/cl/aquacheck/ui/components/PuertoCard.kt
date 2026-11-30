package cl.aquacheck.ui.components
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import cl.aquacheck.AquaCheckApp
import cl.aquacheck.data.remote.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
@Composable fun PuertoCard(centro: String, centroId: Long? = null, editable: Boolean = false) {
    val app=LocalContext.current.applicationContext as AquaCheckApp
    val api=app.sesionRepository.actual()?.second
    val uri=LocalUriHandler.current
    val scope=rememberCoroutineScope()
    var puerto by remember(centro,centroId) { mutableStateOf<PuertoRemoto?>(null) }
    var id by remember(centro,centroId) { mutableStateOf(centroId) }
    var estado by remember { mutableStateOf("DESCONOCIDO") }
    var motivo by remember { mutableStateOf("") }
    var mensaje by remember { mutableStateOf("") }
    var ocupado by remember { mutableStateOf(false) }
    suspend fun cargar(){ if(api==null)return; try { val actual=centroId ?: api.centros().firstOrNull { it.nombre==centro }?.id; id=actual; puerto=actual?.let { api.puerto(it) }; mensaje="" } catch(e:CancellationException){throw e} catch(e:Exception){puerto=null;mensaje="Sin verificación disponible"} }
    LaunchedEffect(centro,centroId){ cargar() }
    AquaCard(espacio=8.dp) {
        Text("Estado portuario · simulación",style=MaterialTheme.typography.titleMedium)
        val vigente=runCatching { puerto?.fecha?.let { java.time.Instant.parse(it).plusSeconds(14400).isAfter(java.time.Instant.now()) }==true }.getOrDefault(false)
        Text(if(vigente && puerto?.estado=="SIN_RESTRICCION") "Sin restricción registrada (verificación manual)" else if(vigente && puerto?.estado=="RESTRINGIDO") "Restricción registrada · autorización bloqueada" else "Pendiente de verificación · autorización bloqueada",color=MaterialTheme.colorScheme.primary)
        puerto?.let { Text(it.motivo,style=MaterialTheme.typography.bodySmall); Text(it.fecha.orEmpty(),style=MaterialTheme.typography.labelSmall) }
        Text("La información meteorológica no equivale al estado oficial del puerto.",style=MaterialTheme.typography.bodySmall)
        TextButton(onClick={uri.openUri("https://sitport.directemar.cl/#/general")}) {Text("Consultar SITPORT · DIRECTEMAR")}
        if(editable){
            Selector("Estado consultado",listOf("DESCONOCIDO","SIN_RESTRICCION","RESTRINGIDO"),estado,{estado=it})
            CampoTexto(motivo,{motivo=it.take(1000)},"Referencia y motivo de consulta",lineas=2)
            BotonSecundario("Registrar verificación",onClick={scope.launch{ocupado=true;try{puerto=api?.cambiarPuerto(requireNotNull(id),CambioPuerto(estado,motivo));mensaje="Verificación registrada"}catch(e:CancellationException){throw e}catch(e:Exception){mensaje="No se pudo registrar"}finally{ocupado=false}}},habilitado=!ocupado && id!=null && motivo.trim().length>=8)
        }
        if(mensaje.isNotBlank()) Text(mensaje,style=MaterialTheme.typography.bodySmall)
    }
}
