package com.ipn.upiicsa.upiramp.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessibleForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ipn.upiicsa.upiramp.data.local.RampCommentEntity
import com.ipn.upiicsa.upiramp.data.local.RampStatus
import com.ipn.upiicsa.upiramp.data.local.RampWithComments
import com.ipn.upiicsa.upiramp.data.local.SyncStatus
import com.ipn.upiicsa.upiramp.ui.theme.HighContrastBueno
import com.ipn.upiicsa.upiramp.ui.theme.HighContrastMalo
import com.ipn.upiicsa.upiramp.ui.theme.HighContrastModerado
import com.ipn.upiicsa.upiramp.ui.theme.StatusBuenoColor
import com.ipn.upiicsa.upiramp.ui.theme.StatusMaloColor
import com.ipn.upiicsa.upiramp.ui.theme.StatusModeradoColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun statusSemanticColor(statusName: String, highContrast: Boolean): Color {
    return when (statusName) {
        RampStatus.BUENO.name -> if (highContrast) HighContrastBueno else StatusBuenoColor
        RampStatus.MODERADO.name -> if (highContrast) HighContrastModerado else StatusModeradoColor
        else -> if (highContrast) HighContrastMalo else StatusMaloColor
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BentoRampSheet(
    rampWithComments: RampWithComments,
    highContrast: Boolean,
    commentDraft: String,
    authorDraft: String,
    selectedStatusDraft: RampStatus?,
    commentError: String?,
    onCommentChanged: (String) -> Unit,
    onAuthorChanged: (String) -> Unit,
    onStatusSelected: (RampStatus?) -> Unit,
    onSubmitComment: () -> Unit,
    onDeleteRamp: () -> Unit,
    onDeleteComment: (RampCommentEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val ramp = rampWithComments.ramp
    val statusEnum = runCatching { RampStatus.valueOf(ramp.status) }.getOrDefault(RampStatus.BUENO)
    val badgeColor = statusSemanticColor(ramp.status, highContrast)
    var showDeleteRampDialog by remember { mutableStateOf(false) }

    if (showDeleteRampDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteRampDialog = false },
            title = { Text("Eliminar reporte de rampa") },
            text = {
                Text("¿Seguro que deseas eliminar ${ramp.code} (${ramp.name}) y sus comentarios? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteRampDialog = false
                        onDeleteRamp()
                    }
                ) {
                    Text(
                        text = "Eliminar",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteRampDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Encabezado con Código + Estado Semántico + Sincronización
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = ramp.code,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                StatusPill(status = statusEnum, color = badgeColor)

                SyncBadge(syncStatus = ramp.syncStatus)
            }

            // Fotografía real de la rampa en UPIICSA
            Card(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                AsyncImage(
                    model = ramp.photoUri,
                    contentDescription = "Fotografía de ${ramp.name}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentScale = ContentScale.Crop
                )
            }

            // Tarjeta Bento de Ubicación Arquitectónica
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = ramp.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${ramp.buildingRef} • ${ramp.buildingSide}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = ramp.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Botones de Interoperabilidad Nativa (Navegación peatonal + Compartir)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { openPedestrianNavigation(context, ramp.centerLat, ramp.centerLng, ramp.name) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.DirectionsWalk, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cómo llegar")
                }

                OutlinedButton(
                    onClick = { shareRampReport(context, ramp.code, ramp.name, ramp.buildingRef, statusEnum.label) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Compartir")
                }
            }

            // Botón para eliminar el reporte completo de la rampa
            OutlinedButton(
                onClick = { showDeleteRampDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Eliminar reporte de rampa")
            }

            HorizontalDivider()

            // Sección de Reporte Rápido y Comentarios Comunitarios
            Text(
                text = "Actualizar estado o comentar",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RampStatus.entries.forEach { option ->
                    FilterChip(
                        selected = selectedStatusDraft == option,
                        onClick = { onStatusSelected(option) },
                        label = {
                            Text(
                                text = when (option) {
                                    RampStatus.BUENO -> "Bueno"
                                    RampStatus.MODERADO -> "Moderado"
                                    RampStatus.MALO -> "Malo"
                                }
                            )
                        }
                    )
                }
            }

            OutlinedTextField(
                value = authorDraft,
                onValueChange = onAuthorChanged,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                label = { Text("Tu nombre o secuencia (opcional)") }
            )

            OutlinedTextField(
                value = commentDraft,
                onValueChange = onCommentChanged,
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4,
                isError = commentError != null,
                shape = RoundedCornerShape(14.dp),
                label = { Text("Observación sobre esta rampa *") },
                supportingText = {
                    if (commentError != null) {
                        Text(text = commentError, color = MaterialTheme.colorScheme.error)
                    }
                }
            )

            Button(
                onClick = onSubmitComment,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Publicar comentario")
            }

            // Listado de comentarios guardados en Room
            Text(
                text = "Bitácora comunitaria (${rampWithComments.comments.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (rampWithComments.comments.isEmpty()) {
                Text(
                    text = "Aún no hay comentarios para esta rampa. Sé el primero en reportar su estado actual.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                rampWithComments.comments
                    .sortedByDescending { it.createdAt }
                    .forEach { comment ->
                        CommentCard(
                            comment = comment,
                            onDelete = { onDeleteComment(comment) }
                        )
                    }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatusPill(status: RampStatus, color: Color) {
    val icon = when (status) {
        RampStatus.BUENO -> Icons.Default.CheckCircle
        RampStatus.MODERADO -> Icons.Default.WarningAmber
        RampStatus.MALO -> Icons.Default.ErrorOutline
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun SyncBadge(syncStatus: String) {
    val isSynced = syncStatus == SyncStatus.SYNCED.name
    val badgeColor = if (isSynced) StatusBuenoColor else StatusModeradoColor
    val icon = if (isSynced) Icons.Default.CloudDone else Icons.Default.CloudUpload
    val label = if (isSynced) "Sincronizado" else "Pendiente"

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = badgeColor.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = badgeColor)
        }
    }
}

@Composable
private fun CommentCard(
    comment: RampCommentEntity,
    onDelete: () -> Unit
) {
    val formatter = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AccessibleForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = comment.authorName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = formatter.format(Date(comment.createdAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar comentario",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Text(text = comment.commentText, style = MaterialTheme.typography.bodyMedium)
            if (comment.syncStatus == SyncStatus.PENDING.name) {
                Text(
                    text = "● Guardado offline (en cola de sincronización)",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusModeradoColor
                )
            }
        }
    }
}

private fun openPedestrianNavigation(context: Context, lat: Double, lng: Double, label: String) {
    val uri = Uri.parse("google.navigation:q=$lat,$lng&mode=w")
    val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.google.android.apps.maps")
    }
    if (mapIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(mapIntent)
    } else {
        val browserUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng&travelmode=walking")
        context.startActivity(Intent(Intent.ACTION_VIEW, browserUri))
    }
}

private fun shareRampReport(context: Context, code: String, name: String, building: String, status: String) {
    val shareText = "UPI-RAMP ($code): $name en $building — Estado actual: $status. Ruta accesible en IPN-UPIICSA."
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Estado de Rampa UPIICSA ($code)")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(sendIntent, "Compartir ubicación de rampa"))
}