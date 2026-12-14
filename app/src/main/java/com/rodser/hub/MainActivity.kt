package com.rodser.hub

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Colores inspirados en el panel oscuro RODSER HUB
val BgDark = Color(0xFF0B101B)
val CardDark = Color(0xFF131B2E)
val CardDarkAlt = Color(0xFF182238)
val BorderSubtle = Color(0xFF26334D)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val AccentGreen = Color(0xFF10B981)
val AccentAmber = Color(0xFFF59E0B)
val AccentRed = Color(0xFFEF4444)
val AccentBlue = Color(0xFF3B82F6)
val AccentCyan = Color(0xFF06B6D4)

data class KeyItem(
    val code: String,
    val badge: String,
    val badgeColor: Color,
    val dates: String,
    val clients: String,
    val active: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = AccentBlue,
                    background = BgDark,
                    surface = CardDark,
                    onBackground = TextPrimary,
                    onSurface = TextPrimary
                )
            ) {
                RodserHubScreen()
            }
        }
    }
}

@Composable
fun RodserHubScreen() {
    var selectedTab by remember { mutableIntStateOf(0) }
    var scriptStatus by remember { mutableStateOf("EN EJECUCIÓN") }
    var activeKeys by remember { mutableStateOf("142 / 250") }
    var usersToday by remember { mutableIntStateOf(384) }
    var selectedFile by remember { mutableStateOf("MenuHabilidades.lua • v2.4.1") }
    var statusBanner by remember { mutableStateOf("Panel listo — conecta tu endpoint/Supabase") }

    val keys = remember {
        mutableStateListOf(
            KeyItem("RODSER-NUEVA-24H", "ACTIVA (24h)", AccentGreen, "Inició: 14/12 08:30 • Vence: 15/12 08:30", "Clientes conectados: 87", true),
            KeyItem("RODSER-VIP-SEMANAL", "ACTIVA (7 días)", AccentCyan, "Inició: 12/12 12:00 • Vence: 19/12 12:00", "Clientes conectados: 54", true),
            KeyItem("RODSER-TEMP-TEST", "EXPIRADA", AccentRed, "Inició: 10/12 09:00 • Vence: 11/12 09:00", "Clientes conectados: 0", false)
        )
    }

    val navItems = listOf(
        Triple("Inicio", Icons.Filled.Home, Icons.Outlined.Home),
        Triple("Claves", Icons.Filled.Key, Icons.Outlined.Key),
        Triple("Script", Icons.Filled.Description, Icons.Outlined.Description),
        Triple("Logs", Icons.Filled.FormatListBulleted, Icons.Outlined.FormatListBulleted),
        Triple("Ajustes", Icons.Filled.Settings, Icons.Outlined.Settings)
    )

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(
                containerColor = CardDark,
                tonalElevation = 0.dp
            ) {
                navItems.forEachIndexed { index, item ->
                    val isSelected = selectedTab == index
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) item.second else item.third,
                                contentDescription = item.first
                            )
                        },
                        label = { Text(item.first, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AccentCyan,
                            selectedTextColor = AccentCyan,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Encabezado superior
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "RODSER HUB",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                    Text(
                        text = "Panel de Control Android",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF064E3B))
                            .border(1.dp, AccentGreen.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(AccentGreen)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "ONLINE • API v2.4 • Servidor Activo",
                            color = Color(0xFFA7F3D0),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Admin: Rodser",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // 3 tarjetas de métricas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    modifier = Modifier.weight(1f),
                    title = "Claves Activas",
                    icon = Icons.Filled.Key,
                    value = activeKeys,
                    valueColor = TextPrimary
                )
                MetricCard(
                    modifier = Modifier.weight(1f),
                    title = "Usuarios Hoy:",
                    icon = null,
                    value = usersToday.toString(),
                    valueColor = TextPrimary
                )
                MetricCard(
                    modifier = Modifier.weight(1f),
                    title = "Estado:",
                    icon = null,
                    value = if (scriptStatus == "EN EJECUCIÓN") "ACTIVO (v2.4.1)" else scriptStatus,
                    valueColor = if (scriptStatus == "EN EJECUCIÓN") AccentGreen else AccentRed,
                    isPill = true
                )
            }

            // Kill Switch
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardDark)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = AccentRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "BOTÓN DE APAGADO (KILL SWITCH)",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "ESTADO: ",
                        color = TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = scriptStatus,
                        color = if (scriptStatus == "EN EJECUCIÓN") AccentGreen else AccentRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = " (Script Activo)",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Button(
                    onClick = {
                        scriptStatus = "PAUSADO"
                        statusBanner = "Ejecución pausada desde el panel"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentAmber)
                ) {
                    Icon(Icons.Filled.Pause, contentDescription = null, tint = Color(0xFF111827))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PAUSAR EJECUCIÓN",
                        color = Color(0xFF111827),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Button(
                    onClick = {
                        scriptStatus = "DETENIDO"
                        statusBanner = "Kill switch activado: script apagado"
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentRed)
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "DETENER SCRIPT (APAGAR PARA TODOS)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                Text(
                    text = "Apaga el script inmediatamente para todos los usuarios conectados.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            // Configuración y Código
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardDark)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Configuración y Código (MenuHabilidades.lua)",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CardDarkAlt)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Archivo: $selectedFile",
                        color = TextPrimary,
                        fontSize = 12.sp
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { statusBanner = "Buscando actualización de $selectedFile..." },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Actualizar Script", fontSize = 11.sp, color = TextPrimary, maxLines = 1)
                    }
                    Button(
                        onClick = {
                            scriptStatus = "EN EJECUCIÓN"
                            statusBanner = "Cambios publicados"
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGreen)
                    ) {
                        Text("Publicar Cambios", fontSize = 11.sp, color = Color(0xFF052E16), fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { statusBanner = "Versión anterior restaurada" },
                        modifier = Modifier.weight(0.8f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Revertir", fontSize = 11.sp, color = TextPrimary, maxLines = 1)
                    }
                }

                Text(
                    text = "Última actualización: Hace 10 min • 1,248 líneas • $statusBanner",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            // Contraseñas y Temporizadores
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardDark)
                    .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = AccentAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Contraseñas y Temporizadores",
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Button(
                        onClick = {
                            usersToday += 1
                            statusBanner = "Nueva clave 24h generada"
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentBlue),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("+ Nueva Clave", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                keys.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CardDarkAlt)
                            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.code,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(item.badgeColor.copy(alpha = 0.2f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = item.badge,
                                    color = item.badgeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(text = item.dates, color = TextSecondary, fontSize = 11.sp)
                        Text(text = item.clients, color = TextSecondary, fontSize = 11.sp)

                        if (item.active) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { statusBanner = "Clave ${item.code} revocada" },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text("Revocar", fontSize = 11.sp, color = AccentRed)
                                }
                                OutlinedButton(
                                    onClick = { statusBanner = "Clave ${item.code} extendida +24h" },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text("Extender", fontSize = 11.sp, color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = { statusBanner = "Log abierto para ${item.code}" },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text("Log", fontSize = 11.sp, color = AccentCyan)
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
fun MetricCard(
    modifier: Modifier = Modifier,
    title: String,
    icon: ImageVector?,
    value: String,
    valueColor: Color,
    isPill: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardDark)
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AccentAmber,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = title,
                color = TextSecondary,
                fontSize = 11.sp,
                maxLines = 1
            )
        }

        if (isPill) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(valueColor.copy(alpha = 0.18f))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = value,
                    color = valueColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        } else {
            Text(
                text = value,
                color = valueColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
