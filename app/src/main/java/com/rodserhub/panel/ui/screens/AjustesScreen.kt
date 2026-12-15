package com.rodserhub.panel.ui.screens

import android.content.Context
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val PREFS_NAME = "rodser_hub_github_prefs"
private const val KEY_OWNER = "github_owner"
private const val KEY_REPO = "github_repo"
private const val KEY_BRANCH = "github_branch"
private const val KEY_FOLDER = "script_folder"
private const val KEY_TOKEN = "github_token"

// Claves de control de acceso, contraseñas, versiones y monitoreo
private const val KEY_PUBLIC_PASS = "public_password"
private const val KEY_ADMIN_PASS = "admin_password"
private const val KEY_DURATION_HOURS = "duration_hours"
private const val KEY_LOCKED_GLOBAL = "locked_global"
private const val KEY_FORCE_UPDATE = "force_update"
private const val KEY_MIN_VERSION = "min_version"
private const val KEY_STATUS_MESSAGE = "status_message"
private const val KEY_REVOKED_IDS = "revoked_ids"
private const val KEY_ROTATE_INVALIDATES_OLD = "rotate_invalidates_old"
private const val KEY_CONTROL_FILE = "control_file"
private const val KEY_ONLINE_WINDOW_SEC = "online_window_sec"
private const val KEY_HEARTBEAT_INTERVAL_SEC = "heartbeat_interval_sec"

data class AjustesConfig(
    val githubOwner: String = "rodservargas-creator",
    val githubRepo: String = "RODSER-HUB",
    val githubBranch: String = "main",
    val scriptFolder: String = "script/global",
    val githubToken: String = "",
    val publicPassword: String = "RODSER-24H",
    val adminPassword: String = "ADMIN-RODSER",
    val durationHours: Int = 24,
    val lockedGlobal: Boolean = false,
    val forceUpdate: Boolean = false,
    val minVersion: String = "1.0.0",
    val statusMessage: String = "Sistema operativo",
    val revokedIds: String = "",
    val rotateInvalidatesOld: Boolean = false,
    val controlFileName: String = "control.json",
    // Ventana ligera para detectar si el menú/script sigue abierto (sin exigir milisegundos exactos)
    val onlineWindowSec: Int = 90,
    // Intervalo espaciado para evitar saturar GitHub o chocar por escritura simultánea
    val heartbeatIntervalSec: Int = 60
)

data class SesionClienteInfo(
    val sessionId: String,
    val activatedAtMs: Long,
    val lastHeartbeatMs: Long,
    val expired: Boolean,
    val remainingFormatted: String,
    val onlineNow: Boolean,
    val revoked: Boolean
)

data class ResumenMonitoreo(
    val totalHistorial: Int,
    val activosVigentes: Int,
    val vencidos: Int,
    val simultaneosAhora: Int,
    val sesiones: List<SesionClienteInfo>
)

private data class ArchivoGitHubData(
    val sha: String?,
    val contenido: String?,
    val codigoHttp: Int
)

fun normalizarCarpeta(carpeta: String): String {
    val limpia = carpeta.trim().trim('/')
    return if (limpia.isEmpty()) "script/global" else limpia
}

fun construirRutaArchivo(carpeta: String, nombreArchivo: String): String {
    val base = normalizarCarpeta(carpeta)
    val limpio = nombreArchivo.trim().trim('/')
    val conExtension = if (limpio.contains('.')) limpio else "$limpio.lua"
    return "$base/$conExtension"
}

fun cargarAjustesGuardados(context: Context): AjustesConfig {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return AjustesConfig(
        githubOwner = prefs.getString(KEY_OWNER, "rodservargas-creator") ?: "rodservargas-creator",
        githubRepo = prefs.getString(KEY_REPO, "RODSER-HUB") ?: "RODSER-HUB",
        githubBranch = prefs.getString(KEY_BRANCH, "main") ?: "main",
        scriptFolder = normalizarCarpeta(prefs.getString(KEY_FOLDER, "script/global") ?: "script/global"),
        githubToken = prefs.getString(KEY_TOKEN, "") ?: "",
        publicPassword = prefs.getString(KEY_PUBLIC_PASS, "RODSER-24H") ?: "RODSER-24H",
        adminPassword = prefs.getString(KEY_ADMIN_PASS, "ADMIN-RODSER") ?: "ADMIN-RODSER",
        durationHours = prefs.getInt(KEY_DURATION_HOURS, 24).coerceIn(1, 720),
        lockedGlobal = prefs.getBoolean(KEY_LOCKED_GLOBAL, false),
        forceUpdate = prefs.getBoolean(KEY_FORCE_UPDATE, false),
        minVersion = prefs.getString(KEY_MIN_VERSION, "1.0.0") ?: "1.0.0",
        statusMessage = prefs.getString(KEY_STATUS_MESSAGE, "Sistema operativo") ?: "Sistema operativo",
        revokedIds = prefs.getString(KEY_REVOKED_IDS, "") ?: "",
        rotateInvalidatesOld = prefs.getBoolean(KEY_ROTATE_INVALIDATES_OLD, false),
        controlFileName = prefs.getString(KEY_CONTROL_FILE, "control.json") ?: "control.json",
        onlineWindowSec = prefs.getInt(KEY_ONLINE_WINDOW_SEC, 90).coerceIn(15, 600),
        heartbeatIntervalSec = prefs.getInt(KEY_HEARTBEAT_INTERVAL_SEC, 60).coerceIn(20, 600)
    )
}

