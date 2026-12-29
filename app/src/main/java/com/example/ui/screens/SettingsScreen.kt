package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import com.example.data.AppSettings
import com.example.data.BotProfileMemory
import com.example.notifications.TurnNotifier
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GoldBright
import com.example.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    settings: AppSettings,
    botMemory: BotProfileMemory = BotProfileMemory(),
    userName: String,
    userEmail: String,
    isGuest: Boolean,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDefaultTargetChange: (Int) -> Unit,
    onDefaultPlayersChange: (Int) -> Unit,
    onWithFlorChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSoundChange: (Boolean) -> Unit = {},
    onAmbienceChange: (Boolean) -> Unit = {},
    onTestSound: () -> Unit = {},
    onResetBotMemory: () -> Unit = {},
    goldBalance: Int = 120,
    passLevel: Int = 1,
    hasStoreReward: Boolean = false,
    isVip: Boolean = false,
    vipBonusReady: Boolean = false,
    onOpenStore: () -> Unit = {},
    onOpenVip: () -> Unit = {},
    onOpenRules: () -> Unit,
    onRequestGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotificationsChange(granted)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Ajustes", style = MaterialTheme.typography.headlineMedium)
            }

            // Account card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(
                                    if (isGuest) "Invitado Criollo" else userName.ifBlank { "Jugador Criollo" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (isGuest) "Datos guardados localmente" else userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (isGuest) {
                            androidx.compose.material3.Button(
                                onClick = onRequestGoogleSignIn,
                                modifier = Modifier.height(48.dp).testTag("settings_connect_google_button")
                            ) {
                                Text("Conectar")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.height(48.dp).testTag("sign_out_button")
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Salir")
                            }
                        }
                    }
                    if (isGuest) {
                        androidx.compose.material3.TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Text("Volver a la pantalla de inicio")
                        }
                    }
                }
            }

            // Appearance / Dark Mode
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Apariencia y modo oscuro", style = MaterialTheme.typography.titleMedium)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.fillMaxWidth().testTag("theme_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Default Rules
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Reglas predeterminadas", style = MaterialTheme.typography.titleMedium)
                        Text("Modalidad inicial", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.defaultPlayerCount == 2,
                                onClick = { onDefaultPlayersChange(2) },
                                label = { Text("2 jugadores") }
                            )
                            FilterChip(
                                selected = settings.defaultPlayerCount == 4,
                                onClick = { onDefaultPlayersChange(4) },
                                label = { Text("4 (parejas)") }
                            )
                        }
                        Text("Meta de piedras", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.defaultTargetScore == 24,
                                onClick = { onDefaultTargetChange(24) },
                                label = { Text("24 piedras") }
                            )
                            FilterChip(
                                selected = settings.defaultTargetScore == 12,
                                onClick = { onDefaultTargetChange(12) },
                                label = { Text("12 piedras") }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Jugar con Flor por defecto")
                            Switch(checked = settings.withFlor, onCheckedChange = onWithFlorChange)
                        }
                    }
                }
            }

            // Notifications & Haptics
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Avisos de turno", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Notificaciones en tiempo real cuando te toque jugar en línea.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.notificationsEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !TurnNotifier.hasPermission(context)) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onNotificationsChange(enable)
                                    }
                                },
                                modifier = Modifier.testTag("notifications_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Vibración al anotar", style = MaterialTheme.typography.titleSmall)
                            }
                            Switch(checked = settings.hapticsEnabled, onCheckedChange = onHapticsChange)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Efectos de sonido", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Cartas, piedras, cantos, señas y reacciones.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.soundEnabled,
                                onCheckedChange = onSoundChange,
                                modifier = Modifier.testTag("sound_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Ambiente sutil de mesa", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Murmullo suave de cantina criolla al entrar a la mesa.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = settings.ambienceEnabled,
                                onCheckedChange = onAmbienceChange,
                                modifier = Modifier.testTag("ambience_switch")
                            )
                        }
                        OutlinedButton(
                            onClick = onTestSound,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("test_sound_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Probar sonido")
                        }
                    }
                }
            }

            // Adaptive Bot Memory Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Psychology, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Memoria de los Bots Criollos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Perfil detectado: ${botMemory.styleLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Manos analizadas: ${botMemory.handsPlayed}", style = MaterialTheme.typography.bodySmall)
                            Text("Farol est.: ${(botMemory.trucoBluffRate * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                            Text("Cautela: ${(botMemory.cautionRate * 100).toInt()}%", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(
                            onClick = onResetBotMemory,
                            modifier = Modifier.height(48.dp).testTag("reset_bot_memory_button")
                        ) {
                            Text("Reiniciar memoria de bots")
                        }
                    }
                }
            }

            // Club VIP Criollo shortcut card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF3E2210)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenVip() }
                        .testTag("settings_vip_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.WorkspacePremium,
                                contentDescription = "Club VIP Criollo",
                                tint = GoldBright,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text(
                                    if (isVip) "Club VIP Criollo · Activo" else "Hazte VIP Criollo",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFF4D6)
                                )
                                Text(
                                    if (isVip) (if (vipBonusReady) "¡Tu bono diario de +50 Oro está listo!" else "+25% XP, paño VIP y recompensas directas")
                                    else "+50 Oro diario, +1 giro extra, +25% XP y exclusivos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFEBD7C2)
                                )
                            }
                        }
                        Surface(
                            color = GoldBright,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (isVip) (if (vipBonusReady) "Cobrar" else "VIP") else "Ver",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldDeep,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Tienda Criolla, Ruleta y Pase shortcut card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = EmeraldDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenStore() }
                        .testTag("settings_store_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "Tienda Criolla y Pase",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    if (hasStoreReward) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(GoldBright)
                                        )
                                    }
                                }
                                Text(
                                    "Paños, reversos, piedras, Ruleta de la Vira · Pase Nv. $passLevel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD6EDE3)
                                )
                            }
                        }
                        Surface(color = GoldBright, shape = RoundedCornerShape(999.dp)) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                                Text(
                                    "$goldBalance",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldDeep
                                )
                            }
                        }
                    }
                }
            }

            // Full Rules Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenRules() }
                        .testTag("settings_rules_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Column {
                            Text(
                                "Reglamento y Señas del Truco Venezolano",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                "Jerarquía con Vira, Perico/Perica, calculadora de Envido y Flor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
