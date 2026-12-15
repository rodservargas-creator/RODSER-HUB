package com.rodserhub.panel.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.VerifiedUser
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

// Paleta oscura personalizada RODSER HUB
val HubBgDeep = Color(0xFF06080D)
val HubSurfaceCard = Color(0xFF0E121B)
val HubSurfaceElevated = Color(0xFF151B28)
val HubBorderSubtle = Color(0xFF232C3F)
val HubAccentCyan = Color(0xFF00E5FF)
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
    val isVerified: Boolean = false,
    val verifiedLogin: String = "",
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
    val tokenGuardado = prefs.getString(KEY_TOKEN, "") ?: ""
    val verificadoGuardado = prefs.getBoolean(KEY_VERIFIED, false) && tokenGuardado.isNotBlank()
    return AjustesConfig(
        githubOwner = prefs.getString(KEY_OWNER, "rodservargas-creator") ?: "rodservargas-creator",
        githubRepo = prefs.getString(KEY_REPO, "RODSER-HUB") ?: "RODSER-HUB",
        githubBranch = prefs.getString(KEY_BRANCH, "main") ?: "main",
        scriptFolder = normalizarCarpeta(prefs.getString(KEY_FOLDER, "script/global") ?: "script/global"),
        githubToken = tokenGuardado,
        isVerified = verificadoGuardado,
        verifiedLogin = prefs.getString(KEY_VERIFIED_LOGIN, "") ?: "",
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
        .putBoolean(KEY_VERIFIED, config.isVerified && config.githubToken.trim().isNotEmpty())
        .putString(KEY_VERIFIED_LOGIN, config.verifiedLogin.trim())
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

fun construirRawUrlScriptGitHub(config: AjustesConfig, nombreScript: String): String {
    val owner = config.githubOwner.trim()
    val repo = config.githubRepo.trim()
    val branch = config.githubBranch.trim().ifEmpty { "main" }
    val carpeta = normalizarCarpeta(config.scriptFolder)
    val archivoLimpio = nombreScript.trim().trim('/').let {
        if (it.isEmpty()) "Duels.lua"
        else if (it.endsWith(".lua", ignoreCase = true)) it
        else "$it.lua"
    }
    return if (carpeta.isEmpty()) {
        "https://raw.githubusercontent.com/$owner/$repo/$branch/$archivoLimpio"
    } else {
        "https://raw.githubusercontent.com/$owner/$repo/$branch/$carpeta/$archivoLimpio"
    }
}

fun construirComandoLoadstring(config: AjustesConfig, nombreScript: String): String {
    val rawUrl = construirRawUrlScriptGitHub(config, nombreScript)
    return "loadstring(game:HttpGet(\"$rawUrl\"))()"
}

fun construirPaqueteCompartir(config: AjustesConfig, nombreScript: String): String {
    val clave = config.publicPassword.trim().ifEmpty { "RODSER-24H" }
    val comando = construirComandoLoadstring(config, nombreScript)
    return """
        |RODSER HUB (${config.durationHours}h)
        |Contrasena: $clave
        |Script:
        |$comando
    """.trimMargin()
}

fun copiarAlPortapapeles(context: Context, etiqueta: String, texto: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(etiqueta, texto))
    Toast.makeText(context, "$etiqueta copiado", Toast.LENGTH_SHORT).show()
}

