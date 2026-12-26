package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MultiplayerRoom
import com.example.domain.TrucoRulesCatalog
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldBurnished

fun shareRoomInvite(
    context: Context,
    room: MultiplayerRoom,
    preferWhatsApp: Boolean
) {
    val modeLabel = if (room.maxPlayers >= 4) "Parejas (2 vs 2)" else "Mano a mano (1 vs 1)"
    val florLabel = if (room.withFlor) "con Flor" else "sin Flor"
    val shareText = "¡Vente a jugar Truco Criollo ($modeLabel, ${room.targetScore} piedras, $florLabel)! " +
        "Entra en la app con el código de mesa: ${room.roomCode}"

    val baseIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }

    if (preferWhatsApp) {
        val candidates = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in candidates) {
            val waIntent = Intent(baseIntent).apply {
                setPackage(pkg)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val started = runCatching {
                context.startActivity(waIntent)
                true
            }.getOrDefault(false)
            if (started) return
        }
        Toast.makeText(context, "WhatsApp no disponible. Abriendo menú de compartir…", Toast.LENGTH_SHORT).show()
    }

    try {
        val chooser = Intent.createChooser(baseIntent, "Invitar a la mesa ${room.roomCode}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No se encontró una app para compartir. Código: ${room.roomCode}", Toast.LENGTH_LONG).show()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaitingRoomCard(
    room: MultiplayerRoom,
    currentUserId: String,
    onInviteWhatsApp: () -> Unit,
    onCopyCode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val maxP = room.maxPlayers.toInt().coerceAtLeast(2)
    val joined = room.playerUids.size
    val missing = (maxP - joined).coerceAtLeast(0)
    val modeLabel = if (maxP >= 4) "Parejas 2 vs 2" else "1 vs 1"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.radialGradient(listOf(EmeraldFelt, EmeraldDeep)))
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = GoldBright.copy(alpha = 0.2f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$modeLabel · ${room.targetScore} piedras",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(
                text = if (missing > 0) {
                    "Esperando jugadores reales ($joined/$maxP)"
                } else {
                    "¡Mesa completa ($joined/$maxP)!"
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (missing > 0) {
                    "Falta${if (missing == 1) "" else "n"} $missing jugador${if (missing == 1) "" else "es"} real${if (missing == 1) "" else "es"} para repartir."
                } else {
                    "El anfitrión ya puede repartir la primera mano."
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD6EDE3),
                textAlign = TextAlign.Center
            )

            Surface(
                color = Color(0x66031C13),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.35f))
            ) {
                Text(
                    text = room.roomCode,
                    style = MaterialTheme.typography.headlineMedium,
                    color = GoldBright,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 4.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (i in 0 until maxP) {
                    val occupied = i < room.playerUids.size
                    val name = if (occupied) room.playerNames.getOrElse(i) { "Jugador" } else "Libre"
                    val team = if (occupied) room.playerTeams.getOrElse(i) { if (i % 2 == 0) "A" else "B" } else if (i % 2 == 0) "A" else "B"
                    val isMe = occupied && room.playerUids[i] == currentUserId
                    val pillColor = when {
                        !occupied -> Color(0x33041E14)
                        team == "A" -> Color(0xCC0D5A3E)
                        else -> Color(0xCC5B2320)
                    }
                    Surface(
                        color = pillColor,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (occupied) GoldBright.copy(alpha = 0.55f) else Color(0x55D6EDE3)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (occupied) GoldBright else Color(0x44FFFFFF))
                            ) {
                                Text(
                                    text = team,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = EmeraldDeep
                                )
                            }
                            Text(
                                text = if (isMe) "$name (Tú)" else name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (occupied) Color.White else Color(0xAAFFFFFF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (missing > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onInviteWhatsApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldBright,
                            contentColor = EmeraldDeep
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("invite_whatsapp_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Invitar WhatsApp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onCopyCode,
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.8f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_room_code_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copiar código", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun ShowdownSummaryCard(
    summary: String,
    envidoReveals: List<String>,
    florReveals: List<String>,
    modifier: Modifier = Modifier
) {
    val hasContent = summary.isNotBlank() || envidoReveals.isNotEmpty() || florReveals.isNotEmpty()
    if (!hasContent) return

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        border = BorderStroke(1.dp, GoldBurnished.copy(alpha = 0.6f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = summary.ifBlank { "Puntos revelados" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            if (florReveals.isNotEmpty()) {
                RevealChipRow(title = "Flor:", entries = florReveals, isFlor = true)
            }
            if (envidoReveals.isNotEmpty()) {
                RevealChipRow(title = "Envido:", entries = envidoReveals, isFlor = false)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevealChipRow(
    title: String,
    entries: List<String>,
    isFlor: Boolean
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(top = 4.dp, end = 2.dp)
        )
        entries.forEach { raw ->
            val parts = raw.split(":")
            val name = parts.getOrNull(1) ?: "Jug."
            val pts = parts.getOrNull(2) ?: "0"
            val tag = parts.getOrNull(3) ?: ""
            val label = if (isFlor) {
                "$name · $pts ($tag)"
            } else {
                "$name · $pts (Eq. $tag)"
            }
            Surface(
                color = EmeraldDeep,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldBright,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SenasBottomSheet(
    onSelectSena: (TrucoRulesCatalog.QuickSena) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Visibility,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Señas privadas al compañero",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Solo tu pareja puede ver esta seña en la mesa.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            val rows = TrucoRulesCatalog.quickSenas.chunked(2)
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { sena ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldBurnished.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectSena(sena) }
                                .testTag("sena_item_${sena.code}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = EmeraldDeep,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = sena.iconTag,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GoldBright,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sena.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = sena.shortGesture,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