fun guardarAjustesEnDisco(context: Context, config: AjustesConfig) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit()
        .putString(KEY_OWNER, config.githubOwner.trim().ifEmpty { "rodservargas-creator" })
        .putString(KEY_REPO, config.githubRepo.trim().ifEmpty { "RODSER-HUB" })
        .putString(KEY_BRANCH, config.githubBranch.trim().ifEmpty { "main" })
        .putString(KEY_FOLDER, normalizarCarpeta(config.scriptFolder))
        .putString(KEY_TOKEN, config.githubToken.trim())
        .putString(KEY_PUBLIC_PASS, config.publicPassword.trim().ifEmpty { "RODSER-24H" })
        .putString(KEY_ADMIN_PASS, config.adminPassword.trim().ifEmpty { "ADMIN-RODSER" })
        .putInt(KEY_DURATION_HOURS, config.durationHours.coerceIn(1, 720))
        .putBoolean(KEY_LOCKED_GLOBAL, config.lockedGlobal)
        .putBoolean(KEY_FORCE_UPDATE, config.forceUpdate)
        .putString(KEY_MIN_VERSION, config.minVersion.trim().ifEmpty { "1.0.0" })
        .putString(KEY_STATUS_MESSAGE, config.statusMessage.trim())
        .putString(KEY_REVOKED_IDS, config.revokedIds.trim())
        .putBoolean(KEY_ROTATE_INVALIDATES_OLD, config.rotateInvalidatesOld)
        .putString(KEY_CONTROL_FILE, config.controlFileName.trim().ifEmpty { "control.json" })
        .putInt(KEY_ONLINE_WINDOW_SEC, config.onlineWindowSec.coerceIn(15, 600))
        .putInt(KEY_HEARTBEAT_INTERVAL_SEC, config.heartbeatIntervalSec.coerceIn(20, 600))
        .apply()
}

fun construirControlJson(config: AjustesConfig): String {
    val revokedArray = JSONArray()
    config.revokedIds
        .split(",", "\n", ";")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .forEach { revokedArray.put(it) }

    val obj = JSONObject().apply {
        put("hub", "RODSER-HUB")
        put("locked", config.lockedGlobal)
        put("force_update", config.forceUpdate)
        put("min_version", config.minVersion.trim().ifEmpty { "1.0.0" })
        put("status_message", config.statusMessage.trim())
        put("public_key", config.publicPassword.trim())
        put("duration_hours", config.durationHours.coerceIn(1, 720))
        put("rotate_invalidates_old", config.rotateInvalidatesOld)
        put("online_window_sec", config.onlineWindowSec.coerceIn(15, 600))
        put("heartbeat_interval_sec", config.heartbeatIntervalSec.coerceIn(20, 600))
        put("admin_key_excluded_from_counts", true)
        put("silent_telemetry", true)
        put("revoked_sessions", revokedArray)
        put("updated_at_ms", System.currentTimeMillis())
    }
    return obj.toString(2)
}

fun formatearRestante(remainingMs: Long): String {
    if (remainingMs <= 0L) return "Vencido (0h 0m)"
    val totalMinutes = remainingMs / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return "${hours}h ${minutes}m"
}

