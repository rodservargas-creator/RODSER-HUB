package com.rodserhub.panel

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PanelConfig(
    val adminEmail: String = "",
    val supabaseUrl: String = "",
    val supabaseAnonKey: String = "",
    val giteaBaseUrl: String = "",
    val giteaRepoOwner: String = "",
    val giteaRepoName: String = "",
    val giteaToken: String = "",
    val scriptFilePath: String = "MenuHabilidades.lua",
    val giteaBranch: String = "main"
)

data class KeyEntry(
    val id: String,
    val code: String,
    val active: Boolean
)

data class LogEntry(
    val time: String,
    val message: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RodserHubApp()
        }
    }
}

private fun nowTime(): String {
    return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RodserHubApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rodser_hub_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var config by remember {
        mutableStateOf(
            PanelConfig(
                adminEmail = prefs.getString("adminEmail", "") ?: "",
                supabaseUrl = prefs.getString("supabaseUrl", "") ?: "",
                supabaseAnonKey = prefs.getString("supabaseAnonKey", "") ?: "",
                giteaBaseUrl = prefs.getString("giteaBaseUrl", "") ?: "",
                giteaRepoOwner = prefs.getString("giteaRepoOwner", "") ?: "",
                giteaRepoName = prefs.getString("giteaRepoName", "") ?: "",
                giteaToken = prefs.getString("giteaToken", "") ?: "",
                scriptFilePath = prefs.getString("scriptFilePath", "MenuHabilidades.lua") ?: "MenuHabilidades.lua",
                giteaBranch = prefs.getString("giteaBranch", "main") ?: "main"
            )
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var isAuthenticated by remember { mutableStateOf(prefs.getBoolean("isAuthenticated", false)) }
    var loginInput by remember { mutableStateOf(prefs.getString("adminEmail", "") ?: "") }
    var passwordInput by remember { mutableStateOf("") }

    var scriptState by remember { mutableStateOf(prefs.getString("scriptState", "DETENIDO") ?: "DETENIDO") }
    var serverOnline by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Sin configurar") }
    var keysList by remember {
        mutableStateOf(
            loadKeysFromPrefs(prefs.getString("keysJson", "[]") ?: "[]")
        )
    }
    var newKeyInput by remember { mutableStateOf("") }
    var scriptContent by remember { mutableStateOf(prefs.getString("scriptContent", "") ?: "") }
    var logs by remember {
        mutableStateOf(
            listOf(LogEntry(nowTime(), "Panel inicializado en estado limpio."))
        )
    }

    fun appendLog(msg: String) {
        logs = listOf(LogEntry(nowTime(), msg)) + logs
    }

    fun saveConfig(updated: PanelConfig) {
        config = updated
        prefs.edit()
            .putString("adminEmail", updated.adminEmail)
            .putString("supabaseUrl", updated.supabaseUrl)
            .putString("supabaseAnonKey", updated.supabaseAnonKey)
            .putString("giteaBaseUrl", updated.giteaBaseUrl)
            .putString("giteaRepoOwner", updated.giteaRepoOwner)
            .putString("giteaRepoName", updated.giteaRepoName)
            .putString("giteaToken", updated.giteaToken)
            .putString("scriptFilePath", updated.scriptFilePath)
            .putString("giteaBranch", updated.giteaBranch)
            .apply()
        appendLog("Configuración guardada localmente.")
    }

    fun persistKeys(list: List<KeyEntry>) {
        keysList = list
        val arr = JSONArray()
        list.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("code", item.code)
            obj.put("active", item.active)
            arr.put(obj)
        }
        prefs.edit().putString("keysJson", arr.toString()).apply()
    }

    fun setRemoteState(newState: String) {
        scriptState = newState
        prefs.edit().putString("scriptState", newState).apply()
        appendLog("Estado local cambiado a: $newState")

        if (config.supabaseUrl.isBlank() || config.supabaseAnonKey.isBlank()) {
            statusMessage = "Guardado local (falta Supabase en Ajustes)"
            return
        }

        scope.launch {
            val result = withContext(Dispatchers.IO) {
                sendSupabaseState(config.supabaseUrl.trimEnd('/'), config.supabaseAnonKey.trim(), newState)
            }
            if (result.first) {
                serverOnline = true
                statusMessage = "Sincronizado con Supabase ($newState)"
                appendLog("Supabase actualizado: $newState")
            } else {
                serverOnline = false
                statusMessage = "Error Supabase: ${result.second}"
                appendLog("Error al enviar estado a Supabase: ${result.second}")
            }
        }
    }

    fun fetchScriptFromGitea() {
        if (config.giteaBaseUrl.isBlank() || config.giteaRepoOwner.isBlank() || config.giteaRepoName.isBlank()) {
            appendLog("Completa los datos de Gitea en Ajustes para descargar el archivo.")
            statusMessage = "Falta configurar Gitea"
            return
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                readGiteaFile(
                    baseUrl = config.giteaBaseUrl.trimEnd('/'),
                    owner = config.giteaRepoOwner.trim(),
                    repo = config.giteaRepoName.trim(),
                    filePath = config.scriptFilePath.trim().trimStart('/'),
                    branch = config.giteaBranch.trim().ifBlank { "main" },
                    token = config.giteaToken.trim()
                )
            }
            if (result.first != null) {
                scriptContent = result.first!!
                prefs.edit().putString("scriptContent", scriptContent).apply()
                serverOnline = true
                statusMessage = "Archivo cargado desde Gitea"
                appendLog("Archivo ${config.scriptFilePath} descargado desde Gitea.")
            } else {
                serverOnline = false
                statusMessage = "Error Gitea: ${result.second}"
                appendLog("Error leyendo Gitea: ${result.second}")
            }
        }
    }

    fun pushScriptToGitea() {
        prefs.edit().putString("scriptContent", scriptContent).apply()
        if (config.giteaBaseUrl.isBlank() || config.giteaRepoOwner.isBlank() || config.giteaRepoName.isBlank() || config.giteaToken.isBlank()) {
            appendLog("Script guardado localmente. Configura Gitea y token en Ajustes para publicar.")
            statusMessage = "Guardado local (falta Gitea/Token)"
            return
        }
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                writeGiteaFile(
                    baseUrl = config.giteaBaseUrl.trimEnd('/'),
                    owner = config.giteaRepoOwner.trim(),
                    repo = config.giteaRepoName.trim(),
                    filePath = config.scriptFilePath.trim().trimStart('/'),
                    branch = config.giteaBranch.trim().ifBlank { "main" },
                    token = config.giteaToken.trim(),
                    content = scriptContent
                )
            }
            if (result.first) {
                serverOnline = true
                statusMessage = "Publicado en Gitea"
                appendLog("Publicado ${config.scriptFilePath} en Gitea.")
            } else {
                serverOnline = false
                statusMessage = "Error al publicar: ${result.second}"
                appendLog("Error al publicar en Gitea: ${result.second}")
            }
        }
    }

    val darkBg = Color(0xFF0B0F17)
    val cardBg = Color(0xFF131A26)
    val accentBlue = Color(0xFF2563EB)
    val textPrimary = Color(0xFFF8FAFC)
    val textMuted = Color(0xFF94A3B8)

    Scaffold(
        containerColor = darkBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("RODSER HUB", color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(statusMessage, color = textMuted, fontSize = 12.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cardBg)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = cardBg) {
                val tabs = listOf(
                    Triple(0, "Inicio", Icons.Default.Home),
                    Triple(1, "Claves", Icons.Default.Key),
                    Triple(2, "Script", Icons.Default.Code),
                    Triple(3, "Logs", Icons.Default.ListAlt),
                    Triple(4, "Ajustes", Icons.Default.Settings)
                )
                tabs.forEach { (index, label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(14.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ESTADO DEL SISTEMA", color = textMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Conexión: ${if (serverOnline) "CONECTADO" else "NO CONECTADO"}",
                                    color = if (serverOnline) Color(0xFF22C55E) else Color(0xFFF59E0B),
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Estado actual: $scriptState", color = textPrimary, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "Claves registradas: ${keysList.count { it.active }} activas / ${keysList.size} total",
                                    color = textMuted
                                )
                                if (!isAuthenticated) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("Sesión no iniciada. Configura o inicia sesión.", color = Color(0xFFF59E0B), fontSize = 13.sp)
                                    Button(
                                        onClick = { selectedTab = 4 },
                                        colors = ButtonDefaults.buttonColors(containerColor = accentBlue)
                                    ) {
                                        Text("Ir a Ajustes / Acceso")
                                    }
                                }
                            }
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("CONTROL REMOTO DE ESTADO", color = textPrimary, fontWeight = FontWeight.Bold)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = { setRemoteState("ACTIVO") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Activar")
                                    }
                                    Button(
                                        onClick = { setRemoteState("PAUSADO") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Pausar")
                                    }
                                }
                                Button(
                                    onClick = { setRemoteState("DETENIDO") },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Detener (Kill Switch)")
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = cardBg),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("GESTIÓN DE CLAVES", color = textPrimary, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = newKeyInput,
                                    onValueChange = { newKeyInput = it },
                                    label = { Text("Nueva clave") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        val clean = newKeyInput.trim()
                                        if (clean.isNotEmpty()) {
                                            val updated = keysList + KeyEntry(
                                                id = System.currentTimeMillis().toString(),
                                                code = clean,
                                                active = true
                                            )
                                            persistKeys(updated)
                                            appendLog("Clave agregada: $clean")
                                            newKeyInput = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accentBlue),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Agregar clave")
                                }
                            }
                        }

                        if (keysList.isEmpty()) {
                            Text("No hay claves registradas todavía.", color = textMuted)
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(keysList, key = { it.id }) { item ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = cardBg),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(item.code, color = textPrimary, fontWeight = FontWeight.SemiBold)
                                                Text(
                                                    if (item.active) "Activa" else "Inactiva",
                                                    color = if (item.active) Color(0xFF22C55E) else textMuted,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                TextButton(onClick = {
                                                    val next = keysList.map {
                                                        if (it.id == item.id) it.copy(active = !it.active) else it
                                                    }
                                                    persistKeys(next)
                                                    appendLog("Estado cambiado para clave ${item.code}")
                                                }) {
                                                    Text(if (item.active) "Desactivar" else "Activar")
                                                }
                                                TextButton(onClick = {
                                                    val next = keysList.filterNot { it.id == item.id }
                                                    persistKeys(next)
                                                    appendLog("Clave eliminada: ${item.code}")
                                                }) {
                                                    Text("Borrar", color = Color(0xFFEF4444))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        Text("ARCHIVO: ${config.scriptFilePath}", color = textPrimary, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { fetchScriptFromGitea() },
                                colors = ButtonDefaults.buttonColors(containerColor = accentBlue),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cargar Gitea")
                            }
                            Button(
                                onClick = { pushScriptToGitea() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Publicar Gitea")
                            }
                        }
                        OutlinedTextField(
                            value = scriptContent,
                            onValueChange = { scriptContent = it },
                            label = { Text("Contenido del script") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                    }
                }

                3 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("REGISTRO DE EVENTOS", color = textPrimary, fontWeight = FontWeight.Bold)
                            TextButton(onClick = {
                                logs = listOf(LogEntry(nowTime(), "Logs limpiados."))
                            }) {
                                Text("Limpiar")
                            }
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(logs) { entry ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = cardBg),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(entry.time, color = textMuted, fontSize = 11.sp)
                                        Text(entry.message, color = textPrimary, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = cardBg),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("ACCESO DE ADMINISTRADOR", color = textPrimary, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = loginInput,
                                        onValueChange = { loginInput = it },
                                        label = { Text("Usuario o correo") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = passwordInput,
                                        onValueChange = { passwordInput = it },
                                        label = { Text("Contraseña o PIN") },
                                        singleLine = true,
                                        visualTransformation = PasswordVisualTransformation(),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                if (loginInput.isNotBlank() && passwordInput.isNotBlank()) {
                                                    isAuthenticated = true
                                                    prefs.edit()
                                                        .putBoolean("isAuthenticated", true)
                                                        .putString("adminEmail", loginInput.trim())
                                                        .apply()
                                                    config = config.copy(adminEmail = loginInput.trim())
                                                    passwordInput = ""
                                                    appendLog("Sesión iniciada para ${loginInput.trim()}")
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = accentBlue)
                                        ) {
                                            Text(if (isAuthenticated) "Actualizar sesión" else "Iniciar sesión")
                                        }
                                        if (isAuthenticated) {
                                            OutlinedButton(onClick = {
                                                isAuthenticated = false
                                                prefs.edit().putBoolean("isAuthenticated", false).apply()
                                                appendLog("Sesión cerrada.")
                                            }) {
                                                Text("Cerrar sesión")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            var sbUrl by remember { mutableStateOf(config.supabaseUrl) }
                            var sbKey by remember { mutableStateOf(config.supabaseAnonKey) }
                            var gtUrl by remember { mutableStateOf(config.giteaBaseUrl) }
                            var gtOwner by remember { mutableStateOf(config.giteaRepoOwner) }
                            var gtRepo by remember { mutableStateOf(config.giteaRepoName) }
                            var gtToken by remember { mutableStateOf(config.giteaToken) }
                            var gtPath by remember { mutableStateOf(config.scriptFilePath) }
                            var gtBranch by remember { mutableStateOf(config.giteaBranch) }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = cardBg),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("SERVIDOR SUPABASE & GITEA", color = textPrimary, fontWeight = FontWeight.Bold)
                                    OutlinedTextField(
                                        value = sbUrl,
                                        onValueChange = { sbUrl = it },
                                        label = { Text("Supabase URL") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = sbKey,
                                        onValueChange = { sbKey = it },
                                        label = { Text("Supabase Anon Key") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = gtUrl,
                                        onValueChange = { gtUrl = it },
                                        label = { Text("Gitea URL base (ej. https://gitea.ejemplo.com)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = gtOwner,
                                        onValueChange = { gtOwner = it },
                                        label = { Text("Gitea Usuario / Organización") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = gtRepo,
                                        onValueChange = { gtRepo = it },
                                        label = { Text("Gitea Repositorio") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = gtToken,
                                        onValueChange = { gtToken = it },
                                        label = { Text("Gitea Access Token") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = gtPath,
                                        onValueChange = { gtPath = it },
                                        label = { Text("Ruta archivo script en repo") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = gtBranch,
                                        onValueChange = { gtBranch = it },
                                        label = { Text("Rama Gitea (ej. main)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            saveConfig(
                                                PanelConfig(
                                                    adminEmail = config.adminEmail,
                                                    supabaseUrl = sbUrl.trim(),
                                                    supabaseAnonKey = sbKey.trim(),
                                                    giteaBaseUrl = gtUrl.trim(),
                                                    giteaRepoOwner = gtOwner.trim(),
                                                    giteaRepoName = gtRepo.trim(),
                                                    giteaToken = gtToken.trim(),
                                                    scriptFilePath = gtPath.trim().ifBlank { "MenuHabilidades.lua" },
                                                    giteaBranch = gtBranch.trim().ifBlank { "main" }
                                                )
                                            )
                                            statusMessage = "Configuración guardada"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Guardar configuración")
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

private fun loadKeysFromPrefs(jsonStr: String): List<KeyEntry> {
    return try {
        val arr = JSONArray(jsonStr)
        val out = mutableListOf<KeyEntry>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            out.add(
                KeyEntry(
                    id = obj.optString("id", i.toString()),
                    code = obj.optString("code", ""),
                    active = obj.optBoolean("active", true)
                )
            )
        }
        out
    } catch (_: Exception) {
        emptyList()
    }
}

private fun sendSupabaseState(baseUrl: String, apiKey: String, state: String): Pair<Boolean, String> {
    return try {
        val endpoint = URL("$baseUrl/rest/v1/panel_state?id=eq.1")
        val conn = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "PATCH"
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("apikey", apiKey)
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Prefer", "return=minimal")
        }
        val body = JSONObject().put("script_state", state).toString()
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
        val code = conn.responseCode
        conn.disconnect()
        if (code in 200..299) Pair(true, "OK") else Pair(false, "HTTP $code")
    } catch (e: Exception) {
        Pair(false, e.message ?: "Error de red")
    }
}

private fun readGiteaFile(
    baseUrl: String,
    owner: String,
    repo: String,
    filePath: String,
    branch: String,
    token: String
): Pair<String?, String> {
    return try {
        val endpoint = URL("$baseUrl/api/v1/repos/$owner/$repo/raw/$filePath?ref=$branch")
        val conn = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            if (token.isNotEmpty()) {
                setRequestProperty("Authorization", "token $token")
            }
        }
        val code = conn.responseCode
        val text = if (code in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else {
            null
        }
        conn.disconnect()
        if (text != null) Pair(text, "OK") else Pair(null, "HTTP $code")
    } catch (e: Exception) {
        Pair(null, e.message ?: "Error de red")
    }
}

private fun writeGiteaFile(
    baseUrl: String,
    owner: String,
    repo: String,
    filePath: String,
    branch: String,
    token: String,
    content: String
): Pair<Boolean, String> {
    return try {
        var sha: String? = null
        val getUrl = URL("$baseUrl/api/v1/repos/$owner/$repo/contents/$filePath?ref=$branch")
        val getConn = (getUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Authorization", "token $token")
        }
        if (getConn.responseCode in 200..299) {
            val bodyText = getConn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(bodyText)
            val foundSha = json.optString("sha", "")
            if (foundSha.isNotEmpty()) sha = foundSha
        }
        getConn.disconnect()

        val encoded = android.util.Base64.encodeToString(content.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP)
        val payload = JSONObject().apply {
            put("message", "Actualizar $filePath desde RODSER HUB")
            put("content", encoded)
            put("branch", branch)
            if (sha != null) put("sha", sha)
        }

        val putUrl = URL("$baseUrl/api/v1/repos/$owner/$repo/contents/$filePath")
        val method = if (sha != null) "PUT" else "POST"
        val writeConn = (putUrl.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 8000
            readTimeout = 8000
            doOutput = true
            setRequestProperty("Authorization", "token $token")
            setRequestProperty("Content-Type", "application/json")
        }
        OutputStreamWriter(writeConn.outputStream, Charsets.UTF_8).use { it.write(payload.toString()) }
        val writeCode = writeConn.responseCode
        writeConn.disconnect()
        if (writeCode in 200..299) Pair(true, "OK") else Pair(false, "HTTP $writeCode")
    } catch (e: Exception) {
        Pair(false, e.message ?: "Error de red")
    }
}
