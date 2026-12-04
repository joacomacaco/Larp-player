package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiPlaylistDraft
import com.example.ai.AiSuggestedTrack
import com.example.ai.WebDownloadStatus
import com.example.data.media.WebAudioSource
import com.example.ui.AiPlaylistUiState
import com.example.ui.components.LargoAmbientBackground
import com.example.ui.components.LargoSurfaceCard

@Composable
fun AiPlaylistCreatorOverlay(
  state: AiPlaylistUiState,
  onClose: () -> Unit,
  onGenerate: (String) -> Unit,
  onModify: (String) -> Unit,
  onRestoreDraftFromError: () -> Unit,
  onUpdatePlaylistName: (String) -> Unit,
  onRemoveTrack: (String) -> Unit,
  onUpdateTrack: (String, String, String) -> Unit,
  onSelectSource: (WebAudioSource) -> Unit,
  onConfirmAndDownload: () -> Unit,
  onPlayCompleted: () -> Unit,
  onReset: () -> Unit,
) {
  BackHandler { onClose() }

  var promptInput by rememberSaveable { mutableStateOf("") }
  var modifyInput by rememberSaveable { mutableStateOf("") }
  var editingTrack by remember { mutableStateOf<AiSuggestedTrack?>(null) }

  LargoAmbientBackground {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
      // Top Bar
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier =
              Modifier.size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          Column {
            Text(
              text = stringResource(R.string.ai_playlist_title),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = stringResource(R.string.ai_playlist_subtitle),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
            )
          }
        }
        IconButton(
          onClick = onClose,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("close_ai_playlist_button"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
        }
      }

      Spacer(Modifier.height(12.dp))

      when (state) {
        is AiPlaylistUiState.Idle -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
          ) {
            item {
              LargoSurfaceCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Text(
                    "¿Qué quieres escuchar hoy?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    label = { Text("Describe tu playlist ideal") },
                    placeholder = { Text(stringResource(R.string.ai_prompt_hint)) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth().testTag("ai_prompt_input"),
                  )
                  Button(
                    onClick = { onGenerate(promptInput) },
                    enabled = promptInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().testTag("ai_generate_button"),
                  ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ai_generate_btn))
                  }
                }
              }
            }

            item {
              Text(
                "Ideas rápidas",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(8.dp))
              val quickPrompts =
                listOf(
                  "Lo-fi chill para estudiar de madrugada",
                  "Rock clásico en español para viajar",
                  "Electrónica energética para entrenar",
                  "Música acústica relajante de domingo",
                )
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickPrompts.forEach { suggestion ->
                  SuggestionChip(
                    onClick = {
                      promptInput = suggestion
                      onGenerate(suggestion)
                    },
                    label = { Text(suggestion) },
                    icon = {
                      Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                      )
                    },
                    modifier = Modifier.fillMaxWidth(),
                  )
                }
              }
            }

            item {
              LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    "Descarga controlada por ti",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    "Primero revisas la propuesta de la IA, quitas o modificas canciones y eliges la fuente web abierta (Audius, Internet Archive o Catálogo Web). Solo se descargan tras confirmar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }

        is AiPlaylistUiState.Generating -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
              Text(
                text = state.message,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "Todavía no se descargará ningún archivo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        is AiPlaylistUiState.Error -> {
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LargoSurfaceCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
              Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(44.dp),
                )
                Text(
                  text = "Error al generar con IA",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = state.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  if (state.previousDraft != null) {
                    OutlinedButton(onClick = onRestoreDraftFromError) {
                      Text("Volver al borrador")
                    }
                  }
                  Button(onClick = onReset) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Intentar de nuevo")
                  }
                }
              }
            }
          }
        }

        is AiPlaylistUiState.Reviewing -> {
          DraftReviewContent(
            draft = state.draft,
            selectedSource = state.selectedSource,
            modifyInput = modifyInput,
            onModifyInputChange = { modifyInput = it },
            onModifySubmit = {
              val cmd = modifyInput
              modifyInput = ""
              onModify(cmd)
            },
            onUpdatePlaylistName = onUpdatePlaylistName,
            onEditTrackClick = { editingTrack = it },
            onRemoveTrack = onRemoveTrack,
            onSelectSource = onSelectSource,
            onDiscard = onReset,
            onConfirmAndDownload = onConfirmAndDownload,
          )
        }

        is AiPlaylistUiState.Downloading -> {
          DownloadProgressContent(
            draft = state.draft,
            completedCount = state.completedCount,
            totalCount = state.totalCount,
            isFinished = false,
            downloadedCount = 0,
            onPlayCompleted = {},
            onClose = onClose,
            onNewPlaylist = onReset,
          )
        }

        is AiPlaylistUiState.Completed -> {
          DownloadProgressContent(
            draft = state.draft,
            completedCount = state.draft.tracks.size,
            totalCount = state.draft.tracks.size,
            isFinished = true,
            downloadedCount = state.downloadedTracks.size,
            onPlayCompleted = onPlayCompleted,
            onClose = onClose,
            onNewPlaylist = onReset,
          )
        }
      }
    }
  }

  editingTrack?.let { target ->
    var titleDraft by remember(target.localId) { mutableStateOf(target.title) }
    var artistDraft by remember(target.localId) { mutableStateOf(target.artist) }

    AlertDialog(
      onDismissRequest = { editingTrack = null },
      title = { Text("Editar canción") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = titleDraft,
            onValueChange = { titleDraft = it },
            label = { Text("Título") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = artistDraft,
            onValueChange = { artistDraft = it },
            label = { Text("Artista") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateTrack(target.localId, titleDraft, artistDraft)
            editingTrack = null
          }
        ) {
          Text("Guardar")
        }
      },
      dismissButton = {
        TextButton(onClick = { editingTrack = null }) { Text("Cancelar") }
      },
    )
  }
}