@Composable
fun AjustesScreen(
    configInicial: AjustesConfig? = null,
    onGuardarConfig: (AjustesConfig) -> Unit = {}
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val baseConfig = remember { configInicial ?: cargarAjustesGuardados(context) }

    var owner by remember { mutableStateOf(baseConfig.githubOwner) }
    var repo by remember { mutableStateOf(baseConfig.githubRepo) }
    var branch by remember { mutableStateOf(baseConfig.githubBranch) }
    var folder by remember { mutableStateOf(baseConfig.scriptFolder) }
    var token by remember { mutableStateOf(baseConfig.githubToken) }

    // Contraseñas, ciclo individual, bloqueo, versión y mensajes
    var publicPassword by remember { mutableStateOf(baseConfig.publicPassword) }
    var adminPassword by remember { mutableStateOf(baseConfig.adminPassword) }
    var durationHoursText by remember { mutableStateOf(baseConfig.durationHours.toString()) }
    var lockedGlobal by remember { mutableStateOf(baseConfig.lockedGlobal) }
    var forceUpdate by remember { mutableStateOf(baseConfig.forceUpdate) }
    var minVersion by remember { mutableStateOf(baseConfig.minVersion) }
    var statusMessage by remember { mutableStateOf(baseConfig.statusMessage) }
    var revokedIds by remember { mutableStateOf(baseConfig.revokedIds) }
    var rotateInvalidatesOld by remember { mutableStateOf(baseConfig.rotateInvalidatesOld) }
    var controlFileName by remember { mutableStateOf(baseConfig.controlFileName) }
    var onlineWindowSecText by remember { mutableStateOf(baseConfig.onlineWindowSec.toString()) }
    var heartbeatIntervalSecText by remember { mutableStateOf(baseConfig.heartbeatIntervalSec.toString()) }

    // Simulador / validador de acceso (pública 24h individual vs privada admin invisible)
    var clavePruebaAcceso by remember { mutableStateOf("") }
    var idSesionPrueba by remember { mutableStateOf("cliente_prueba_1") }
    var resultadoValidacion by remember { mutableStateOf("") }

    // Script Lua en script/global
    var nombreScript by remember { mutableStateOf("Duels.lua") }
    var mensajeCommit by remember { mutableStateOf("Subir/actualizar script en script/global") }
    var codigoScript by remember {
        mutableStateOf("-- Script Lua para RODSER HUB
print("Cargado desde script/global")
")
    }

    var estadoTexto by remember { mutableStateOf("") }
    var mensajeGuardado by remember { mutableStateOf("") }
    var resultadoPrueba by remember { mutableStateOf("") }
    var probando by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(false) }
    var filtroMonitoreo by remember { mutableStateOf("TODOS") } // TODOS, ACTIVOS, VENCIDOS, SIMULTANEOS
    var resumenMonitoreo by remember {
        mutableStateOf(
            ResumenMonitoreo(
                totalHistorial = 0,
                activosVigentes = 0,
                vencidos = 0,
                simultaneosAhora = 0,
                sesiones = emptyList()
            )
        )
    }

    fun construirConfigActual(): AjustesConfig {
        val horas = durationHoursText.trim().toIntOrNull()?.coerceIn(1, 720) ?: 24
        val ventanaSeg = onlineWindowSecText.trim().toIntOrNull()?.coerceIn(15, 600) ?: 90
        val intervaloSeg = heartbeatIntervalSecText.trim().toIntOrNull()?.coerceIn(20, 600) ?: 60
        return AjustesConfig(
            githubOwner = owner.trim().ifEmpty { "rodservargas-creator" },
            githubRepo = repo.trim().ifEmpty { "RODSER-HUB" },
            githubBranch = branch.trim().ifEmpty { "main" },
            scriptFolder = normalizarCarpeta(folder),
            githubToken = token.trim(),
            publicPassword = publicPassword.trim().ifEmpty { "RODSER-24H" },
            adminPassword = adminPassword.trim().ifEmpty { "ADMIN-RODSER" },
            durationHours = horas,
            lockedGlobal = lockedGlobal,
            forceUpdate = forceUpdate,
            minVersion = minVersion.trim().ifEmpty { "1.0.0" },
            statusMessage = statusMessage.trim(),
            revokedIds = revokedIds.trim(),
            rotateInvalidatesOld = rotateInvalidatesOld,
            controlFileName = controlFileName.trim().ifEmpty { "control.json" },
            onlineWindowSec = ventanaSeg,
            heartbeatIntervalSec = intervaloSeg
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Ajustes y Control - RODSER HUB", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = owner,
            onValueChange = { owner = it.trim() },
            label = { Text("Usuario / Owner") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = repo,
            onValueChange = { repo = it.trim() },
            label = { Text("Repositorio") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = branch,
            onValueChange = { branch = it.trim().ifEmpty { "main" } },
            label = { Text("Rama (branch)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = folder,
            onValueChange = { folder = it.trim().trim('/') },
            leadingIcon = { Icon(Icons.Rounded.ListAlt, contentDescription = null) },
            label = { Text("Carpeta global (ej. script/global)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = token,
            onValueChange = { token = it.trim() },
            leadingIcon = { Icon(Icons.Rounded.Key, contentDescription = null) },
            label = { Text("GitHub Token (Contents: Read & write)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val nuevaConfig = construirConfigActual()
                durationHoursText = nuevaConfig.durationHours.toString()
                onlineWindowSecText = nuevaConfig.onlineWindowSec.toString()
                heartbeatIntervalSecText = nuevaConfig.heartbeatIntervalSec.toString()
                guardarAjustesEnDisco(context, nuevaConfig)
                onGuardarConfig(nuevaConfig)
                focusManager.clearFocus()
                mensajeGuardado = "✔ Ajustes guardados en el dispositivo"
                Toast.makeText(context, "Ajustes guardados", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar ajustes")
        }

        if (mensajeGuardado.isNotEmpty()) {
            Text(
                text = mensajeGuardado,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        OutlinedButton(
            enabled = !probando,
            onClick = {
                focusManager.clearFocus()
                probando = true
                resultadoPrueba = "Probando conexión..."
                val cfg = construirConfigActual()
                scope.launch {
                    resultadoPrueba = probarConexionGitHub(cfg.githubOwner, cfg.githubRepo, cfg.githubBranch, cfg.githubToken)
                    probando = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (probando) "Probando..." else "Probar conexión")
        }

        if (resultadoPrueba.isNotEmpty()) {
            Text(text = resultadoPrueba, style = MaterialTheme.typography.bodyMedium)
        }

        HorizontalDivider()

        // SECCIÓN 1: DOS CONTRASEÑAS, CICLO INDEPENDIENTE Y CONTROL REMOTO
        Text(
            "Contraseñas y Control Remoto (GitHub)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = publicPassword,
            onValueChange = { publicPassword = it },
            leadingIcon = { Icon(Icons.Rounded.VpnKey, contentDescription = null) },
            label = { Text("Contraseña pública (ciclo individual por cliente)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = {
                val nuevaClave = "RODSER-${(1000..9999).random()}"
                publicPassword = nuevaClave
                val cfg = construirConfigActual().copy(publicPassword = nuevaClave)
                guardarAjustesEnDisco(context, cfg)
                onGuardarConfig(cfg)
                mensajeGuardado = "✔ Contraseña pública rotada a $nuevaClave"
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.LockReset, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Rotar contraseña pública rápidamente")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Al rotar clave, invalidar activaciones anteriores",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                checked = rotateInvalidatesOld,
                onCheckedChange = { rotateInvalidatesOld = it }
            )
        }

        OutlinedTextField(
            value = adminPassword,
            onValueChange = { adminPassword = it },
            leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
            label = { Text("Contraseña privada de Administrador (no suma como usuario)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = durationHoursText,
                onValueChange = { durationHoursText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Horas por ciclo (ej. 24)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = minVersion,
                onValueChange = { minVersion = it.trim() },
                label = { Text("Versión mínima") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = onlineWindowSecText,
                onValueChange = { onlineWindowSecText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Ventana en uso (seg, ej. 90)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = heartbeatIntervalSecText,
                onValueChange = { heartbeatIntervalSecText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Aviso latido (seg, ej. 60)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = statusMessage,
            onValueChange = { statusMessage = it },
            label = { Text("Mensaje de estado remoto (ej. Mantenimiento / Clave activa)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = revokedIds,
            onValueChange = { revokedIds = it },
            label = { Text("IDs o sesiones bloqueadas puntualmente (separados por coma)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = controlFileName,
            onValueChange = { controlFileName = it.trim().ifEmpty { "control.json" } },
            label = { Text("Archivo de control en carpeta (ej. control.json)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Bloqueo / Stop general del script",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                checked = lockedGlobal,
                onCheckedChange = { lockedGlobal = it }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Forzar actualización desde script/global",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            Switch(
                checked = forceUpdate,
                onCheckedChange = { forceUpdate = it }
            )
        }

        Button(
            enabled = !cargando,
            onClick = {
                val cfg = construirConfigActual()
                durationHoursText = cfg.durationHours.toString()
                onlineWindowSecText = cfg.onlineWindowSec.toString()
                heartbeatIntervalSecText = cfg.heartbeatIntervalSec.toString()
                guardarAjustesEnDisco(context, cfg)
                onGuardarConfig(cfg)
                focusManager.clearFocus()
                cargando = true
                estadoTexto = "Publicando ${cfg.controlFileName} en ${cfg.scriptFolder}..."
                scope.launch {
                    val res = subirArchivoEnCarpetaGitHub(
                        owner = cfg.githubOwner,
                        repo = cfg.githubRepo,
                        branch = cfg.githubBranch,
                        carpeta = cfg.scriptFolder,
                        nombreArchivo = cfg.controlFileName,
                        contenido = construirControlJson(cfg),
                        mensaje = "Actualizar control remoto RODSER-HUB",
                        token = cfg.githubToken
                    )
                    cargando = false
                    estadoTexto = res
                    Toast.makeText(context, res, Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Sync, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (cargando) "Publicando control..." else "Guardar y publicar control.json en GitHub")
        }

        HorizontalDivider()

        // SECCIÓN 2: VALIDACIÓN DE CLAVE PÚBLICA (24H INDEPENDIENTE) VS PRIVADA ADMIN (INVISIBLE)
        Text(
            "Validación de Acceso (24h Individual vs Admin)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = idSesionPrueba,
            onValueChange = { idSesionPrueba = it.trim() },
            label = { Text("ID de cliente / sesión (para prueba o monitoreo)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = clavePruebaAcceso,
            onValueChange = { clavePruebaAcceso = it },
            label = { Text("Ingresar contraseña pública o privada de admin") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = !cargando,
            onClick = {
                val cfg = construirConfigActual()
                guardarAjustesEnDisco(context, cfg)
                onGuardarConfig(cfg)
                focusManager.clearFocus()

                val claveIngresada = clavePruebaAcceso.trim()
                if (claveIngresada.isEmpty()) {
                    resultadoValidacion = "Escribe una contraseña para validar."
                    return@Button
                }

                // 1) Contraseña privada de administrador: nunca suma ni cuenta como cliente activo
                if (claveIngresada == cfg.adminPassword.trim()) {
                    resultadoValidacion =
                        "✔ Modo Administrador activo (no suma en usuarios activos ni aparece como cliente)."
                    return@Button
                }

                // 2) Contraseña pública: activa o consulta contador individual desde el momento de activación
                if (claveIngresada != cfg.publicPassword.trim()) {
                    resultadoValidacion = "✘ Contraseña pública incorrecta."
                    return@Button
                }

                val sessionId = idSesionPrueba.trim().ifEmpty { "cliente_${System.currentTimeMillis()}" }
                cargando = true
                scope.launch {
                    val res = registrarYConsultarSesion24h(
                        cfg = cfg,
                        sessionId = sessionId,
                        enviarHeartbeat = true
                    )
                    cargando = false
                    resultadoValidacion = res
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Validar acceso / Activar ciclo individual")
        }

        if (resultadoValidacion.isNotEmpty()) {
            Text(text = resultadoValidacion, style = MaterialTheme.typography.bodyMedium)
        }

        HorizontalDivider()

        // SECCIÓN 3: MONITOREO DE HISTORIAL, VENCIMIENTOS Y SIMULTÁNEOS
        Text(
            "Monitoreo de Sesiones y Uso Reciente",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        OutlinedButton(
            enabled = !cargando,
            onClick = {
                val cfg = construirConfigActual()
                guardarAjustesEnDisco(context, cfg)
                onGuardarConfig(cfg)
                focusManager.clearFocus()
                cargando = true
                scope.launch {
                    val resumen = cargarResumenMonitoreoGitHub(cfg)
                    cargando = false
                    resumenMonitoreo = resumen
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (cargando) "Consultando..." else "Actualizar monitoreo desde GitHub")
        }

        Text(
            text = "Total usados: ${resumenMonitoreo.totalHistorial} | Activos vigentes: ${resumenMonitoreo.activosVigentes} | Vencidos: ${resumenMonitoreo.vencidos} | En uso ahora: ${resumenMonitoreo.simultaneosAhora}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("TODOS", "ACTIVOS", "VENCIDOS", "SIMULTANEOS").forEach { filtro ->
                FilterChip(
                    selected = filtroMonitoreo == filtro,
                    onClick = { filtroMonitoreo = filtro },
                    label = { Text(filtro, maxLines = 1) }
                )
            }
        }

        val filtradas = remember(resumenMonitoreo.sesiones, filtroMonitoreo) {
            when (filtroMonitoreo) {
                "ACTIVOS" -> resumenMonitoreo.sesiones.filter { !it.expired && !it.revoked }
                "VENCIDOS" -> resumenMonitoreo.sesiones.filter { it.expired }
                "SIMULTANEOS" -> resumenMonitoreo.sesiones.filter { it.onlineNow && !it.expired && !it.revoked }
                else -> resumenMonitoreo.sesiones
            }
        }

        filtradas.take(15).forEach { s ->
            val estadoEtiqueta = when {
                s.revoked -> "Bloqueado"
                s.expired -> "Vencido"
                s.onlineNow -> "En uso (${s.remainingFormatted})"
                else -> "Vigente (${s.remainingFormatted})"
            }
            Text(
                text = "• ${s.sessionId} -> $estadoEtiqueta",
                style = MaterialTheme.typography.bodySmall
            )
        }

        HorizontalDivider()

        // SECCIÓN 4: SUBIR / ACTUALIZAR SCRIPT LUA EN CARPETA GLOBAL
        Text("Crear o actualizar script en carpeta global", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(
            value = nombreScript,
            onValueChange = { nombreScript = it },
            label = { Text("Nombre del archivo (ej. Duels.lua)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = mensajeCommit,
            onValueChange = { mensajeCommit = it },
            label = { Text("Mensaje de commit") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = codigoScript,
            onValueChange = { codigoScript = it },
            leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null) },
            label = { Text("Código Lua") },
            minLines = 7,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            enabled = !cargando,
            onClick = {
                val configActual = construirConfigActual()
                guardarAjustesEnDisco(context, configActual)
                onGuardarConfig(configActual)

                focusManager.clearFocus()
                cargando = true
                estadoTexto = "Subiendo a ${configActual.scriptFolder}..."
                scope.launch {
                    val resultado = subirScriptAGitHub(
                        owner = configActual.githubOwner,
                        repo = configActual.githubRepo,
                        branch = configActual.githubBranch,
                        carpeta = configActual.scriptFolder,
                        nombreArchivo = nombreScript.trim(),
                        contenidoLua = codigoScript,
                        mensaje = mensajeCommit.trim().ifEmpty { "Actualizar script" },
                        token = configActual.githubToken
                    )
                    cargando = false
                    estadoTexto = resultado
                    Toast.makeText(context, resultado, Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (cargando) "Subiendo..." else "Subir script a GitHub")
        }

        if (estadoTexto.isNotEmpty()) {
            Text(text = estadoTexto, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun obtenerArchivoGitHub(
    apiUrl: String,
    branch: String,
    token: String
): ArchivoGitHubData {
    val url = URL("$apiUrl?ref=$branch")
    val conn = (url.openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("Authorization", "Bearer $token")
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        connectTimeout = 15000
        readTimeout = 15000
    }
    return try {
        val code = conn.responseCode
        if (code == HttpURLConnection.HTTP_OK) {
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val sha = json.optString("sha", null)?.takeIf { it.isNotBlank() }
            val encoded = json.optString("content", "").replace("\n", "").replace("\r", "")
            val decoded = if (encoded.isNotBlank()) {
                runCatching {
                    String(Base64.decode(encoded, Base64.DEFAULT), Charsets.UTF_8)
                }.getOrNull()
            } else {
                null
            }
            ArchivoGitHubData(sha = sha, contenido = decoded, codigoHttp = code)
        } else {
            ArchivoGitHubData(sha = null, contenido = null, codigoHttp = code)
        }
    } finally {
        conn.disconnect()
    }
}

private fun obtenerShaYContenidoArchivo(
    apiUrl: String,
    branch: String,
    token: String
): Pair<String?, String?> {
    val data = obtenerArchivoGitHub(apiUrl, branch, token)
    return Pair(data.sha, data.contenido)
}

private fun obtenerShaExistente(
    apiUrl: String,
    branch: String,
    token: String
): String? = obtenerArchivoGitHub(apiUrl, branch, token).sha

private data class ResultadoPutGitHub(
    val ok: Boolean,
    val conflictoSha: Boolean,
    val mensaje: String
)

private fun ejecutarPutArchivoGitHub(
    owner: String,
    repo: String,
    branch: String,
    carpeta: String,
    nombreArchivo: String,
    contenido: String,
    mensaje: String,
    token: String,
    shaConocido: String?
): ResultadoPutGitHub {
    val ruta = construirRutaArchivo(carpeta, nombreArchivo)
    val apiUrl = "https://api.github.com/repos/$owner/$repo/contents/$ruta"
    val base64Content = Base64.encodeToString(
        contenido.toByteArray(Charsets.UTF_8),
        Base64.NO_WRAP
    )

    val payload = JSONObject().apply {
        put("message", mensaje)
        put("content", base64Content)
        put("branch", branch)
        if (!shaConocido.isNullOrBlank()) {
            put("sha", shaConocido)
        }
    }

    val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "PUT"
        doOutput = true
        setRequestProperty("Authorization", "Bearer $token")
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        connectTimeout = 15000
        readTimeout = 15000
    }

    return try {
        conn.outputStream.use { os ->
            os.write(payload.toString().toByteArray(Charsets.UTF_8))
        }
        val code = conn.responseCode
        val respText = if (code in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else {
            conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
        }

        if (code in 200..299) {
            val accion = if (shaConocido == null) "creado" else "actualizado"
            ResultadoPutGitHub(
                ok = true,
                conflictoSha = false,
                mensaje = "Listo: archivo $accion en $ruta (HTTP $code)."
            )
        } else {
            val detalle = runCatching { JSONObject(respText).optString("message") }.getOrNull().orEmpty()
            val esConflicto = code == 409 || code == 422 ||
                detalle.contains("does not match", ignoreCase = true) ||
                detalle.contains("sha", ignoreCase = true)
            ResultadoPutGitHub(
                ok = false,
                conflictoSha = esConflicto,
                mensaje = "Error al subir ($code): ${detalle.ifBlank { respText.take(160) }}"
            )
        }
    } catch (e: Exception) {
        ResultadoPutGitHub(
            ok = false,
            conflictoSha = false,
            mensaje = "Error de red: ${e.message ?: "desconocido"}"
        )
    } finally {
        conn.disconnect()
    }
}

suspend fun subirArchivoEnCarpetaGitHub(
    owner: String,
    repo: String,
    branch: String,
    carpeta: String,
    nombreArchivo: String,
    contenido: String,
    mensaje: String,
    token: String,
    maxReintentos: Int = 4
): String = withContext(Dispatchers.IO) {
    if (owner.isBlank() || repo.isBlank() || token.isBlank() || nombreArchivo.isBlank()) {
        return@withContext "Faltan datos: revisa usuario, repositorio, token o nombre del archivo."
    }

    val ruta = construirRutaArchivo(carpeta, nombreArchivo)
    val apiUrl = "https://api.github.com/repos/$owner/$repo/contents/$ruta"
    var shaActual = obtenerShaExistente(apiUrl, branch, token)
    var ultimoResultado = ResultadoPutGitHub(false, false, "No se pudo completar la operación.")

    for (intento in 0 until maxReintentos.coerceAtLeast(1)) {
        ultimoResultado = ejecutarPutArchivoGitHub(
            owner = owner,
            repo = repo,
            branch = branch,
            carpeta = carpeta,
            nombreArchivo = nombreArchivo,
            contenido = contenido,
            mensaje = mensaje,
            token = token,
            shaConocido = shaActual
        )
        if (ultimoResultado.ok) {
            return@withContext ultimoResultado.mensaje
        }
        if (!ultimoResultado.conflictoSha) {
            return@withContext ultimoResultado.mensaje
        }
        delay((180L * (intento + 1)) + ((intento * 73L) % 210L))
        shaActual = obtenerShaExistente(apiUrl, branch, token)
    }

    "${ultimoResultado.mensaje} (tras reintentos)"
}

suspend fun subirScriptAGitHub(
    owner: String,
    repo: String,
    branch: String,
    carpeta: String,
    nombreArchivo: String,
    contenidoLua: String,
    mensaje: String,
    token: String
): String {
    val limpio = nombreArchivo.trim().trim('/')
    val conExt = if (limpio.endsWith(".lua", ignoreCase = true)) limpio else "$limpio.lua"
    return subirArchivoEnCarpetaGitHub(
        owner = owner,
        repo = repo,
        branch = branch,
        carpeta = carpeta,
        nombreArchivo = conExt,
        contenido = contenidoLua,
        mensaje = mensaje,
        token = token
    )
}

suspend fun registrarYConsultarSesion24h(
    cfg: AjustesConfig,
    sessionId: String,
    enviarHeartbeat: Boolean,
    maxReintentos: Int = 5
): String = withContext(Dispatchers.IO) {
    if (cfg.githubToken.isBlank()) {
        return@withContext "Falta el token de GitHub para registrar o consultar la sesión."
    }
    if (cfg.lockedGlobal) {
        val msg = cfg.statusMessage.ifBlank { "Script bloqueado remotamente." }
        return@withContext "Acceso bloqueado: $msg"
    }

    val revokedSet = cfg.revokedIds
        .split(",", "\n", ";")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    if (sessionId in revokedSet) {
        return@withContext "Sesión '$sessionId' revocada/bloqueada puntualmente."
    }

    val duracionMs = cfg.durationHours.coerceIn(1, 720) * 3_600_000L
    val rutaSesiones = "${normalizarCarpeta(cfg.scriptFolder)}/sessions.json"
    val apiUrl = "https://api.github.com/repos/${cfg.githubOwner}/${cfg.githubRepo}/contents/$rutaSesiones"

    for (intento in 0 until maxReintentos.coerceAtLeast(1)) {
        val ahora = System.currentTimeMillis()
        val archivoActual = obtenerArchivoGitHub(apiUrl, cfg.githubBranch, cfg.githubToken)
        val rootJson = runCatching {
            if (!archivoActual.contenido.isNullOrBlank()) JSONObject(archivoActual.contenido) else JSONObject()
        }.getOrDefault(JSONObject())

        val sessionsObj = rootJson.optJSONObject("sessions") ?: JSONObject()
        val existente = sessionsObj.optJSONObject(sessionId)

        val inicioMs = if (existente == null) {
            ahora
        } else {
            val prevStart = existente.optLong("activated_at_ms", ahora)
            val prevKey = existente.optString("public_key", cfg.publicPassword)
            if (cfg.rotateInvalidatesOld && prevKey != cfg.publicPassword) ahora else prevStart
        }

        val finMs = inicioMs + duracionMs
        val restanteMs = finMs - ahora
        val vencido = restanteMs <= 0L

        val entradaActualizada = JSONObject().apply {
            put("session_id", sessionId)
            put("public_key", cfg.publicPassword)
            put("activated_at_ms", inicioMs)
            put("expires_at_ms", finMs)
            put("last_heartbeat_ms", if (enviarHeartbeat) ahora else existente?.optLong("last_heartbeat_ms", ahora) ?: ahora)
            put("expired", vencido)
        }

        sessionsObj.put(sessionId, entradaActualizada)
        rootJson.put("public_key", cfg.publicPassword)
        rootJson.put("duration_hours", cfg.durationHours)
        rootJson.put("sessions", sessionsObj)

        val putRes = ejecutarPutArchivoGitHub(
            owner = cfg.githubOwner,
            repo = cfg.githubRepo,
            branch = cfg.githubBranch,
            carpeta = cfg.scriptFolder,
            nombreArchivo = "sessions.json",
            contenido = rootJson.toString(2),
            mensaje = "Actualizar sesión $sessionId",
            token = cfg.githubToken,
            shaConocido = archivoActual.sha
        )

        if (putRes.ok) {
            return@withContext if (vencido) {
                "Ciclo cumplido para '$sessionId'. Tiempo restante: 0h 0m (${putRes.mensaje})"
            } else {
                "Sesión '$sessionId' activa con ciclo individual. Tiempo restante: ${formatearRestante(restanteMs)} (${putRes.mensaje})"
            }
        }

        if (!putRes.conflictoSha) {
            return@withContext putRes.mensaje
        }

        delay((200L * (intento + 1)) + ((intento * 89L) % 240L))
    }

    "No se pudo guardar '$sessionId' tras reintentos por choque de escritura simultánea."
}

suspend fun cargarResumenMonitoreoGitHub(cfg: AjustesConfig): ResumenMonitoreo = withContext(Dispatchers.IO) {
    if (cfg.githubToken.isBlank()) {
        return@withContext ResumenMonitoreo(0, 0, 0, 0, emptyList())
    }
    val rutaSesiones = "${normalizarCarpeta(cfg.scriptFolder)}/sessions.json"
    val apiUrl = "https://api.github.com/repos/${cfg.githubOwner}/${cfg.githubRepo}/contents/$rutaSesiones"
    val (_, contenido) = obtenerShaYContenidoArchivo(apiUrl, cfg.githubBranch, cfg.githubToken)
    if (contenido.isNullOrBlank()) {
        return@withContext ResumenMonitoreo(0, 0, 0, 0, emptyList())
    }

    val revokedSet = cfg.revokedIds
        .split(",", "\n", ";")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    val ahora = System.currentTimeMillis()
    val ventanaOnlineMs = cfg.onlineWindowSec.coerceIn(15, 600) * 1_000L
    val duracionMs = cfg.durationHours.coerceIn(1, 720) * 3_600_000L

    val lista = mutableListOf<SesionClienteInfo>()
    val root = runCatching { JSONObject(contenido) }.getOrNull()
    val sessionsObj = root?.optJSONObject("sessions")

    if (sessionsObj != null) {
        val keys = sessionsObj.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val item = sessionsObj.optJSONObject(id) ?: continue
            val activated = item.optLong("activated_at_ms", ahora)
            val expires = item.optLong("expires_at_ms", activated + duracionMs)
            val heartbeat = item.optLong("last_heartbeat_ms", activated)
            val isRevoked = id in revokedSet
            val remaining = expires - ahora
            val isExpired = remaining <= 0L
            val isOnline = !isExpired && !isRevoked && ((ahora - heartbeat) <= ventanaOnlineMs)

            lista.add(
                SesionClienteInfo(
                    sessionId = id,
                    activatedAtMs = activated,
                    lastHeartbeatMs = heartbeat,
                    expired = isExpired,
                    remainingFormatted = formatearRestante(remaining),
                    onlineNow = isOnline,
                    revoked = isRevoked
                )
            )
        }
    }

    val total = lista.size
    val activos = lista.count { !it.expired && !it.revoked }
    val vencidos = lista.count { it.expired }
    val simultaneos = lista.count { it.onlineNow }

    ResumenMonitoreo(
        totalHistorial = total,
        activosVigentes = activos,
        vencidos = vencidos,
        simultaneosAhora = simultaneos,
        sesiones = lista.sortedByDescending { it.lastHeartbeatMs }
    )
}

private fun getGitHub(url: String, token: String): Pair<Int, String> {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        setRequestProperty("Authorization", "Bearer $token")
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        connectTimeout = 15000
        readTimeout = 15000
    }
    return try {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
        Pair(code, body)
    } finally {
        conn.disconnect()
    }
}

suspend fun probarConexionGitHub(
    owner: String,
    repo: String,
    branch: String,
    token: String
): String = withContext(Dispatchers.IO) {
    if (token.isBlank()) {
        return@withContext "✘ Falta el token de GitHub."
    }
    val lineas = mutableListOf<String>()
    try {
        val usuario = getGitHub("https://api.github.com/user", token)
        if (usuario.first == 200) {
            val login = runCatching { JSONObject(usuario.second).optString("login") }.getOrDefault("")
            lineas.add("✔ Conexión con GitHub y token válidos (usuario: $login)")
        } else {
            lineas.add(
                if (usuario.first == 401) "✘ Token inválido o vencido (401)"
                else "✘ No se pudo validar el token (${usuario.first})"
            )
            return@withContext lineas.joinToString("
")
        }

        val repoResp = getGitHub("https://api.github.com/repos/$owner/$repo", token)
        if (repoResp.first == 200) {
            lineas.add("✔ Repositorio $owner/$repo encontrado")
            val permisos = runCatching { JSONObject(repoResp.second).optJSONObject("permissions") }.getOrNull()
            if (permisos == null) {
                lineas.add("ℹ No se pudo verificar el permiso de escritura; se comprobará al subir un script")
            } else if (permisos.optBoolean("push", false)) {
                lineas.add("✔ El token puede escribir en el repositorio")
            } else {
                lineas.add("✘ El token no tiene permiso de escritura (Contents: Read & write)")
            }
        } else {
            lineas.add("✘ No se encontró el repositorio o el token no tiene acceso (${repoResp.first})")
            return@withContext lineas.joinToString("
")
        }

        val ramaResp = getGitHub("https://api.github.com/repos/$owner/$repo/branches/$branch", token)
        lineas.add(
            if (ramaResp.first == 200) "✔ La rama $branch existe"
            else "✘ La rama $branch no existe (${ramaResp.first})"
        )
        lineas.joinToString("
")
    } catch (e: Exception) {
        "✘ Sin conexión o error de red: ${e.message ?: "desconocido"}"
    }
}