fun compartirTextoExterno(context: Context, texto: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    val chooser = Intent.createChooser(sendIntent, "Compartir script y contrasena")
    context.startActivity(chooser)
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
    // Si ya estaba guardado y verificado previamente, entra directo al panel negro principal.
    // Si falta token o aún no se verifica, abre primero la pantalla inicial de vinculación.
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
        shape = RoundedCornerShape(16.dp),
        color = HubSurfaceCard,
        border = BorderStroke(1.dp, accentBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                    colors = listOf(Color(0xFF0A0F1D), HubBgDeep, Color(0xFF04060A))
                )
            )
            .verticalScroll(scrollState)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Encabezado estilo RODSER HUB
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(HubAccentCyan, HubAccentPurple))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "RODSER HUB",
                        color = HubTextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Vinculacion Inicial con GitHub",
                        color = HubAccentCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (permitirVolverAlHub) {
                OutlinedButton(
                    onClick = onVolverAlHub,
                    border = BorderStroke(1.dp, HubBorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HubTextPrimary)
                ) {
                    Text("Volver al Hub")
                }
            }
        }

        HubDarkCard(accentBorder = HubAccentCyan.copy(alpha = 0.45f)) {
            Text(
                text = "Paso unico de activacion",
                color = HubTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Text(
                text = "Toda la configuracion base ya viene lista por defecto. Solo pega tu GitHub Personal Access Token (con permiso Contents: Read & write) para verificar la conexion y desbloquear el panel principal.",
                color = HubTextSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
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
                label = { Text("GitHub Access Token (ghp_... o github_pat_...)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                colors = darkFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            // Resumen de configuración predeterminada ya lista
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HubSurfaceElevated,
                border = BorderStroke(1.dp, HubBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Configuracion predeterminada lista:",
                        color = HubAccentCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Repositorio: ${owner.ifBlank { "rodservargas-creator" }}/${repo.ifBlank { "RODSER-HUB" }} ($branch)",
                        color = HubTextPrimary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "Carpeta global: ${normalizarCarpeta(folder)} | Ciclo: ${configActual.durationHours}h",
                        color = HubTextSecondary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            TextButton(
                onClick = { mostrarAvanzado = !mostrarAvanzado },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(
                    text = if (mostrarAvanzado) "Ocultar parametros del repositorio" else "Editar usuario / repo / rama / carpeta (opcional)",
                    color = HubAccentPurple,
                    fontSize = 13.sp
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
                    mensajeEstado = "Verificando token, repositorio y permisos..."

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
                                "Vinculado correctamente (${check.login})",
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
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                if (verificando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color(0xFF04131A),
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("Verificando acceso...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar, verificar y abrir RODSER HUB", fontWeight = FontWeight.Bold)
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
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (esError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (esError) HubAccentRed else HubAccentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = mensajeEstado,
                            color = if (esError) Color(0xFFFCA5A5) else HubTextPrimary,
                            fontSize = 13.sp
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

    var tabSeleccionada by remember { mutableIntStateOf(0) } // 0: Control, 1: Claves, 2: Monitoreo, 3: Scripts

    var publicPassword by remember { mutableStateOf(config.publicPassword) }
    var adminPassword by remember { mutableStateOf(config.adminPassword) }
    var durationHoursText by remember { mutableStateOf(config.durationHours.toString()) }
    var lockedGlobal by remember { mutableStateOf(config.lockedGlobal) }
    var forceUpdate by remember { mutableStateOf(config.forceUpdate) }
    var minVersion by remember { mutableStateOf(config.minVersion) }
    var statusMessage by remember { mutableStateOf(config.statusMessage) }
    var revokedIds by remember { mutableStateOf(config.revokedIds) }
    var rotateInvalidatesOld by remember { mutableStateOf(config.rotateInvalidatesOld) }
    var controlFileName by remember { mutableStateOf(config.controlFileName) }
    var onlineWindowSecText by remember { mutableStateOf(config.onlineWindowSec.toString()) }
    var heartbeatIntervalSecText by remember { mutableStateOf(config.heartbeatIntervalSec.toString()) }

    var clavePruebaAcceso by remember { mutableStateOf("") }
    var idSesionPrueba by remember { mutableStateOf("cliente_prueba_1") }
    var resultadoValidacion by remember { mutableStateOf("") }

    var nombreScript by remember { mutableStateOf("Duels.lua") }
    var mensajeCommit by remember { mutableStateOf("Actualizar script en script/global") }
    var codigoScript by remember {
        mutableStateOf("-- Script Lua para RODSER HUB\nprint(\"Cargado desde script/global\")\n")
    }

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

    fun sincronizarConfigLocal(): AjustesConfig {
        val horas = durationHoursText.trim().toIntOrNull()?.coerceIn(1, 720) ?: 24
        val ventanaSeg = onlineWindowSecText.trim().toIntOrNull()?.coerceIn(15, 600) ?: 90
        val intervaloSeg = heartbeatIntervalSecText.trim().toIntOrNull()?.coerceIn(20, 600) ?: 60
        val nueva = config.copy(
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
        onActualizarConfig(nueva)
        return nueva
    }

    // Carga inicial ligera del monitoreo al abrir el panel oscuro
    LaunchedEffect(config.githubToken, config.githubRepo) {
        if (config.githubToken.isNotBlank()) {
            resumenMonitoreo = cargarResumenMonitoreoGitHub(config)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(HubBgDeep)
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // BARRA SUPERIOR OSCURA PERSONALIZADA
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = HubSurfaceCard,
            border = BorderStroke(1.dp, HubBorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0E1525), HubSurfaceCard)
                        )
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(listOf(HubAccentCyan, HubAccentPurple))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "RODSER HUB",
                                color = HubTextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (lockedGlobal) HubAccentRed else HubAccentGreen)
                            )
                        }
                        Text(
                            text = "${config.githubOwner}/${config.githubRepo} • ${config.scriptFolder}",
                            color = HubTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = onAbrirSetupAjustes,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(HubSurfaceElevated)
                        .border(1.dp, HubBorderSubtle, RoundedCornerShape(10.dp))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Ajustes GitHub",
                        tint = HubAccentCyan
                    )
                }
            }
        }

        // TARJETAS DE MÉTRICAS RÁPIDAS (ESTILO NEÓN OSCURO)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricMiniCard(
                titulo = "EN USO",
                valor = resumenMonitoreo.simultaneosAhora.toString(),
                accent = HubAccentGreen,
                modifier = Modifier.weight(1f)
            )
            MetricMiniCard(
                titulo = "VIGENTES",
                valor = resumenMonitoreo.activosVigentes.toString(),
                accent = HubAccentCyan,
                modifier = Modifier.weight(1f)
            )
            MetricMiniCard(
                titulo = "VENCIDOS",
                valor = resumenMonitoreo.vencidos.toString(),
                accent = HubAccentAmber,
                modifier = Modifier.weight(1f)
            )
            MetricMiniCard(
                titulo = "TOTAL",
                valor = resumenMonitoreo.totalHistorial.toString(),
                accent = HubAccentPurple,
                modifier = Modifier.weight(1f)
            )
        }

        // NAVEGACIÓN DE MÓDULOS EN BARRA OSCURA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(HubSurfaceCard)
                .border(1.dp, HubBorderSubtle, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val modulos = listOf(
                Pair("Control", Icons.Rounded.Bolt),
                Pair("Claves", Icons.Rounded.VpnKey),
                Pair("Monitor", Icons.Rounded.Groups),
                Pair("Scripts", Icons.Rounded.Code)
            )
            modulos.forEachIndexed { index, (titulo, icono) ->
                val activo = tabSeleccionada == index
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { tabSeleccionada = index },
                    color = if (activo) HubAccentCyan.copy(alpha = 0.16f) else Color.Transparent,
                    border = if (activo) BorderStroke(1.dp, HubAccentCyan.copy(alpha = 0.6f)) else null
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = icono,
                            contentDescription = null,
                            tint = if (activo) HubAccentCyan else HubTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = titulo,
                            color = if (activo) HubTextPrimary else HubTextSecondary,
                            fontSize = 11.sp,
                            fontWeight = if (activo) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (bannerMensaje.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = HubSurfaceElevated,
                border = BorderStroke(1.dp, HubAccentCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = bannerMensaje,
                    color = HubTextPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        when (tabSeleccionada) {
            // MÓDULO 1: CONTROL REMOTO Y ESTADO DEL HUB
            0 -> {
                HubDarkCard(
                    accentBorder = if (lockedGlobal) HubAccentRed.copy(alpha = 0.6f) else HubBorderSubtle
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lockedGlobal) "ESTADO: BLOQUEADO (STOP)" else "ESTADO: OPERATIVO",
                                color = if (lockedGlobal) HubAccentRed else HubAccentGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Detiene o habilita al instante todos los clientes remotos",
                                color = HubTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = lockedGlobal,
                            onCheckedChange = { lockedGlobal = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = HubAccentRed,
                                uncheckedTrackColor = HubSurfaceElevated
                            )
                        )
                    }

                    HorizontalDivider(color = HubBorderSubtle)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Forzar actualizacion desde ${config.scriptFolder}",
                                color = HubTextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Obliga a recargar la ultima version del script",
                                color = HubTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = forceUpdate,
                            onCheckedChange = { forceUpdate = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = minVersion,
                            onValueChange = { minVersion = it.trim() },
                            label = { Text("Version minima") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = controlFileName,
                            onValueChange = { controlFileName = it.trim().ifEmpty { "control.json" } },
                            label = { Text("Archivo control") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1.2f)
                        )
                    }

                    OutlinedTextField(
                        value = statusMessage,
                        onValueChange = { statusMessage = it },
                        label = { Text("Mensaje remoto visible en el Hub") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = revokedIds,
                        onValueChange = { revokedIds = it },
                        label = { Text("IDs bloqueados puntualmente (coma)") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !cargando,
                        onClick = {
                            val cfg = sincronizarConfigLocal()
                            focusManager.clearFocus()
                            cargando = true
                            bannerMensaje = "Publicando ${cfg.controlFileName} en GitHub..."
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
                                bannerMensaje = res
                                Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HubAccentCyan,
                            contentColor = Color(0xFF04131A)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Sync, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (cargando) "Publicando..." else "Aplicar y publicar control.json",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // MÓDULO 2: GESTIÓN DE CONTRASEÑAS + COMBO LOADSTRING LISTO PARA COMPARTIR
            1 -> {
                HubDarkCard {
                    Text(
                        text = "Contraseña Personalizada o Aleatoria",
                        color = HubTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Escribe cualquier clave manual (ej. Japón505) o genera una aleatoria. Cada cliente inicia su reloj individual de ${durationHoursText.ifEmpty { "24" }}h.",
                        color = HubTextSecondary,
                        fontSize = 12.sp
                    )

                    OutlinedTextField(
                        value = publicPassword,
                        onValueChange = { publicPassword = it },
                        leadingIcon = { Icon(Icons.Rounded.VpnKey, contentDescription = null, tint = HubAccentCyan) },
                        label = { Text("Contraseña personalizada (ej. Japón505)") },
                        placeholder = { Text("Escribe tu clave exacta aquí") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val nuevaClave = "RODSER-${(1000..9999).random()}"
                                publicPassword = nuevaClave
                                sincronizarConfigLocal()
                                bannerMensaje = "Clave aleatoria generada: $nuevaClave (pulsa Guardar en GitHub para publicarla)"
                            },
                            border = BorderStroke(1.dp, HubAccentPurple),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HubAccentPurple),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generar aleatoria", fontSize = 12.sp)
                        }

                        OutlinedTextField(
                            value = durationHoursText,
                            onValueChange = { durationHoursText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Horas (ej. 24)") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(0.9f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Invalidar sesiones previas al cambiar clave",
                            color = HubTextSecondary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = rotateInvalidatesOld,
                            onCheckedChange = { rotateInvalidatesOld = it }
                        )
                    }

                    OutlinedTextField(
                        value = adminPassword,
                        onValueChange = { adminPassword = it },
                        leadingIcon = {
                            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = HubAccentPurple)
                        },
                        label = { Text("Contraseña privada Administrador (invisible)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !cargando,
                        onClick = {
                            if (publicPassword.trim().isEmpty()) {
                                bannerMensaje = "Escribe una contraseña personalizada antes de guardar."
                                return@Button
                            }
                            val cfg = sincronizarConfigLocal()
                            focusManager.clearFocus()
                            cargando = true
                            scope.launch {
                                val res = subirArchivoEnCarpetaGitHub(
                                    owner = cfg.githubOwner,
                                    repo = cfg.githubRepo,
                                    branch = cfg.githubBranch,
                                    carpeta = cfg.scriptFolder,
                                    nombreArchivo = cfg.controlFileName,
                                    contenido = construirControlJson(cfg),
                                    mensaje = "Actualizar contraseña (${cfg.publicPassword}) en RODSER-HUB",
                                    token = cfg.githubToken
                                )
                                cargando = false
                                bannerMensaje = res
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HubAccentPurple,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar clave en GitHub", fontWeight = FontWeight.Bold)
                    }
                }

                val cfgPreview = config.copy(
                    publicPassword = publicPassword.trim().ifEmpty { "RODSER-24H" },
                    durationHours = durationHoursText.trim().toIntOrNull()?.coerceIn(1, 720) ?: 24
                )
                val comandoLoadstringActual = construirComandoLoadstring(cfgPreview, nombreScript)
                val paqueteCompletoActual = construirPaqueteCompartir(cfgPreview, nombreScript)

                HubDarkCard(accentBorder = HubAccentCyan.copy(alpha = 0.55f)) {
                    Text(
                        text = "Combo Listo para Compartir",
                        color = HubAccentCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Incluye el comando loadstring directo de GitHub + la contraseña activa para enviarlo de un solo toque.",
                        color = HubTextSecondary,
                        fontSize = 12.sp
                    )

                    OutlinedTextField(
                        value = nombreScript,
                        onValueChange = { nombreScript = it },
                        leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, tint = HubAccentCyan) },
                        label = { Text("Archivo .lua en ${config.scriptFolder}") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HubBgDeep,
                        border = BorderStroke(1.dp, HubBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Contraseña activa: ${cfgPreview.publicPassword}",
                                color = HubAccentGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = comandoLoadstringActual,
                                color = HubTextPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                sincronizarConfigLocal()
                                copiarAlPortapapeles(context, "Comando loadstring", comandoLoadstringActual)
                            },
                            border = BorderStroke(1.dp, HubAccentCyan),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = HubAccentCyan),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Solo Script", fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                sincronizarConfigLocal()
                                copiarAlPortapapeles(context, "Combo completo", paqueteCompletoActual)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HubAccentCyan,
                                contentColor = Color(0xFF04131A)
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Copiar Combo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            sincronizarConfigLocal()
                            compartirTextoExterno(context, paqueteCompletoActual)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HubAccentGreen,
                            contentColor = Color(0xFF03140D)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Compartir Script + Contraseña", fontWeight = FontWeight.Bold)
                    }
                }

                HubDarkCard {
                    Text(
                        text = "Probar acceso de cliente o admin",
                        color = HubTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    OutlinedTextField(
                        value = idSesionPrueba,
                        onValueChange = { idSesionPrueba = it.trim() },
                        label = { Text("ID de sesion / dispositivo") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = clavePruebaAcceso,
                        onValueChange = { clavePruebaAcceso = it },
                        label = { Text("Contraseña a probar") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        enabled = !cargando,
                        onClick = {
                            val cfg = sincronizarConfigLocal()
                            focusManager.clearFocus()
                            val clave = clavePruebaAcceso.trim()
                            if (clave.isEmpty()) {
                                resultadoValidacion = "Escribe una contraseña."
                                return@OutlinedButton
                            }
                            if (clave == cfg.adminPassword.trim()) {
                                resultadoValidacion = "Acceso Administrador verificado (no suma como cliente)."
                                return@OutlinedButton
                            }
                            if (clave != cfg.publicPassword.trim()) {
                                resultadoValidacion = "Contraseña publica incorrecta."
                                return@OutlinedButton
                            }
                            val sid = idSesionPrueba.trim().ifEmpty { "cliente_${System.currentTimeMillis()}" }
                            cargando = true
                            scope.launch {
                                val res = registrarYConsultarSesion24h(cfg, sid, enviarHeartbeat = true)
                                resumenMonitoreo = cargarResumenMonitoreoGitHub(cfg)
                                cargando = false
                                resultadoValidacion = res
                            }
                        },
                        border = BorderStroke(1.dp, HubAccentCyan),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = HubAccentCyan),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Validar y registrar ciclo")
                    }
                    if (resultadoValidacion.isNotEmpty()) {
                        Text(text = resultadoValidacion, color = HubTextPrimary, fontSize = 12.sp)
                    }
                }
            }


            // MÓDULO 3: MONITOREO DE SESIONES Y VENTANA DE USO RELAJADA
            2 -> {
                HubDarkCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Actividad y Sesiones",
                            color = HubTextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        IconButton(
                            enabled = !cargando,
                            onClick = {
                                val cfg = sincronizarConfigLocal()
                                cargando = true
                                scope.launch {
                                    resumenMonitoreo = cargarResumenMonitoreoGitHub(cfg)
                                    cargando = false
                                    bannerMensaje = "Monitoreo actualizado desde GitHub"
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refrescar", tint = HubAccentCyan)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = onlineWindowSecText,
                            onValueChange = { onlineWindowSecText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Ventana en uso (seg)") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heartbeatIntervalSecText,
                            onValueChange = { heartbeatIntervalSecText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Intervalo latido (seg)") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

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

                    val filtradas = remember(resumenMonitoreo.sesiones, filtroMonitoreo) {
                        when (filtroMonitoreo) {
                            "ACTIVOS" -> resumenMonitoreo.sesiones.filter { !it.expired && !it.revoked }
                            "VENCIDOS" -> resumenMonitoreo.sesiones.filter { it.expired }
                            "SIMULTANEOS" -> resumenMonitoreo.sesiones.filter { it.onlineNow && !it.expired && !it.revoked }
                            else -> resumenMonitoreo.sesiones
                        }
                    }

                    if (filtradas.isEmpty()) {
                        Text(
                            text = "No hay sesiones registradas en este filtro.",
                            color = HubTextSecondary,
                            fontSize = 12.sp
                        )
                    } else {
                        filtradas.take(20).forEach { s ->
                            val colorEstado = when {
                                s.revoked -> HubAccentRed
                                s.expired -> HubAccentAmber
                                s.onlineNow -> HubAccentGreen
                                else -> HubAccentCyan
                            }
                            val textoEstado = when {
                                s.revoked -> "Bloqueado"
                                s.expired -> "Vencido"
                                s.onlineNow -> "En uso • ${s.remainingFormatted}"
                                else -> "Vigente • ${s.remainingFormatted}"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = HubSurfaceElevated,
                                border = BorderStroke(1.dp, HubBorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = s.sessionId,
                                        color = HubTextPrimary,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = textoEstado,
                                        color = colorEstado,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // MÓDULO 4: GESTOR Y SUBIDA DE SCRIPTS LUA EN SCRIPT/GLOBAL
            3 -> {
                HubDarkCard {
                    Text(
                        text = "Publicar Script en ${config.scriptFolder}",
                        color = HubTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

                    OutlinedTextField(
                        value = nombreScript,
                        onValueChange = { nombreScript = it },
                        leadingIcon = { Icon(Icons.Rounded.ListAlt, contentDescription = null, tint = HubAccentCyan) },
                        label = { Text("Archivo (ej. Duels.lua)") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = mensajeCommit,
                        onValueChange = { mensajeCommit = it },
                        label = { Text("Mensaje de commit") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = codigoScript,
                        onValueChange = { codigoScript = it },
                        label = { Text("Codigo Lua") },
                        minLines = 8,
                        textStyle = LocalTextStyle.current.copy(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !cargando,
                        onClick = {
                            val cfg = sincronizarConfigLocal()
                            focusManager.clearFocus()
                            cargando = true
                            bannerMensaje = "Subiendo ${nombreScript.trim()} a ${cfg.scriptFolder}..."
                            scope.launch {
                                val res = subirScriptAGitHub(
                                    owner = cfg.githubOwner,
                                    repo = cfg.githubRepo,
                                    branch = cfg.githubBranch,
                                    carpeta = cfg.scriptFolder,
                                    nombreArchivo = nombreScript.trim(),
                                    contenidoLua = codigoScript,
                                    mensaje = mensajeCommit.trim().ifEmpty { "Actualizar script" },
                                    token = cfg.githubToken
                                )
                                cargando = false
                                bannerMensaje = res
                                Toast.makeText(context, res, Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HubAccentCyan,
                            contentColor = Color(0xFF04131A)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (cargando) "Subiendo script..." else "Subir / Actualizar en GitHub",
                            fontWeight = FontWeight.Bold
                        )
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
