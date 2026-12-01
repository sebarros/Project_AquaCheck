package cl.aquacheck.navigation

 

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import cl.aquacheck.model.Rol
import cl.aquacheck.ui.auth.LoginScreen
import cl.aquacheck.ui.components.TabPrincipal
import cl.aquacheck.ui.cuenta.CuentaScreen
import cl.aquacheck.ui.buzos.BuzoFormScreen
import cl.aquacheck.ui.buzos.BuzosScreen
import cl.aquacheck.ui.faena.AstScreen
import cl.aquacheck.ui.faena.ChecklistScreen
import cl.aquacheck.ui.faena.ConfirmacionScreen
import cl.aquacheck.ui.faena.NuevaFaenaScreen
import cl.aquacheck.ui.faena.PostChequeoScreen
import cl.aquacheck.ui.faena.ResultadoScreen
import cl.aquacheck.ui.faena.SaludBuzoScreen
import cl.aquacheck.ui.faena.SaludScreen
import cl.aquacheck.ui.historial.DetalleScreen
import cl.aquacheck.ui.historial.HistorialScreen
import cl.aquacheck.ui.home.InicioScreen
import cl.aquacheck.ui.splash.SplashScreen
import cl.aquacheck.viewmodel.SesionViewModel

 
private fun NavHostController.irATab(tab: TabPrincipal) {
    val ruta = when (tab) {
        TabPrincipal.INICIO -> Rutas.INICIO
        TabPrincipal.CUENTA -> Rutas.CUENTA
    }
    navigate(ruta) {
        popUpTo(Rutas.INICIO) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun AppNavigation() {
    val nav = rememberNavController()
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val scope = rememberCoroutineScope()
     
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as cl.aquacheck.AquaCheckApp
    val sesionVm: SesionViewModel = viewModel(factory = androidx.lifecycle.viewmodel.viewModelFactory {
        initializer {
            SesionViewModel({
                usuario, clave ->
                val u = app.sesionRepository.login(usuario, clave)
                try {
                    app.buzoRepositorio.refrescar(app.sesionRepository.actual()!!.second)
                } catch (e: Exception) {
                    app.sesionRepository.salir();
                    throw e
                }
                u
                }, app.sesionRepository::salir) { cl.aquacheck.data.remote.SyncTrabajo.programar(app) }
        }
        })
    val sesion by sesionVm.uiState.collectAsStateWithLifecycle()

    fun cerrarSesion() {
        sesionVm.cerrarSesion()
        nav.navigate(Rutas.LOGIN) { popUpTo(Rutas.INICIO) { inclusive = true } }
    }

    NavHost(navController = nav, startDestination = Rutas.SPLASH) {

         
        composable(Rutas.SPLASH) {
            SplashScreen(onTerminado = {
                scope.launch {
                    val restaurada = sesionVm.restaurar { app.sesionRepository.restaurar() }
                    nav.navigate(if (restaurada) Rutas.INICIO else Rutas.LOGIN) { popUpTo(Rutas.SPLASH) { inclusive = true } }
                }
                })
        }

        composable(Rutas.LOGIN) {
            LoginScreen(sesionVm) {
                nav.navigate(Rutas.INICIO) { popUpTo(Rutas.LOGIN) { inclusive = true } }
            }
        }
         

         
        composable(Rutas.INICIO) {
            sesion.usuario?.let {
                usuario ->
                if (usuario.rol == Rol.JEFE_CENTRO) cl.aquacheck.ui.revision.RevisionScreen(usuario, onTab = nav::irATab,
                    onBuzos = { nav.navigate(Rutas.BUZOS) }, onVolver = null, onPuertos = { uriHandler.openUri("https://sitport.directemar.cl/#/general") }, onNotificaciones = { nav.navigate(Rutas.NOTIFICACIONES_REVISION) })
                else InicioScreen(
                    usuario = usuario,
                    onNuevo = { nav.navigate(Rutas.NUEVO) },
                    onHistorial = {
                    nav.navigate(Rutas.HISTORIAL) { launchSingleTop = true }
                    },
                    onBuzos = { nav.navigate(Rutas.BUZOS) { launchSingleTop = true } },
                    onTab = nav::irATab,
                    onDetalle = { nav.navigate(Rutas.detalle(it)) },
                    onRemota = {
                    nav.navigate("detalle_remoto/${android.net.Uri.encode(it)}")
                    },
                    onPostChequeo = { nav.navigate(Rutas.post(it)) },
                    onCompartidas = { nav.navigate("faenas_compartidas") },
                    onPuertos = { uriHandler.openUri("https://sitport.directemar.cl/#/general") },
                    onNotificaciones = { nav.navigate(Rutas.NOTIFICACIONES_HOME) }
                )
            }
        }

        composable("puertos") {
            sesion.usuario?.let {
                cl.aquacheck.ui.components.PuertosScreen(it) { nav.popBackStack() }
            }
        }

        composable("faenas_compartidas") {
            sesion.usuario?.let {
                cl.aquacheck.ui.revision.RevisionScreen(it, onVolver = { nav.popBackStack() }, onNotificaciones = { nav.navigate(Rutas.NOTIFICACIONES_REVISION) })
            }
        }
        composable(Rutas.HISTORIAL) {
            if (sesion.usuario?.rol == Rol.JEFE_CENTRO) sesion.usuario?.let {
                cl.aquacheck.ui.revision.RevisionScreen(it, onVolver = { nav.popBackStack() }, onNotificaciones = { nav.navigate(Rutas.NOTIFICACIONES_REVISION) })
            }
            else HistorialScreen(
                onVolver = { nav.popBackStack() },
                onDetalle = { nav.navigate(Rutas.detalle(it)) },
                onRemota = {
                nav.navigate("detalle_remoto/${android.net.Uri.encode(it)}")
                }
            )
        }

        composable("detalle_remoto/{remotoId}") {
            entry ->
            val id = entry.arguments?.getString("remotoId")
            sesion.usuario?.let {
                u -> if (id != null) cl.aquacheck.ui.revision.RevisionScreen(u, onVolver = { nav.popBackStack() },
                    idInicial = id, onNotificaciones = { nav.navigate(Rutas.NOTIFICACIONES_REVISION) })
            }
        }


        composable(Rutas.NOTIFICACIONES_HOME) {
            val vm: cl.aquacheck.viewmodel.HistorialViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { vm.actualizar() }
            cl.aquacheck.ui.components.NotificacionesScreen(
                titulo = "Notificaciones",
                alertas = state.bandeja.alertas,
                desdeCache = state.desdeCache,
                onActualizar = vm::actualizar,
                onAbrir = { nav.navigate("detalle_remoto/${android.net.Uri.encode(it)}") },
                onVolver = { nav.popBackStack() }
            )
        }

        composable(Rutas.NOTIFICACIONES_REVISION) {
            sesion.usuario?.let { usuario ->
                val app2 = androidx.compose.ui.platform.LocalContext.current.applicationContext as cl.aquacheck.AquaCheckApp
                val api2 = app2.sesionRepository.actual()?.second
                if (api2 != null) {
                    val vm: cl.aquacheck.viewmodel.RevisionViewModel = viewModel(key = "revision-notificaciones-${usuario.usuario}", factory = androidx.lifecycle.viewmodel.viewModelFactory {
                        initializer {
                            cl.aquacheck.viewmodel.RevisionViewModel(cl.aquacheck.data.remote.RevisionRepository(api2), reconciliar = {
                                if (usuario.rol == Rol.SUPERVISOR) app2.syncRepository.reconciliar(usuario.usuario, api2, it)
                            }, cargarCopia = {
                                app2.historialCompartido.actualizar(usuario, api2).also { if (!it.desdeCache) app2.buzoRepositorio.actualizarCatalogo(it.datos.buzos) }
                            }, cargarDetalle = { app2.historialCompartido.detalle(usuario, api2, it) }, leerCopia = { app2.historialCompartido.cache(usuario) })
                        }
                    })
                    val state by vm.state.collectAsStateWithLifecycle()
                    LaunchedEffect(Unit) { vm.actualizar() }
                    cl.aquacheck.ui.components.NotificacionesScreen(
                        titulo = "Notificaciones",
                        alertas = state.bandeja.alertas,
                        desdeCache = state.desdeCache,
                        onActualizar = vm::actualizar,
                        onAbrir = { nav.navigate("detalle_remoto/${android.net.Uri.encode(it)}") },
                        onVolver = { nav.popBackStack() }
                    )
                }
            }
        }

        composable(Rutas.CUENTA) {
            sesion.usuario?.let {
                usuario ->
                CuentaScreen(
                    usuario = usuario,
                    onTab = nav::irATab,
                    onAccion = {
                    if (usuario.rol == Rol.SUPERVISOR) nav.navigate(Rutas.NUEVO)
                    else nav.navigate(Rutas.HISTORIAL) { launchSingleTop = true }
                    },
                    onSalir = { cerrarSesion() }
                )
            }
        }
         

         
        composable(Rutas.BUZOS) {
            BuzosScreen(
                rol = sesion.usuario?.rol ?: Rol.JEFE_CENTRO,
                onVolver = { nav.popBackStack() },
                onNuevo = { nav.navigate(Rutas.buzo(0L)) },
                onEditar = { nav.navigate(Rutas.buzo(it)) }
            )
        }

        composable(Rutas.BUZO_FORM, arguments = argumentoId) {
            entry ->
            if (sesion.usuario?.rol == Rol.ADMIN) BuzoFormScreen(id = entry.id(), onVolver = { nav.popBackStack() },
                onGuardado = { nav.popBackStack() })
        }
         

         
        composable(Rutas.NUEVO) {
            sesion.usuario?.takeIf { it.rol == Rol.SUPERVISOR }?.let {
                usuario ->
                NuevaFaenaScreen(
                    usuario = usuario,
                    onVolver = { nav.popBackStack() },
                    onCreado = {
                    id ->
                    nav.navigate(Rutas.ast(id)) { popUpTo(Rutas.NUEVO) { inclusive = true } }
                    }
                )
            }
        }

        composable(Rutas.AST, arguments = argumentoId) {
            entry ->
            val id = entry.id()
            AstScreen(id, onVolver = { nav.popBackStack() }, onContinuar = { nav.navigate(Rutas.checklist(id)) })
        }

        composable(Rutas.CHECKLIST, arguments = argumentoId) {
            entry ->
            val id = entry.id()
            ChecklistScreen(id, onVolver = { nav.popBackStack() }, onContinuar = { nav.navigate(Rutas.salud(id)) })
        }

        composable(Rutas.SALUD, arguments = argumentoId) {
            entry ->
            val id = entry.id()
            SaludScreen(
                id,
                onVolver = { nav.popBackStack() },
                onRegistrar = { pid -> nav.navigate(Rutas.saludBuzo(id, pid)) },
                onContinuar = { nav.navigate(Rutas.resultado(id)) }
            )
        }

        composable(Rutas.SALUD_BUZO, arguments = argumentosSaludBuzo) {
            entry ->
            SaludBuzoScreen(
                id = entry.id(),
                participanteId = entry.pid(),
                onVolver = { nav.popBackStack() },
                onGuardado = { nav.popBackStack() }
            )
        }

        composable(Rutas.RESULTADO, arguments = argumentoId) {
            entry ->
            val id = entry.id()
            ResultadoScreen(
                id,
                onInicio = {
                nav.navigate(Rutas.INICIO) { popUpTo(Rutas.INICIO) { inclusive = true } }
                },
                 
                onConfirmado = {
                nav.navigate(Rutas.confirmacion(id)) { popUpTo(Rutas.INICIO) }
                }
            )
        }

        composable(Rutas.CONFIRMACION, arguments = argumentoId) {
            entry ->
            val id = entry.id()
            ConfirmacionScreen(
                id = id,
                onInicio = {
                nav.navigate(Rutas.INICIO) { popUpTo(Rutas.INICIO) { inclusive = true } }
                },
                onDetalle = { nav.navigate(Rutas.detalle(id)) },
                onPostChequeo = { nav.navigate(Rutas.post(id)) }
            )
        }
         

         
        composable(Rutas.DETALLE, arguments = argumentoId) {
            entry ->
            val id = entry.id()
            DetalleScreen(
                id = id,
                rol = sesion.usuario?.rol ?: Rol.JEFE_CENTRO,  
                onVolver = { nav.popBackStack() },
                onContinuar = { nav.navigate(Rutas.ast(id)) },
                onPostChequeo = { nav.navigate(Rutas.post(id)) },
                onEliminado = { nav.popBackStack() },
                onRemoto = {
                nav.navigate("detalle_remoto/${android.net.Uri.encode(it)}")
                },
                onInicio = {
                nav.navigate(Rutas.INICIO) { popUpTo(Rutas.INICIO) { inclusive = true } }
                }
            )
        }

        composable(Rutas.POST, arguments = argumentoId) {
            entry ->
            val id = entry.id()
            PostChequeoScreen(
                id,
                onVolver = { nav.popBackStack() },
                 
                onGuardado = {
                nav.navigate(Rutas.detalle(id)) { popUpTo(Rutas.INICIO) }
                }
            )
        }
         
    }
}
