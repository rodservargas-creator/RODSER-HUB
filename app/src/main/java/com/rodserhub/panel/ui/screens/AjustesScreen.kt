package com.rodserhub.panel.ui.screens

import android.content.Context
import android.util.Base64
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.ListAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private const val PREFS_NAME = "rodser_hub_github_prefs"
private const val KEY_OWNER = "github_owner"
private const val KEY_REPO = "github_repo"
private const val KEY_BRANCH = "github_branch"
private const val KEY_FOLDER = "script_folder"
private const val KEY_TOKEN = "github_token"

data class AjustesConfig(
    val githubOwner: String = "rodservargas-creator",
    val githubRepo: String = "RODSER-HUB",
    val githubBranch: String = "main",
    val scriptFolder: String = "script/global",
    val githubToken: String = ""
)

fun normalizarCarpeta(carpeta: String): String {
    val limpia = carpeta.trim().trim('/')
    return if (limpia.isEmpty()) "script/global" else limpia
}

fun construirRutaArchivo(carpeta: String, nombreArchivo: String): String {
    val base = normalizarCarpeta(carpeta)
    val limpio = nombreArchivo.trim().trim('/')
    val conExtension = if (limpio.endsWith(".lua", ignoreCase = true)) limpio else "$limpio.lua"
    return "$base/$conExtension"
}

fun cargarAjustesGuardados(context: Context): AjustesConfig {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return AjustesConfig(
        githubOwner = prefs.getString(KEY_OWNER, "rodservargas-creator") ?: "rodservargas-creator",
        githubRepo = prefs.getString(KEY_REPO, "RODSER-HUB") ?: "RODSER-HUB",
        githubBranch = prefs.getString(KEY_BRANCH, "main") ?: "main",
        scriptFolder = normalizarCarpeta(prefs.getString(KEY_FOLDER, "script/global") ?: "script/global"),
        githubToken = prefs.getString(KEY_TOKEN, "") ?: ""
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
        .apply()
}

@Composable
fun AjustesScreen(
    configInicial: AjustesConfig? = null,
    onGuardarConfig: (AjustesConfig) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    val baseConfig = remember { configInicial ?: cargarAjustesGuardados(context) }

    var owner by remember { mutableStateOf(baseConfig.githubOwner) }
    var repo by remember { mutableStateOf(baseConfig.githubRepo) }
    var branch by remember { mutableStateOf(baseConfig.githubBranch) }
    var folder by remember { mutableStateOf(baseConfig.scriptFolder) }
    var token by remember { mutableStateOf(baseConfig.githubToken) }

    var nombreScript by remember { mutableStateOf("Duels.lua") }
    var mensajeCommit by remember { mutableStateOf("Subir/actualizar script en script/global") }
    var codigoScript by remember {
        mutableStateOf("-- Script Lua para RODSER HUB\nprint(\"Cargado desde script/global\")\n")
    }
    var estadoTexto by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Ajustes de GitHub - RODSER HUB", style = MaterialTheme.typography.titleLarge)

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
                val nuevaConfig = AjustesConfig(
                    githubOwner = owner.trim().ifEmpty { "rodservargas-creator" },
                    githubRepo = repo.trim().ifEmpty { "RODSER-HUB" },
                    githubBranch = branch.trim().ifEmpty { "main" },
                    scriptFolder = normalizarCarpeta(folder),
                    githubToken = token.trim()
                )
                guardarAjustesEnDisco(context, nuevaConfig)
                onGuardarConfig(nuevaConfig)
                estadoTexto = "Ajustes guardados en el dispositivo."
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar ajustes")
        }

        HorizontalDivider()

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
                val configActual = AjustesConfig(
                    githubOwner = owner.trim().ifEmpty { "rodservargas-creator" },
                    githubRepo = repo.trim().ifEmpty { "RODSER-HUB" },
                    githubBranch = branch.trim().ifEmpty { "main" },
                    scriptFolder = normalizarCarpeta(folder),
                    githubToken = token.trim()
                )
                guardarAjustesEnDisco(context, configActual)
                onGuardarConfig(configActual)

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

private fun obtenerShaExistente(
    apiUrl: String,
    branch: String,
    token: String
): String? {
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
            JSONObject(body).optString("sha", null)?.takeIf { it.isNotBlank() }
        } else {
            null
        }
    } finally {
        conn.disconnect()
    }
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
): String = withContext(Dispatchers.IO) {
    if (owner.isBlank() || repo.isBlank() || token.isBlank() || nombreArchivo.isBlank()) {
        return@withContext "Faltan datos: revisa usuario, repositorio, token o nombre del script."
    }

    val ruta = construirRutaArchivo(carpeta, nombreArchivo)
    val apiUrl = "https://api.github.com/repos/$owner/$repo/contents/$ruta"

    val shaActual = obtenerShaExistente(apiUrl, branch, token)
    val base64Content = Base64.encodeToString(
        contenidoLua.toByteArray(Charsets.UTF_8),
        Base64.NO_WRAP
    )

    val payload = JSONObject().apply {
        put("message", mensaje)
        put("content", base64Content)
        put("branch", branch)
        if (shaActual != null) {
            put("sha", shaActual)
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

    try {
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
            val accion = if (shaActual == null) "creado" else "actualizado"
            "Listo: script $accion en $ruta (HTTP $code)."
        } else {
            val detalle = runCatching { JSONObject(respText).optString("message") }.getOrNull().orEmpty()
            "Error al subir ($code): ${detalle.ifBlank { respText.take(160) }}"
        }
    } catch (e: Exception) {
        "Error de red: ${e.message ?: "desconocido"}"
    } finally {
        conn.disconnect()
    }
}