@Composable
private fun DraftReviewContent(
  draft: AiPlaylistDraft,
  selectedSource: WebAudioSource,
  modifyInput: String,
  onModifyInputChange: (String) -> Unit,
  onModifySubmit: () -> Unit,
  onUpdatePlaylistName: (String) -> Unit,
  onEditTrackClick: (AiSuggestedTrack) -> Unit,
  onRemoveTrack: (String) -> Unit,
  onSelectSource: (WebAudioSource) -> Unit,
  onDiscard: () -> Unit,
  onConfirmAndDownload: () -> Unit,
) {
  Column(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(10.dp),
      contentPadding = PaddingValues(bottom = 12.dp),
    ) {
      item {
        LargoSurfaceCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = "Borrador · Nada descargado aún",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            OutlinedTextField(
              value = draft.playlistName,
              onValueChange = onUpdatePlaylistName,
              label = { Text("Nombre de la playlist") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            if (draft.description.isNotBlank()) {
              Text(
                text = draft.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Modify with AI bar
      item {
        LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              "Modificar selección con IA",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = modifyInput,
                onValueChange = onModifyInputChange,
                placeholder = { Text(stringResource(R.string.ai_modify_hint)) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("ai_modify_input"),
              )
              FilledTonalButton(
                onClick = onModifySubmit,
                enabled = modifyInput.isNotBlank(),
                modifier = Modifier.testTag("ai_modify_submit_button"),
              ) {
                Icon(Icons.Rounded.Send, contentDescription = stringResource(R.string.ai_modify_btn))
              }
            }
          }
        }
      }

      // Web Download Source selector
      item {
        LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              "Fuente web legal para descargar al confirmar",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              WebAudioSource.entries.forEach { src ->
                FilterChip(
                  selected = selectedSource == src,
                  onClick = { onSelectSource(src) },
                  label = { Text(src.label) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = MaterialTheme.colorScheme.primary,
                      selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
              }
            }
            Text(
              text = "${selectedSource.subtitle} (Snaptube y sitios protegidos no se usan por derechos de autor).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      item {
        Text(
          text = "Canciones propuestas (${draft.tracks.size})",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
        )
      }

      items(draft.tracks, key = { it.localId }) { track ->
        LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.size(42.dp)
                  .clip(MaterialTheme.shapes.small)
                  .background(MaterialTheme.colorScheme.primaryContainer),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${track.artist} · ${track.genre}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (track.reason.isNotBlank()) {
                Text(
                  text = track.reason,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            IconButton(
              onClick = { onEditTrackClick(track) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = "Editar canción")
            }
            IconButton(
              onClick = { onRemoveTrack(track.localId) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = "Eliminar canción",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }
    }

    // Confirm / Discard Footer
    Row(
      modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = onDiscard,
        modifier = Modifier.weight(0.42f),
      ) {
        Text("Descartar")
      }
      Button(
        onClick = onConfirmAndDownload,
        enabled = draft.tracks.isNotEmpty(),
        modifier = Modifier.weight(0.58f).testTag("ai_confirm_download_button"),
      ) {
        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Confirmar (${draft.tracks.size})")
      }
    }
  }
}

@Composable
private fun DownloadProgressContent(
  draft: AiPlaylistDraft,
  completedCount: Int,
  totalCount: Int,
  isFinished: Boolean,
  downloadedCount: Int,
  onPlayCompleted: () -> Unit,
  onClose: () -> Unit,
  onNewPlaylist: () -> Unit,
) {
  val overallProgress =
    if (totalCount > 0) (completedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 1f

  Column(modifier = Modifier.fillMaxSize()) {
    LargoSurfaceCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text =
            if (isFinished) "Descarga finalizada: ${draft.playlistName}"
            else "Descargando '${draft.playlistName}' ($completedCount/$totalCount)…",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        LinearProgressIndicator(
          progress = { overallProgress },
          modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        )
        if (isFinished) {
          Text(
            text = "$downloadedCount de $totalCount canciones guardadas en tu biblioteca.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    LazyColumn(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(bottom = 12.dp),
    ) {
      items(draft.tracks, key = { it.localId }) { track ->
        LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
              val statusLine =
                when (track.downloadStatus) {
                  WebDownloadStatus.PENDING_CONFIRMATION -> "Pendiente"
                  WebDownloadStatus.QUEUED -> "En cola"
                  WebDownloadStatus.SEARCHING -> "Buscando en web…"
                  WebDownloadStatus.DOWNLOADING -> "Descargando ${track.downloadProgress}%"
                  WebDownloadStatus.COMPLETED -> "Guardada (${track.errorDetail ?: "Web"})"
                  WebDownloadStatus.FAILED -> track.errorDetail ?: "No disponible"
                }
              Text(
                text = "${track.artist} · $statusLine",
                style = MaterialTheme.typography.bodySmall,
                color =
                  when (track.downloadStatus) {
                    WebDownloadStatus.COMPLETED -> MaterialTheme.colorScheme.primary
                    WebDownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                  },
              )
            }

            when (track.downloadStatus) {
              WebDownloadStatus.SEARCHING,
              WebDownloadStatus.DOWNLOADING ->
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
              WebDownloadStatus.COMPLETED ->
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              WebDownloadStatus.FAILED ->
                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
              else ->
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }

    if (isFinished) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onNewPlaylist, modifier = Modifier.weight(1f)) {
          Text("Crear otra")
        }
        if (downloadedCount > 0) {
          Button(onClick = onPlayCompleted, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Reproducir")
          }
        } else {
          Button(onClick = onClose, modifier = Modifier.weight(1f)) {
            Text("Cerrar")
          }
        }
      }
    }
  }
}
