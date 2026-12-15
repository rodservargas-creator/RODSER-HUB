package com.rodserhub.panel.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// Paleta oscura estilo panel RODSER HUB
val HubBgDeep = Color(0xFF070A10)
val HubSurfaceCard = Color(0xFF0F141E)
val HubSurfaceElevated = Color(0xFF171E2C)
val HubBorderSubtle = Color(0xFF253046)
val HubAccentCyan = Color(0xFF00E5FF)
val HubAccentBlue = Color(0xFF38BDF8)
val HubAccentPurple = Color(0xFF8B5CF6)
val HubAccentGreen = Color(0xFF10B981)
val HubAccentRed = Color(0xFFEF4444)
val HubAccentAmber = Color(0xFFF59E0B)
val HubTextPrimary = Color(0xFFF1F5F9)
val HubTextSecondary = Color(0xFF94A3B8)

@Composable
fun RodserHubDarkTheme(content: @Composable () -> Unit) {
    val colorScheme = darkColorScheme(
        primary = HubAccentCyan,
        onPrimary = Color(0xFF03131A),
        secondary = HubAccentPurple,
        onSecondary = Color.White,
        background = HubBgDeep,
        onBackground = HubTextPrimary,
        surface = HubSurfaceCard,
        onSurface = HubTextPrimary,
        surfaceVariant = HubSurfaceElevated,
        onSurfaceVariant = HubTextSecondary,
        error = HubAccentRed,
        outline = HubBorderSubtle
    )
    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

private const val PREFS_NAME = "rodser_hub_github_prefs"
private const val KEY_OWNER = "github_owner"
private const val KEY_REPO = "github_repo"
private const val KEY_BRANCH = "github_branch"
private const val KEY_FOLDER = "script_folder"
private const val KEY_TOKEN = "github_token"
private const val KEY_VERIFIED = "github_verified"
private const val KEY_VERIFIED_LOGIN = "github_verified_login"

private const val KEY_PUBLIC_PASS = "public_password"
private const val KEY_ADMIN_PASS = "admin_password"
private const val KEY_SELECTED_SCRIPT = "selected_script"
private const val KEY_DURATION_HOURS = "duration_hours"
private const val KEY_LOCKED_GLOBAL = "locked_global"
private const val KEY_PAUSED_GLOBAL = "paused_global"
private const val KEY_FORCE_UPDATE = "force_update"
private const val KEY_MIN_VERSION = "min_version"
private const val KEY_STATUS_MESSAGE = "status_message"
private const val KEY_REVOKED_IDS = "revoked_ids"
private const val KEY_ROTATE_INVALIDATES_OLD = "rotate_invalidates_old"
private const val KEY_CONTROL_FILE = "control_file"
private const val KEY_ONLINE_WINDOW_SEC = "online_window_sec"
private const val KEY_HEARTBEAT_INTERVAL_SEC = "heartbeat_interval_sec"

val SCRIPTS_DISPONIBLES = listOf(
    "Duels.lua",
    "DueloDeAsesinos.lua",
    "TorreDeHuevos.lua",
    "GlobalLoader.lua"
)

data class AjustesConfig(
    val githubOwner: String = "rodservargas-creator",
    val githubRepo: String = "RODSER-HUB",
    val githubBranch: String = "main",
    val scriptFolder: String = "script",
    val githubToken: String = "",
    val isVerified: Boolean = false,
    val verifiedLogin: String = "",
    val publicPassword: String = "Japon505",
    val adminPassword: String = "ADMIN-RODSER",
    val selectedScript: String = "Duels.lua",
    val durationHours: Int = 24,
    val lockedGlobal: Boolean = false,
    val pausedGlobal: Boolean = false,
    val forceUpdate: Boolean = false,
    val minVersion: String = "1.0.0",
    val statusMessage: String = "Sistema operativo",
    val revokedIds: String = "",
    val rotateInvalidatesOld: Boolean = false,
    val controlFileName: String = "control.json",
    val onlineWindowSec: Int = 90,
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

private data class VerificacionConexionResult(
    val ok: Boolean,
    val login: String,
    val detalle: String
)

fun normalizarCarpeta(carpeta: String): String {
    val limpia = carpeta.trim().trim('/')
    return if (limpia.isEmpty()) "script" else limpia
}

fun normalizarNombreScript(nombreArchivo: String): String {
    val limpio = nombreArchivo.trim().trim('/')
    if (limpio.isEmpty()) return "Duels.lua"
    return if (limpio.endsWith(".lua", ignoreCase = true)) limpio else "$limpio.lua"
}

fun construirRutaArchivo(carpeta: String, nombreArchivo: String): String {
    val limpio = nombreArchivo.trim().trim('/')
    val conExtension = if (limpio.contains('.')) limpio else "$limpio.lua"
    val limpiaCarpeta = carpeta.trim().trim('/')
    if (limpiaCarpeta == "." || limpiaCarpeta.isEmpty()) {
        return if (limpiaCarpeta == ".") conExtension else "script/global/$conExtension"
    }
    return "$limpiaCarpeta/$conExtension"
}

fun construirUrlRawScript(config: AjustesConfig, nombreScript: String): String {
    val ruta = construirRutaArchivo(config.scriptFolder, normalizarNombreScript(nombreScript))
    return "https://raw.githubusercontent.com/${config.githubOwner.trim()}/${config.githubRepo.trim()}/${config.githubBranch.trim()}/$ruta"
}

fun construirComandoLoader(config: AjustesConfig, nombreScript: String): String {
    val rawUrl = construirUrlRawScript(config, nombreScript)
    return "loadstring(game:HttpGet(\"$rawUrl\"))()"
}

fun construirPaqueteCompartible(
    config: AjustesConfig,
    nombreScript: String,
    passwordPublica: String
): String {
    val scriptLimpio = normalizarNombreScript(nombreScript)
    val claveLimpia = passwordPublica.trim()
    val urlRaw = construirUrlRawScript(config, scriptLimpio)
    val loaderCmd = construirComandoLoader(config, scriptLimpio)
    return buildString {
        appendLine("RODSER HUB • $scriptLimpio")
        appendLine("Contraseña: $claveLimpia")
        appendLine("Comando: $loaderCmd")
        append("Link GitHub: $urlRaw")
    }
}

fun cargarAjustesGuardados(context: Context): AjustesConfig {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val tokenGuardado = prefs.getString(KEY_TOKEN, "") ?: ""
    val verificadoGuardado = prefs.getBoolean(KEY_VERIFIED, false) && tokenGuardado.isNotBlank()
    return AjustesConfig(
        githubOwner = prefs.getString(KEY_OWNER, "rodservargas-creator") ?: "rodservargas-creator",
        githubRepo = prefs.getString(KEY_REPO, "RODSER-HUB") ?: "RODSER-HUB",
        githubBranch = prefs.getString(KEY_BRANCH, "main") ?: "main",
        scriptFolder = normalizarCarpeta(prefs.getString(KEY_FOLDER, "script") ?: "script"),
        githubToken = tokenGuardado,
        isVerified = verificadoGuardado,
        verifiedLogin = prefs.getString(KEY_VERIFIED_LOGIN, "") ?: "",
        publicPassword = prefs.getString(KEY_PUBLIC_PASS, "Japon505") ?: "Japon505",
        adminPassword = prefs.getString(KEY_ADMIN_PASS, "ADMIN-RODSER") ?: "ADMIN-RODSER",
        selectedScript = normalizarNombreScript(prefs.getString(KEY_SELECTED_SCRIPT, "Duels.lua") ?: "Duels.lua"),
        durationHours = prefs.getInt(KEY_DURATION_HOURS, 24).coerceIn(1, 720),
        lockedGlobal = prefs.getBoolean(KEY_LOCKED_GLOBAL, false),
        pausedGlobal = prefs.getBoolean(KEY_PAUSED_GLOBAL, false),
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
        .putBoolean(KEY_VERIFIED, config.isVerified && config.githubToken.trim().isNotEmpty())
        .putString(KEY_VERIFIED_LOGIN, config.verifiedLogin.trim())
        .putString(KEY_PUBLIC_PASS, config.publicPassword.trim().ifEmpty { "Japon505" })
        .putString(KEY_ADMIN_PASS, config.adminPassword.trim().ifEmpty { "ADMIN-RODSER" })
        .putString(KEY_SELECTED_SCRIPT, normalizarNombreScript(config.selectedScript))
        .putInt(KEY_DURATION_HOURS, config.durationHours.coerceIn(1, 720))
        .putBoolean(KEY_LOCKED_GLOBAL, config.lockedGlobal)
        .putBoolean(KEY_PAUSED_GLOBAL, config.pausedGlobal)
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

    val scriptSeleccionado = normalizarNombreScript(config.selectedScript)
    val urlRaw = construirUrlRawScript(config, scriptSeleccionado)
    val loaderCmd = construirComandoLoader(config, scriptSeleccionado)

    val obj = JSONObject().apply {
        put("hub", "RODSER-HUB")
        put("locked", config.lockedGlobal)
        put("paused", config.pausedGlobal)
        put("force_update", config.forceUpdate)
        put("min_version", config.minVersion.trim().ifEmpty { "1.0.0" })
        put("status_message", config.statusMessage.trim())
        put("public_key", config.publicPassword.trim())
        put("active_script", scriptSeleccionado)
        put("script_raw_url", urlRaw)
        put("loader_command", loaderCmd)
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

private fun copiarAlPortapapeles(context: Context, etiqueta: String, texto: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(etiqueta, texto))
    Toast.makeText(context, "Copiado: $etiqueta", Toast.LENGTH_SHORT).show()
}

@Composable
fun RodserHubApp(
    configInicial: AjustesConfig? = null,
    onGuardarConfig: (AjustesConfig) -> Unit = {}
) {
    val context = LocalContext.current
    var currentConfig by remember {
        mutableStateOf(configInicial ?: cargarAjustesGuardados(context))
    }
    var mostrarPantallaInicialSetup by remember {
        mutableStateOf(!(currentConfig.isVerified && currentConfig.githubToken.isNotBlank()))
    }

    if (mostrarPantallaInicialSetup) {
        SetupVinculacionScreen(
            configActual = currentConfig,
            permitirVolverAlHub = currentConfig.isVerified && currentConfig.githubToken.isNotBlank(),
            onVolverAlHub = { mostrarPantallaInicialSetup = false },
            onConfigVerificadaYGuardada = { configVerificada ->
                currentConfig = configVerificada
                guardarAjustesEnDisco(context, configVerificada)
                onGuardarConfig(configVerificada)
                mostrarPantallaInicialSetup = false
            }
        )
    } else {
        RodserHubMainDarkDashboard(
            config = currentConfig,
            onActualizarConfig = { nuevaConfig ->
                currentConfig = nuevaConfig
                guardarAjustesEnDisco(context, nuevaConfig)
                onGuardarConfig(nuevaConfig)
            },
            onAbrirSetupAjustes = {
                mostrarPantallaInicialSetup = true
            }
        )
    }
}

@Composable
fun AjustesScreen(
    configInicial: AjustesConfig? = null,
    onGuardarConfig: (AjustesConfig) -> Unit = {}
) {
    RodserHubApp(configInicial = configInicial, onGuardarConfig = onGuardarConfig)
}

@Composable
private fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = HubBgDeep,
    unfocusedContainerColor = HubBgDeep,
    focusedBorderColor = HubAccentCyan,
    unfocusedBorderColor = HubBorderSubtle,
    focusedTextColor = HubTextPrimary,
    unfocusedTextColor = HubTextPrimary,
    focusedLabelColor = HubAccentCyan,
    unfocusedLabelColor = HubTextSecondary,
    cursorColor = HubAccentCyan
)

@Composable
private fun HubDarkCard(
    modifier: Modifier = Modifier,
    accentBorder: Color = HubBorderSubtle,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = HubSurfaceCard,
        border = BorderStroke(1.dp, accentBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun SetupVinculacionScreen(
    configActual: AjustesConfig,
    permitirVolverAlHub: Boolean,
    onVolverAlHub: () -> Unit,
    onConfigVerificadaYGuardada: (AjustesConfig) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var owner by remember { mutableStateOf(configActual.githubOwner) }
    var repo by remember { mutableStateOf(configActual.githubRepo) }
    var branch by remember { mutableStateOf(configActual.githubBranch) }
    var folder by remember { mutableStateOf(configActual.scriptFolder) }
    var token by remember { mutableStateOf(configActual.githubToken) }
    var mostrarAvanzado by remember { mutableStateOf(false) }

    var verificando by remember { mutableStateOf(false) }
    var mensajeEstado by remember { mutableStateOf("") }
    var esError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A101E), HubBgDeep, Color(0xFF04060A))
                )
            )
            .verticalScroll(scrollState)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(listOf(HubAccentCyan, HubAccentPurple))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "RODSER HUB",
                        color = HubTextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Inicio de Sesión • Token GitHub",
                        color = HubAccentCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (permitirVolverAlHub) {
                OutlinedButton(
                    onClick = onVolverAlHub,
                    border = BorderStroke(1.dp, HubBorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HubTextPrimary)
                ) {
                    Text("Volver", fontSize = 12.sp)
                }
            }
        }

        HubDarkCard(accentBorder = HubAccentCyan.copy(alpha = 0.45f)) {
            Text(
                text = "Conectar cuenta de GitHub",
                color = HubTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                text = "Ingresa tu token de GitHub para publicar scripts, actualizar contraseñas personalizadas, gestionar el Kill Switch y revisar sesiones.",
                color = HubTextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )

            OutlinedTextField(
                value = token,
                onValueChange = {
                    token = it.trim()
                    esError = false
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Key, contentDescription = null, tint = HubAccentCyan)
                },
                label = { Text("GitHub Personal Access Token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = darkFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = HubSurfaceElevated,
                border = BorderStroke(1.dp, HubBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "Repositorio: ${owner.ifBlank { "rodservargas-creator" }}/${repo.ifBlank { "RODSER-HUB" }} ($branch)",
                        color = HubTextPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Carpeta: ${normalizarCarpeta(folder)} • Ciclo: ${configActual.durationHours}h",
                        color = HubTextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            TextButton(
                onClick = { mostrarAvanzado = !mostrarAvanzado },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = if (mostrarAvanzado) "Ocultar ajustes avanzados" else "Editar usuario / repo / rama / carpeta",
                    color = HubAccentPurple,
                    fontSize = 12.sp
                )
            }

            if (mostrarAvanzado) {
                OutlinedTextField(
                    value = owner,
                    onValueChange = { owner = it.trim() },
                    label = { Text("Usuario / Owner") },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = repo,
                    onValueChange = { repo = it.trim() },
                    label = { Text("Repositorio") },
                    singleLine = true,
                    colors = darkFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = branch,
                        onValueChange = { branch = it.trim().ifEmpty { "main" } },
                        label = { Text("Rama") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = folder,
                        onValueChange = { folder = it.trim().trim('/') },
                        label = { Text("Carpeta") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.weight(1.4f)
                    )
                }
            }

            Button(
                enabled = !verificando,
                onClick = {
                    focusManager.clearFocus()
                    val cleanToken = token.trim()
                    if (cleanToken.isEmpty()) {
                        esError = true
                        mensajeEstado = "Pega tu token de GitHub antes de continuar."
                        return@Button
                    }

                    val cleanOwner = owner.trim().ifEmpty { "rodservargas-creator" }
                    val cleanRepo = repo.trim().ifEmpty { "RODSER-HUB" }
                    val cleanBranch = branch.trim().ifEmpty { "main" }
                    val cleanFolder = normalizarCarpeta(folder)

                    verificando = true
                    esError = false
                    mensajeEstado = "Verificando conexión con GitHub..."

                    scope.launch {
                        val check = verificarConexionCompletaGitHub(
                            owner = cleanOwner,
                            repo = cleanRepo,
                            branch = cleanBranch,
                            token = cleanToken
                        )
                        verificando = false
                        if (check.ok) {
                            val verificada = configActual.copy(
                                githubOwner = cleanOwner,
                                githubRepo = cleanRepo,
                                githubBranch = cleanBranch,
                                scriptFolder = cleanFolder,
                                githubToken = cleanToken,
                                isVerified = true,
                                verifiedLogin = check.login
                            )
                            Toast.makeText(
                                context,
                                "Conectado como ${check.login}",
                                Toast.LENGTH_SHORT
                            ).show()
                            onConfigVerificadaYGuardada(verificada)
                        } else {
                            esError = true
                            mensajeEstado = check.detalle
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = HubAccentCyan,
                    contentColor = Color(0xFF04131A)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (verificando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color(0xFF04131A),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verificando...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Verificar y abrir RODSER HUB", fontWeight = FontWeight.Bold)
                }
            }

            if (mensajeEstado.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (esError) HubAccentRed.copy(alpha = 0.14f) else HubAccentCyan.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.dp,
                        if (esError) HubAccentRed.copy(alpha = 0.5f) else HubAccentCyan.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (esError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (esError) HubAccentRed else HubAccentCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mensajeEstado,
                            color = if (esError) Color(0xFFFCA5A5) else HubTextPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RodserHubMainDarkDashboard(
    config: AjustesConfig,
    onActualizarConfig: (AjustesConfig) -> Unit,
    onAbrirSetupAjustes: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // 0: Inicio (panel completo con Kill Switch, Clave/Loader, Código y Sesiones)
    // 1: Claves, 2: Script, 3: Monitor, 4: Ajustes
    var navIndex by remember { mutableIntStateOf(0) }

    var publicPassword by remember { mutableStateOf(config.publicPassword) }
    var adminPassword by remember { mutableStateOf(config.adminPassword) }
    var mostrarAdminPassword by remember { mutableStateOf(false) }
    var selectedScript by remember { mutableStateOf(normalizarNombreScript(config.selectedScript)) }
    var scriptPersonalizado by remember { mutableStateOf("") }

    var durationHoursText by remember { mutableStateOf(config.durationHours.toString()) }
    var lockedGlobal by remember { mutableStateOf(config.lockedGlobal) }
    var pausedGlobal by remember { mutableStateOf(config.pausedGlobal) }
    var forceUpdate by remember { mutableStateOf(config.forceUpdate) }
    var minVersion by remember { mutableStateOf(config.minVersion) }
    var statusMessage by remember { mutableStateOf(config.statusMessage) }
    var revokedIds by remember { mutableStateOf(config.revokedIds) }
    var rotateInvalidatesOld by remember { mutableStateOf(config.rotateInvalidatesOld) }
    var controlFileName by remember { mutableStateOf(config.controlFileName) }
    var onlineWindowSecText by remember { mutableStateOf(config.onlineWindowSec.toString()) }
    var heartbeatIntervalSecText by remember { mutableStateOf(config.heartbeatIntervalSec.toString()) }

    var clavePruebaAcceso by remember { mutableStateOf("") }
    var idSesionPrueba by remember { mutableStateOf("cliente_demo_01") }
    var resultadoValidacion by remember { mutableStateOf("") }

    var nombreScript by remember { mutableStateOf(normalizarNombreScript(config.selectedScript)) }
    var mensajeCommit by remember { mutableStateOf("Actualizar script en script/global") }
    var codigoScript by remember {
        mutableStateOf("-- Script Lua RODSER HUB\nprint(\"Cargado desde script\")\n")
    }
    var codigoAnteriorGuardado by remember { mutableStateOf(codigoScript) }
    var ultimaActualizacionTexto by remember { mutableStateOf("Hace 5 min") }

    var bannerMensaje by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }
    var filtroMonitoreo by remember { mutableStateOf("TODOS") }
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

    fun scriptEfectivoActual(): String {
        val custom = scriptPersonalizado.trim()
        return if (custom.isNotEmpty()) normalizarNombreScript(custom) else normalizarNombreScript(selectedScript)
    }

    fun sincronizarConfigLocal(
        overrideLocked: Boolean = lockedGlobal,
        overridePaused: Boolean = pausedGlobal,
        overrideScript: String? = null,
        overridePublicPass: String? = null
    ): AjustesConfig {
        val horas = durationHoursText.trim().toIntOrNull()?.coerceIn(1, 720) ?: 24
        val ventanaSeg = onlineWindowSecText.trim().toIntOrNull()?.coerceIn(15, 600) ?: 90
        val intervaloSeg = heartbeatIntervalSecText.trim().toIntOrNull()?.coerceIn(20, 600) ?: 60
        val clavePublica = (overridePublicPass ?: publicPassword).trim().ifEmpty { "Japon505" }
        val claveAdmin = adminPassword.trim().ifEmpty { "ADMIN-RODSER" }
        val scriptActivo = normalizarNombreScript(overrideScript ?: scriptEfectivoActual())

        val nueva = config.copy(
            publicPassword = clavePublica,
            adminPassword = claveAdmin,
            selectedScript = scriptActivo,
            durationHours = horas,
            lockedGlobal = overrideLocked,
            pausedGlobal = overridePaused,
            forceUpdate = forceUpdate,
            minVersion = minVersion.trim().ifEmpty { "1.0.0" },
            statusMessage = statusMessage.trim(),
            revokedIds = revokedIds.trim(),
            rotateInvalidatesOld = rotateInvalidatesOld,
            controlFileName = controlFileName.trim().ifEmpty { "control.json" },
            onlineWindowSec = ventanaSeg,
            heartbeatIntervalSec = intervaloSeg
        )
        onActualizarConfig(nueva)
        return nueva
    }

    suspend fun publicarControlActual(cfg: AjustesConfig, commitMsg: String): String {
        val res = subirArchivoEnCarpetaGitHub(
            owner = cfg.githubOwner,
            repo = cfg.githubRepo,
            branch = cfg.githubBranch,
            carpeta = cfg.scriptFolder,
            nombreArchivo = cfg.controlFileName,
            contenido = construirControlJson(cfg),
            mensaje = commitMsg,
            token = cfg.githubToken
        )
        if (res.contains("guardado automáticamente en 'hub_data'")) {
            val ajustada = cfg.copy(scriptFolder = "hub_data")
            onActualizarConfig(ajustada)
        } else if (res.contains("guardado automáticamente en 'rodser_scripts'")) {
            val ajustada = cfg.copy(scriptFolder = "rodser_scripts")
            onActualizarConfig(ajustada)
        } else if (res.contains("guardado automáticamente en 'panel_data'")) {
            val ajustada = cfg.copy(scriptFolder = "panel_data")
            onActualizarConfig(ajustada)
        }
        ultimaActualizacionTexto = "Justo ahora"
        return res
    }

    LaunchedEffect(config.githubToken, config.githubRepo) {
        if (config.githubToken.isNotBlank()) {
            resumenMonitoreo = cargarResumenMonitoreoGitHub(config)
        }
    }

    val cfgVistaPrevia = config.copy(
        publicPassword = publicPassword.trim().ifEmpty { "Japon505" },
        selectedScript = scriptEfectivoActual(),
        lockedGlobal = lockedGlobal,
        pausedGlobal = pausedGlobal
    )
    val urlRawActual = construirUrlRawScript(cfgVistaPrevia, cfgVistaPrevia.selectedScript)
    val comandoLoaderActual = construirComandoLoader(cfgVistaPrevia, cfgVistaPrevia.selectedScript)
    val paqueteCompartibleActual = construirPaqueteCompartible(
        cfgVistaPrevia,
        cfgVistaPrevia.selectedScript,
        cfgVistaPrevia.publicPassword
    )
    val adminDisplay = config.verifiedLogin.ifBlank { "Rodser" }
    val lineCount = codigoScript.lines().size

    Scaffold(
        containerColor = HubBgDeep,
        bottomBar = {
            Surface(
                color = HubSurfaceCard,
                border = BorderStroke(1.dp, HubBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val items = listOf(
                        Triple("Inicio", Icons.Rounded.Home, 0),
                        Triple("Claves", Icons.Rounded.VpnKey, 1),
                        Triple("Script", Icons.Rounded.Description, 2),
                        Triple("Monitor", Icons.Rounded.ShowChart, 3),
                        Triple("Ajustes", Icons.Rounded.Settings, 4)
                    )
                    items.forEach { (label, icon, idx) ->
                        val active = navIndex == idx
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    if (idx == 4) {
                                        onAbrirSetupAjustes()
                                    } else {
                                        navIndex = idx
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (active) HubAccentBlue else HubTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                color = if (active) HubAccentBlue else HubTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(HubBgDeep)
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. HEADER SUPERIOR: RODSER HUB + ONLINE + ADMIN
            HubDarkCard(accentBorder = HubBorderSubtle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = HubAccentAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "RODSER HUB",
                                color = HubTextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                        }
                        Text(
                            text = "Panel de Control Android • v1.2",
                            color = HubTextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = HubAccentGreen.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, HubAccentGreen.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(HubAccentGreen)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "ONLINE • GitHub Conectado",
                                    color = HubAccentGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onAbrirSetupAjustes() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = HubTextSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Admin: $adminDisplay",
                                color = HubTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // 3 TARJETAS DE ESTADO SUPERIORES (Claves Activas / Clientes Hoy / Estado)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = HubSurfaceElevated,
                        border = BorderStroke(1.dp, HubBorderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.VpnKey, null, tint = HubAccentAmber, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Claves Activas", color = HubTextSecondary, fontSize = 10.sp)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${resumenMonitoreo.activosVigentes} / ${config.durationHours * 10 + 26}",
                                color = HubTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = HubSurfaceElevated,
                        border = BorderStroke(1.dp, HubBorderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Clientes Hoy", color = HubTextSecondary, fontSize = 10.sp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = resumenMonitoreo.totalHistorial.toString(),
                                color = HubTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = HubSurfaceElevated,
                        border = BorderStroke(1.dp, HubBorderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("Estado:", color = HubTextSecondary, fontSize = 10.sp)
                            Spacer(modifier = Modifier.height(3.dp))
                            val estadoLabel = when {
                                lockedGlobal -> "BLOQUEADO"
                                pausedGlobal -> "PAUSADO"
                                else -> "OPERATIVO"
                            }
                            val estadoColor = when {
                                lockedGlobal -> HubAccentRed
                                pausedGlobal -> HubAccentAmber
                                else -> HubAccentGreen
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = estadoColor.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, estadoColor.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = estadoLabel,
                                    color = estadoColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (bannerMensaje.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = HubSurfaceElevated,
                    border = BorderStroke(1.dp, HubAccentCyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = bannerMensaje,
                        color = HubTextPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // 2. BOTÓN DE APAGADO (KILL SWITCH)
            if (navIndex == 0 || navIndex == 3) {
                HubDarkCard(
                    accentBorder = if (lockedGlobal) HubAccentRed.copy(alpha = 0.7f) else HubBorderSubtle
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Lock, null, tint = HubAccentRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "BOTÓN DE APAGADO (KILL SWITCH)",
                            color = HubTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    val estadoEjecucionTexto = when {
                        lockedGlobal -> "ESTADO: DETENIDO PARA TODOS (Kill Switch activo)"
                        pausedGlobal -> "ESTADO: PAUSADO TEMPORALMENTE"
                        else -> "ESTADO: EN EJECUCIÓN (Script Activo)"
                    }
                    Text(
                        text = estadoEjecucionTexto,
                        color = if (lockedGlobal) HubAccentRed else if (pausedGlobal) HubAccentAmber else HubAccentGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Botón PAUSAR EJECUCIÓN / REANUDAR EJECUCIÓN
                    Button(
                        enabled = !cargando,
                        onClick = {
                            val nuevoPausado = !pausedGlobal
                            pausedGlobal = nuevoPausado
                            val cfg = sincronizarConfigLocal(overridePaused = nuevoPausado)
                            cargando = true
                            bannerMensaje = if (nuevoPausado) "Pausando ejecución en GitHub..." else "Reanudando ejecución en GitHub..."
                            scope.launch {
                                val res = publicarControlActual(
                                    cfg,
                                    if (nuevoPausado) "Pausar ejecución RODSER-HUB" else "Reanudar ejecución RODSER-HUB"
                                )
                                cargando = false
                                bannerMensaje = res
                                Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HubAccentAmber,
                            contentColor = Color(0xFF1A1202)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Icon(
                            imageVector = if (pausedGlobal) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (pausedGlobal) "REANUDAR EJECUCIÓN" else "PAUSAR EJECUCIÓN",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }

                    // Botón DETENER SCRIPT (APAGAR PARA TODOS) / ACTIVAR SCRIPT
                    Button(
                        enabled = !cargando,
                        onClick = {
                            val nuevoBloqueo = !lockedGlobal
                            lockedGlobal = nuevoBloqueo
                            val cfg = sincronizarConfigLocal(overrideLocked = nuevoBloqueo)
                            cargando = true
                            bannerMensaje = if (nuevoBloqueo) "Activando Kill Switch global..." else "Reactivando script global..."
                            scope.launch {
                                val res = publicarControlActual(
                                    cfg,
                                    if (nuevoBloqueo) "Kill Switch: detener script para todos" else "Reactivar script RODSER-HUB"
                                )
                                cargando = false
                                bannerMensaje = res
                                Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (lockedGlobal) HubAccentGreen else HubAccentRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (lockedGlobal) "REACTIVAR SCRIPT PARA TODOS" else "DETENER SCRIPT (APAGAR PARA TODOS)",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }

                    Text(
                        text = "Apaga el script inmediatamente para todos los usuarios conectados.",
                        color = HubTextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // 3. CONTRASEÑA Y COMANDO LOADER + PAQUETE COMPARTIBLE
            if (navIndex == 0 || navIndex == 1) {
                HubDarkCard(accentBorder = HubAccentBlue.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VpnKey, null, tint = HubAccentAmber, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Contraseña y Comando Loader",
                                color = HubTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        TextButton(
                            onClick = {
                                val aleatoria = "RODSER-${(1000..9999).random()}"
                                publicPassword = aleatoria
                                onActualizarConfig(config.copy(publicPassword = aleatoria))
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Rounded.LockReset, null, tint = HubAccentPurple, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Aleatoria", color = HubAccentPurple, fontSize = 11.sp)
                        }
                    }

                    OutlinedTextField(
                        value = publicPassword,
                        onValueChange = { nueva ->
                            publicPassword = nueva
                            if (nueva.isNotBlank()) {
                                onActualizarConfig(config.copy(publicPassword = nueva))
                            }
                        },
                        label = { Text("Contraseña personalizada") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Seleccionar script:",
                        color = HubTextSecondary,
                        fontSize = 11.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SCRIPTS_DISPONIBLES.forEach { scriptOpc ->
                            val isSel = scriptPersonalizado.isBlank() && selectedScript == scriptOpc
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        scriptPersonalizado = ""
                                        selectedScript = scriptOpc
                                        nombreScript = scriptOpc
                                        onActualizarConfig(config.copy(selectedScript = scriptOpc))
                                    },
                                color = if (isSel) HubAccentBlue.copy(alpha = 0.22f) else HubSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSel) HubAccentBlue else HubBorderSubtle
                                )
                            ) {
                                Text(
                                    text = scriptOpc,
                                    color = if (isSel) HubAccentBlue else HubTextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = HubSurfaceElevated,
                            border = BorderStroke(1.dp, HubBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Schedule, null, tint = HubAccentCyan, modifier = Modifier.size(13.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Ciclo: ${durationHoursText.ifBlank { "24" }} Horas",
                                    color = HubTextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        OutlinedTextField(
                            value = scriptPersonalizado,
                            onValueChange = { textoScript ->
                                scriptPersonalizado = textoScript
                                if (textoScript.isNotBlank()) {
                                    val limpio = normalizarNombreScript(textoScript)
                                    nombreScript = limpio
                                    onActualizarConfig(config.copy(selectedScript = limpio))
                                }
                            },
                            label = { Text("Script custom (.lua)") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Caja "Listo para compartir" con Contraseña + Comando + Link GitHub
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HubBgDeep,
                        border = BorderStroke(1.dp, HubBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "Listo para compartir:",
                                color = HubTextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "RODSER HUB • ${cfgVistaPrevia.selectedScript}",
                                color = HubTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Contraseña: ${cfgVistaPrevia.publicPassword}",
                                color = HubAccentCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Comando: $comandoLoaderActual",
                                color = HubTextPrimary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "Link GitHub: $urlRawActual",
                                color = HubTextSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Botones COPIAR PAQUETE / Comando / Clave
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                val cfg = sincronizarConfigLocal()
                                val paquete = construirPaqueteCompartible(cfg, cfg.selectedScript, cfg.publicPassword)
                                copiarAlPortapapeles(context, "Paquete completo", paquete)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HubAccentBlue,
                                contentColor = Color(0xFF04131A)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(36.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("COPIAR PAQUETE", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                copiarAlPortapapeles(context, "Comando Loader", comandoLoaderActual)
                            },
                            border = BorderStroke(1.dp, HubBorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HubTextPrimary),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                        ) {
                            Icon(Icons.Rounded.Code, null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Comando", fontSize = 10.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                copiarAlPortapapeles(context, "Contraseña", cfgVistaPrevia.publicPassword)
                            },
                            border = BorderStroke(1.dp, HubBorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HubTextPrimary),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(36.dp)
                        ) {
                            Icon(Icons.Rounded.VpnKey, null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Clave", fontSize = 10.sp, maxLines = 1)
                        }
                    }

                    if (navIndex == 1) {
                        OutlinedTextField(
                            value = adminPassword,
                            onValueChange = { nuevaAdmin ->
                                adminPassword = nuevaAdmin
                                if (nuevaAdmin.isNotBlank()) {
                                    onActualizarConfig(config.copy(adminPassword = nuevaAdmin))
                                }
                            },
                            label = { Text("Contraseña Administrador") },
                            singleLine = true,
                            visualTransformation = if (mostrarAdminPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { mostrarAdminPassword = !mostrarAdminPassword }) {
                                    Icon(
                                        if (mostrarAdminPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = null
                                    )
                                }
                            },
                            colors = darkFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            enabled = !cargando,
                            onClick = {
                                val cfg = sincronizarConfigLocal()
                                cargando = true
                                scope.launch {
                                    val res = publicarControlActual(cfg, "Actualizar clave y script ${cfg.selectedScript}")
                                    cargando = false
                                    bannerMensaje = res
                                    copiarAlPortapapeles(context, "Paquete completo", paqueteCompartibleActual)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = HubAccentPurple, contentColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Guardar y publicar clave en GitHub", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        // Validación por ID de cliente
                        OutlinedTextField(
                            value = idSesionPrueba,
                            onValueChange = { idSesionPrueba = it.trim() },
                            label = { Text("ID del cliente (ej. cliente_demo_01)") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = clavePruebaAcceso,
                            onValueChange = { clavePruebaAcceso = it },
                            label = { Text("Probar contraseña") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            enabled = !cargando,
                            onClick = {
                                val cfg = sincronizarConfigLocal()
                                val clave = clavePruebaAcceso.trim()
                                resultadoValidacion = when {
                                    clave.isEmpty() -> "Escribe una contraseña para probar."
                                    clave == cfg.adminPassword.trim() -> "Admin verificado (no suma en contador de clientes)."
                                    clave != cfg.publicPassword.trim() -> "Clave incorrecta. Activa: ${cfg.publicPassword}"
                                    else -> {
                                        val sid = idSesionPrueba.trim().ifEmpty { "cliente_${System.currentTimeMillis()}" }
                                        cargando = true
                                        scope.launch {
                                            val res = registrarYConsultarSesion24h(cfg, sid, enviarHeartbeat = true)
                                            resumenMonitoreo = cargarResumenMonitoreoGitHub(cfg)
                                            cargando = false
                                            resultadoValidacion = res
                                        }
                                        "Validando sesión..."
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, HubAccentCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HubAccentCyan),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Validar con ID de cliente", fontSize = 12.sp)
                        }
                        if (resultadoValidacion.isNotEmpty()) {
                            Text(resultadoValidacion, color = HubTextPrimary, fontSize = 11.sp)
                        }
                    }
                }
            }

            // 4. CONFIGURACIÓN Y CÓDIGO (SUBIR LUA)
            if (navIndex == 0 || navIndex == 2) {
                HubDarkCard(accentBorder = HubBorderSubtle) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Settings, null, tint = HubAccentCyan, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Configuración y Código (${normalizarNombreScript(nombreScript)})",
                            color = HubTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    OutlinedTextField(
                        value = nombreScript,
                        onValueChange = { nuevo ->
                            nombreScript = nuevo
                            if (nuevo.isNotBlank()) {
                                selectedScript = normalizarNombreScript(nuevo)
                            }
                        },
                        label = { Text("Archivo (${normalizarNombreScript(nombreScript)} • $lineCount líneas)") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = mensajeCommit,
                        onValueChange = { mensajeCommit = it },
                        label = { Text("Mensaje") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (navIndex == 2) {
                        OutlinedTextField(
                            value = codigoScript,
                            onValueChange = { codigoScript = it },
                            label = { Text("Código Lua") },
                            minLines = 7,
                            textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 11.sp),
                            colors = darkFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Fila de 3 botones: Subir a GitHub | Publicar Cambios | Revertir
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            enabled = !cargando,
                            onClick = {
                                focusManager.clearFocus()
                                val target = normalizarNombreScript(nombreScript)
                                val cfg = sincronizarConfigLocal(overrideScript = target)
                                cargando = true
                                bannerMensaje = "Subiendo $target a ${cfg.scriptFolder}..."
                                scope.launch {
                                    codigoAnteriorGuardado = codigoScript
                                    val res = subirScriptAGitHub(
                                        owner = cfg.githubOwner,
                                        repo = cfg.githubRepo,
                                        branch = cfg.githubBranch,
                                        carpeta = cfg.scriptFolder,
                                        nombreArchivo = target,
                                        contenidoLua = codigoScript,
                                        mensaje = mensajeCommit.trim().ifEmpty { "Subir $target" },
                                        token = cfg.githubToken
                                    )
                                    ultimaActualizacionTexto = "Justo ahora"
                                    cargando = false
                                    bannerMensaje = res
                                    Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HubAccentBlue,
                                contentColor = Color(0xFF04131A)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1.15f)
                                .height(36.dp)
                        ) {
                            Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Subir a GitHub", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        Button(
                            enabled = !cargando,
                            onClick = {
                                focusManager.clearFocus()
                                val target = normalizarNombreScript(nombreScript)
                                val cfg = sincronizarConfigLocal(overrideScript = target)
                                cargando = true
                                bannerMensaje = "Publicando cambios de $target y ${cfg.controlFileName}..."
                                scope.launch {
                                    val resScript = subirScriptAGitHub(
                                        owner = cfg.githubOwner,
                                        repo = cfg.githubRepo,
                                        branch = cfg.githubBranch,
                                        carpeta = cfg.scriptFolder,
                                        nombreArchivo = target,
                                        contenidoLua = codigoScript,
                                        mensaje = mensajeCommit.trim().ifEmpty { "Publicar cambios $target" },
                                        token = cfg.githubToken
                                    )
                                    val resCtrl = publicarControlActual(cfg, "Publicar control $target")
                                    cargando = false
                                    bannerMensaje = "$resScript | $resCtrl"
                                    Toast.makeText(context, "Cambios publicados", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HubAccentGreen,
                                contentColor = Color(0xFF041A12)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(36.dp)
                        ) {
                            Icon(Icons.Rounded.Sync, null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Publicar Cambios", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }

                        Button(
                            enabled = !cargando,
                            onClick = {
                                codigoScript = codigoAnteriorGuardado
                                val target = normalizarNombreScript(nombreScript)
                                val cfg = sincronizarConfigLocal(overrideScript = target)
                                cargando = true
                                scope.launch {
                                    val res = subirScriptAGitHub(
                                        owner = cfg.githubOwner,
                                        repo = cfg.githubRepo,
                                        branch = cfg.githubBranch,
                                        carpeta = cfg.scriptFolder,
                                        nombreArchivo = target,
                                        contenidoLua = codigoAnteriorGuardado,
                                        mensaje = "Revertir $target",
                                        token = cfg.githubToken
                                    )
                                    ultimaActualizacionTexto = "Revertido ahora"
                                    cargando = false
                                    bannerMensaje = res
                                    Toast.makeText(context, "Revertido", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HubAccentRed.copy(alpha = 0.25f),
                                contentColor = Color(0xFFFCA5A5)
                            ),
                            border = BorderStroke(1.dp, HubAccentRed.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(36.dp)
                        ) {
                            Icon(Icons.Rounded.Undo, null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("Revertir", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    Text(
                        text = "Rama: ${config.githubBranch} • ${config.scriptFolder} • $ultimaActualizacionTexto",
                        color = HubTextSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            // 5. ACTIVIDAD Y SESIONES POR ID + REVOCAR
            if (navIndex == 0 || navIndex == 3) {
                HubDarkCard(accentBorder = HubBorderSubtle) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.History, null, tint = HubAccentPurple, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Actividad y Sesiones por ID",
                                color = HubTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    if (!cargando) {
                                        val cfg = sincronizarConfigLocal()
                                        cargando = true
                                        scope.launch {
                                            resumenMonitoreo = cargarResumenMonitoreoGitHub(cfg)
                                            cargando = false
                                            bannerMensaje = "Sesiones actualizadas (${resumenMonitoreo.totalHistorial})"
                                        }
                                    }
                                },
                            color = HubSurfaceElevated,
                            border = BorderStroke(1.dp, HubBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Refresh, null, tint = HubAccentCyan, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Refrescar", color = HubTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (navIndex == 3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("TODOS", "ACTIVOS", "SIMULTANEOS", "VENCIDOS").forEach { filtro ->
                                FilterChip(
                                    selected = filtroMonitoreo == filtro,
                                    onClick = { filtroMonitoreo = filtro },
                                    label = { Text(filtro, fontSize = 10.sp, maxLines = 1) }
                                )
                            }
                        }
                    }

                    val sesionesMostradas = remember(resumenMonitoreo.sesiones, filtroMonitoreo, navIndex) {
                        val base = if (navIndex == 3) {
                            when (filtroMonitoreo) {
                                "ACTIVOS" -> resumenMonitoreo.sesiones.filter { !it.expired && !it.revoked }
                                "VENCIDOS" -> resumenMonitoreo.sesiones.filter { it.expired }
                                "SIMULTANEOS" -> resumenMonitoreo.sesiones.filter { it.onlineNow && !it.expired && !it.revoked }
                                else -> resumenMonitoreo.sesiones
                            }
                        } else {
                            resumenMonitoreo.sesiones
                        }
                        base.take(if (navIndex == 0) 4 else 20)
                    }

                    if (sesionesMostradas.isEmpty()) {
                        Text(
                            text = "Sin sesiones registradas aún. Toca Refrescar o valida una sesión.",
                            color = HubTextSecondary,
                            fontSize = 11.sp
                        )
                    } else {
                        sesionesMostradas.forEach { sesion ->
                            val estadoTxt = when {
                                sesion.revoked -> "REVOCADA"
                                sesion.expired -> "EXPIRADA"
                                sesion.onlineNow -> "EN USO • Restan ${sesion.remainingFormatted}"
                                else -> "ACTIVA • Restan ${sesion.remainingFormatted}"
                            }
                            val estadoCol = when {
                                sesion.revoked -> HubAccentRed
                                sesion.expired -> HubAccentRed
                                sesion.onlineNow -> HubAccentGreen
                                else -> HubAccentBlue
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HubSurfaceElevated,
                                border = BorderStroke(1.dp, HubBorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sesion.sessionId,
                                            color = HubTextPrimary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = estadoTxt,
                                            color = estadoCol,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Button(
                                        enabled = !cargando && !sesion.revoked,
                                        onClick = {
                                            val actuales = revokedIds
                                                .split(",", "\n", ";")
                                                .map { it.trim() }
                                                .filter { it.isNotEmpty() }
                                                .toMutableSet()
                                            actuales.add(sesion.sessionId)
                                            revokedIds = actuales.joinToString(", ")
                                            val cfg = sincronizarConfigLocal()
                                            cargando = true
                                            scope.launch {
                                                val res = publicarControlActual(cfg, "Revocar sesión ${sesion.sessionId}")
                                                resumenMonitoreo = cargarResumenMonitoreoGitHub(cfg)
                                                cargando = false
                                                bannerMensaje = "Revocado ${sesion.sessionId} • $res"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = HubAccentRed.copy(alpha = 0.22f),
                                            contentColor = Color(0xFFFCA5A5)
                                        ),
                                        border = BorderStroke(1.dp, HubAccentRed.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(
                                            text = if (sesion.revoked) "Revocada" else "Revocar",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun MetricMiniCard(
    titulo: String,
    valor: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = HubSurfaceCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = valor,
                color = accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = titulo,
                color = HubTextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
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

private suspend fun intentarSubirEnCarpeta(
    owner: String,
    repo: String,
    branch: String,
    carpeta: String,
    nombreArchivo: String,
    contenido: String,
    mensaje: String,
    token: String,
    maxReintentos: Int
): ResultadoPutGitHub {
    val ruta = construirRutaArchivo(carpeta, nombreArchivo)
    val apiUrl = "https://api.github.com/repos/$owner/$repo/contents/$ruta"
    var shaActual = obtenerShaExistente(apiUrl, branch, token)
    var ultimoResultado = ResultadoPutGitHub(false, false, "No se pudo completar la operacion.")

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
            return ultimoResultado
        }
        if (!ultimoResultado.conflictoSha) {
            return ultimoResultado
        }
        delay((180L * (intento + 1)) + ((intento * 73L) % 210L))
        shaActual = obtenerShaExistente(apiUrl, branch, token)
    }

    return ResultadoPutGitHub(
        ok = false,
        conflictoSha = ultimoResultado.conflictoSha,
        mensaje = "${ultimoResultado.mensaje} (tras reintentos)"
    )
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

    val carpetaBase = normalizarCarpeta(carpeta)
    val resultadoPrincipal = intentarSubirEnCarpeta(
        owner = owner,
        repo = repo,
        branch = branch,
        carpeta = carpetaBase,
        nombreArchivo = nombreArchivo,
        contenido = contenido,
        mensaje = mensaje,
        token = token,
        maxReintentos = maxReintentos
    )
    if (resultadoPrincipal.ok) {
        return@withContext resultadoPrincipal.mensaje
    }

    val esConflictoSubdirectorio = resultadoPrincipal.mensaje.contains("subdirectory", ignoreCase = true) ||
        resultadoPrincipal.mensaje.contains("file exists", ignoreCase = true) ||
        resultadoPrincipal.mensaje.contains("409", ignoreCase = true)

    if (esConflictoSubdirectorio) {
        val alternativas = listOf("hub_data", "rodser_scripts", "panel_data").filter { it != carpetaBase }
        for (alt in alternativas) {
            val resAlt = intentarSubirEnCarpeta(
                owner = owner,
                repo = repo,
                branch = branch,
                carpeta = alt,
                nombreArchivo = nombreArchivo,
                contenido = contenido,
                mensaje = mensaje,
                token = token,
                maxReintentos = 3
            )
            if (resAlt.ok) {
                return@withContext "${resAlt.mensaje} (Nota: '$carpetaBase' dio 409 en GitHub; guardado automáticamente en '$alt')."
            }
        }
        return@withContext "Conflicto 409 en GitHub al intentar escribir en '$carpetaBase'. Revisa si existe un archivo o carpeta en conflicto en el repositorio."
    }

    return@withContext resultadoPrincipal.mensaje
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
        return@withContext "Falta el token de GitHub para registrar o consultar la sesion."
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
        return@withContext "Sesion '$sessionId' revocada/bloqueada puntualmente."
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
            mensaje = "Actualizar sesion $sessionId",
            token = cfg.githubToken,
            shaConocido = archivoActual.sha
        )

        if (putRes.ok) {
            return@withContext if (vencido) {
                "Ciclo cumplido para '$sessionId'. Tiempo restante: 0h 0m (${putRes.mensaje})"
            } else {
                "Sesion '$sessionId' activa con ciclo individual. Tiempo restante: ${formatearRestante(restanteMs)} (${putRes.mensaje})"
            }
        }

        if (!putRes.conflictoSha) {
            return@withContext putRes.mensaje
        }

        delay((200L * (intento + 1)) + ((intento * 89L) % 240L))
    }

    "No se pudo guardar '$sessionId' tras reintentos por choque de escritura simultanea."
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

private suspend fun verificarConexionCompletaGitHub(
    owner: String,
    repo: String,
    branch: String,
    token: String
): VerificacionConexionResult = withContext(Dispatchers.IO) {
    if (token.isBlank()) {
        return@withContext VerificacionConexionResult(false, "", "Falta el token de GitHub.")
    }
    try {
        val usuario = getGitHub("https://api.github.com/user", token)
        if (usuario.first != 200) {
            val msg = if (usuario.first == 401) {
                "Token invalido o expirado (HTTP 401). Genera un token nuevo en GitHub."
            } else {
                "No se pudo validar el token (HTTP ${usuario.first})."
            }
            return@withContext VerificacionConexionResult(false, "", msg)
        }
        val login = runCatching { JSONObject(usuario.second).optString("login") }.getOrDefault("")

        val repoResp = getGitHub("https://api.github.com/repos/$owner/$repo", token)
        if (repoResp.first != 200) {
            return@withContext VerificacionConexionResult(
                false,
                login,
                "No se encontro el repositorio $owner/$repo o el token no tiene acceso (HTTP ${repoResp.first})."
            )
        }

        val permisos = runCatching { JSONObject(repoResp.second).optJSONObject("permissions") }.getOrNull()
        if (permisos != null && !permisos.optBoolean("push", false)) {
            return@withContext VerificacionConexionResult(
                false,
                login,
                "El token no tiene permiso de escritura (Contents: Read & write) en $owner/$repo."
            )
        }

        val ramaResp = getGitHub("https://api.github.com/repos/$owner/$repo/branches/$branch", token)
        if (ramaResp.first != 200) {
            return@withContext VerificacionConexionResult(
                false,
                login,
                "La rama '$branch' no existe en $owner/$repo (HTTP ${ramaResp.first})."
            )
        }

        VerificacionConexionResult(
            ok = true,
            login = login,
            detalle = "Conexion verificada con $owner/$repo ($branch)."
        )
    } catch (e: Exception) {
        VerificacionConexionResult(
            false,
            "",
            "Sin conexion o error de red: ${e.message ?: "desconocido"}"
        )
    }
}

suspend fun probarConexionGitHub(
    owner: String,
    repo: String,
    branch: String,
    token: String
): String {
    val res = verificarConexionCompletaGitHub(owner, repo, branch, token)
    return if (res.ok) "✔ ${res.detalle}" else "✘ ${res.detalle}"
}