package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlaylistWithTracks
import com.example.data.local.TrackEntity
import com.example.ui.MusicSubTab
import com.example.ui.components.AdFreeBadge
import com.example.ui.components.LargoSurfaceCard
import com.example.ui.components.MiniEqualizerBars
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration

@Composable
fun MusicLibraryScreen(
  tracks: List<TrackEntity>,
  favoriteTracks: List<TrackEntity>,
  playlists: List<PlaylistWithTracks>,
  currentTrackId: Long?,
  isPlaying: Boolean,
  searchQuery: String,
  onSearchQueryChange: (String) -> Unit,
  onImportAudioClick: () -> Unit,
  onLoadSamplesClick: () -> Unit,
  onOpenAiPlaylistCreator: () -> Unit,
  onPlayTrack: (TrackEntity, List<TrackEntity>) -> Unit,
  onShuffleAll: (List<TrackEntity>) -> Unit,
  onPlayNext: (TrackEntity) -> Unit,
  onToggleFavorite: (TrackEntity) -> Unit,
  onUpdateLyrics: (Long, String) -> Unit,
  onDeleteTrack: (TrackEntity) -> Unit,
  onCreatePlaylist: (String) -> Unit,
  onDeletePlaylist: (Long) -> Unit,
  onAddTrackToPlaylist: (Long, Long) -> Unit,
  onRemoveTrackFromPlaylist: (Long, Long) -> Unit,
  bottomContentPadding: androidx.compose.ui.unit.Dp,
) {
  var selectedSubTab by rememberSaveable { mutableStateOf(MusicSubTab.SONGS) }
  var showSearch by rememberSaveable { mutableStateOf(false) }
  var onlyFavorites by rememberSaveable { mutableStateOf(false) }

  var trackForPlaylistDialog by remember { mutableStateOf<TrackEntity?>(null) }
  var trackForLyricsDialog by remember { mutableStateOf<TrackEntity?>(null) }
  var showNewPlaylistDialog by remember { mutableStateOf(false) }
  var activePlaylistDetail by remember { mutableStateOf<PlaylistWithTracks?>(null) }
  var activeArtistName by remember { mutableStateOf<String?>(null) }
  var activeAlbumName by remember { mutableStateOf<String?>(null) }

  val filteredTracks =
    remember(tracks, searchQuery, onlyFavorites) {
      tracks.filter { track ->
        val matchesFav = !onlyFavorites || track.isFavorite
        val q = searchQuery.trim()
        val matchesQuery =
          q.isEmpty() ||
            track.title.contains(q, ignoreCase = true) ||
            track.artist.contains(q, ignoreCase = true) ||
            track.album.contains(q, ignoreCase = true)
        matchesFav && matchesQuery
      }
    }

  Column(modifier = Modifier.fillMaxSize()) {
    // Top Brand Header
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Image(
          painter = painterResource(R.drawable.ic_largo_emblem_1796349588592),
          contentDescription = stringResource(R.string.app_name),
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(38.dp).clip(MaterialTheme.shapes.small),
        )
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          AdFreeBadge()
        }
      }

      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(
          onClick = {
            showSearch = !showSearch
            if (!showSearch) onSearchQueryChange("")
          },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_search_button"),
        ) {
          Icon(
            imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Search,
            contentDescription = stringResource(R.string.search_hint),
          )
        }
        FilledTonalButton(
          onClick = onOpenAiPlaylistCreator,
          modifier = Modifier.testTag("open_ai_playlist_button"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(stringResource(R.string.ai_playlist_button))
        }
        IconButton(
          onClick = onImportAudioClick,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("header_import_audio_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = stringResource(R.string.import_audio),
          )
        }
      }
    }

    AnimatedVisibility(visible = showSearch) {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(stringResource(R.string.search_hint)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { onSearchQueryChange("") }) {
              Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
            }
          }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("music_search_input"),
      )
    }

    // Lark-style horizontal sub-tabs
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .horizontalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      val subTabs =
        listOf(
          MusicSubTab.SONGS to R.string.subtab_songs,
          MusicSubTab.ARTISTS to R.string.subtab_artists,
          MusicSubTab.ALBUMS to R.string.subtab_albums,
          MusicSubTab.PLAYLISTS to R.string.subtab_playlists,
          MusicSubTab.SOURCES to R.string.subtab_sources,
        )
      subTabs.forEach { (tab, labelRes) ->
        val selected = selectedSubTab == tab
        FilterChip(
          selected = selected,
          onClick = {
            selectedSubTab = tab
            activeArtistName = null
            activeAlbumName = null
          },
          label = { Text(stringResource(labelRes)) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            ),
          modifier = Modifier.testTag("subtab_${tab.name.lowercase()}"),
        )
      }
    }

    when (selectedSubTab) {
      MusicSubTab.SONGS -> {
        if (tracks.isEmpty()) {
          EmptyMusicState(
            onImportAudioClick = onImportAudioClick,
            onLoadSamplesClick = onLoadSamplesClick,
            onOpenAiPlaylistCreator = onOpenAiPlaylistCreator,
            bottomPadding = bottomContentPadding,
          )
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding =
              PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Button(
                  onClick = {
                    if (filteredTracks.isNotEmpty()) onPlayTrack(filteredTracks.first(), filteredTracks)
                  },
                  modifier = Modifier.weight(1f).testTag("play_all_button"),
                ) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(stringResource(R.string.play_all), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                  onClick = { if (filteredTracks.isNotEmpty()) onShuffleAll(filteredTracks) },
                  modifier = Modifier.weight(1f).testTag("shuffle_all_button"),
                ) {
                  Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(stringResource(R.string.shuffle_all), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilterChip(
                  selected = onlyFavorites,
                  onClick = { onlyFavorites = !onlyFavorites },
                  leadingIcon = {
                    Icon(
                      imageVector =
                        if (onlyFavorites) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  label = { Text("${favoriteTracks.size}") },
                )
              }
            }

            if (filteredTracks.isEmpty()) {
              item {
                LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
                  Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      "Sin coincidencias",
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                      "Prueba otra búsqueda o desactiva el filtro de favoritas.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            } else {
              items(filteredTracks, key = { it.id }) { track ->
                TrackRowItem(
                  track = track,
                  isCurrent = track.id == currentTrackId,
                  isPlaying = isPlaying && track.id == currentTrackId,
                  onClick = { onPlayTrack(track, filteredTracks) },
                  onToggleFavorite = { onToggleFavorite(track) },
                  onPlayNext = { onPlayNext(track) },
                  onAddToPlaylist = { trackForPlaylistDialog = track },
                  onEditLyrics = { trackForLyricsDialog = track },
                  onDelete = { onDeleteTrack(track) },
                )
              }
            }
          }
        }
      }

      MusicSubTab.ARTISTS -> {
        val grouped =
          remember(tracks) {
            tracks.groupBy { it.artist }.entries.sortedBy { it.key.lowercase() }
          }
        val selectedGroup = activeArtistName?.let { name -> grouped.firstOrNull { it.key == name } }

        if (tracks.isEmpty()) {
          EmptyMusicState(onImportAudioClick, onLoadSamplesClick, onOpenAiPlaylistCreator, bottomContentPadding)
        } else if (selectedGroup != null) {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item {
              Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { activeArtistName = null }) { Text("← Artistas") }
                Spacer(Modifier.width(8.dp))
                Text(selectedGroup.key, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
            }
            items(selectedGroup.value, key = { it.id }) { track ->
              TrackRowItem(
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying && track.id == currentTrackId,
                onClick = { onPlayTrack(track, selectedGroup.value) },
                onToggleFavorite = { onToggleFavorite(track) },
                onPlayNext = { onPlayNext(track) },
                onAddToPlaylist = { trackForPlaylistDialog = track },
                onEditLyrics = { trackForLyricsDialog = track },
                onDelete = { onDeleteTrack(track) },
              )
            }
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(grouped, key = { it.key }) { (artist, artistTracks) ->
              LargoSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { activeArtistName = artist },
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Box(
                    modifier =
                      Modifier.size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      Icons.Rounded.Person,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Column(modifier = Modifier.weight(1f)) {
                    Text(artist, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                      "${artistTracks.size} ${if (artistTracks.size == 1) "canción" else "canciones"}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(onClick = { onPlayTrack(artistTracks.first(), artistTracks) }) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.play_all))
                  }
                }
              }
            }
          }
        }
      }

      MusicSubTab.ALBUMS -> {
        val grouped =
          remember(tracks) {
            tracks.groupBy { it.album }.entries.sortedBy { it.key.lowercase() }
          }
        val selectedAlbum = activeAlbumName?.let { name -> grouped.firstOrNull { it.key == name } }

        if (tracks.isEmpty()) {
          EmptyMusicState(onImportAudioClick, onLoadSamplesClick, onOpenAiPlaylistCreator, bottomContentPadding)
        } else if (selectedAlbum != null) {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item {
              Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { activeAlbumName = null }) { Text("← Álbumes") }
                Spacer(Modifier.width(8.dp))
                Text(selectedAlbum.key, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              }
            }
            items(selectedAlbum.value, key = { it.id }) { track ->
              TrackRowItem(
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying && track.id == currentTrackId,
                onClick = { onPlayTrack(track, selectedAlbum.value) },
                onToggleFavorite = { onToggleFavorite(track) },
                onPlayNext = { onPlayNext(track) },
                onAddToPlaylist = { trackForPlaylistDialog = track },
                onEditLyrics = { trackForLyricsDialog = track },
                onDelete = { onDeleteTrack(track) },
              )
            }
          }
        } else {
          LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 156.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            items(grouped, key = { it.key }) { (album, albumTracks) ->
              LargoSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { activeAlbumName = album },
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                    TrackArtwork(
                      track = albumTracks.firstOrNull(),
                      size = 180.dp,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  Spacer(Modifier.height(8.dp))
                  Text(
                    album,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    "${albumTracks.firstOrNull()?.artist ?: ""} · ${albumTracks.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }
        }
      }

      MusicSubTab.PLAYLISTS -> {
        val recentTracks = remember(tracks) { tracks.filter { it.playCount > 0 }.sortedByDescending { it.lastPlayedAt } }
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                "Tus listas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                  onClick = onOpenAiPlaylistCreator,
                  modifier = Modifier.testTag("playlists_ai_button"),
                ) {
                  Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Con IA")
                }
                FilledTonalButton(
                  onClick = { showNewPlaylistDialog = true },
                  modifier = Modifier.testTag("new_playlist_button"),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Nueva")
                }
              }
            }
          }

          item {
            LargoSurfaceCard(
              modifier = Modifier.fillMaxWidth(),
              onClick = { if (favoriteTracks.isNotEmpty()) onPlayTrack(favoriteTracks.first(), favoriteTracks) },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(48.dp)
                      .clip(MaterialTheme.shapes.small)
                      .background(MaterialTheme.colorScheme.secondaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text("Favoritas", style = MaterialTheme.typography.titleMedium)
                  Text(
                    "${favoriteTracks.size} canciones",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (favoriteTracks.isNotEmpty()) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.play_all))
                }
              }
            }
          }

          item {
            LargoSurfaceCard(
              modifier = Modifier.fillMaxWidth(),
              onClick = { if (recentTracks.isNotEmpty()) onPlayTrack(recentTracks.first(), recentTracks) },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(48.dp)
                      .clip(MaterialTheme.shapes.small)
                      .background(MaterialTheme.colorScheme.primaryContainer),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text("Reproducidas recientemente", style = MaterialTheme.typography.titleMedium)
                  Text(
                    "${recentTracks.size} canciones",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (recentTracks.isNotEmpty()) {
                  Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.play_all))
                }
              }
            }
          }

          items(playlists, key = { it.playlist.id }) { pl ->
            LargoSurfaceCard(
              modifier = Modifier.fillMaxWidth(),
              onClick = { activePlaylistDetail = pl },
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                if (pl.tracks.isNotEmpty()) {
                  TrackArtwork(track = pl.tracks.first(), size = 48.dp)
                } else {
                  Box(
                    modifier =
                      Modifier.size(48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null)
                  }
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(pl.playlist.name, style = MaterialTheme.typography.titleMedium)
                  Text(
                    "${pl.tracks.size} canciones",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(onClick = { onDeletePlaylist(pl.playlist.id) }) {
                  Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar lista")
                }
              }
            }
          }
        }
      }

      MusicSubTab.SOURCES -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = bottomContentPadding),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            LargoSurfaceCard(modifier = Modifier.fillMaxWidth(), accentBorder = true) {
              Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                  "Biblioteca Offline y Sin Anuncios",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  "Importa tus archivos MP3, FLAC, WAV, OGG o M4A desde carpetas del dispositivo. Nada de rastreadores ni publicidad.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Button(
                    onClick = onImportAudioClick,
                    modifier = Modifier.weight(1f).testTag("sources_import_audio_button"),
                  ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.import_audio))
                  }
                }
                OutlinedButton(
                  onClick = onLoadSamplesClick,
                  modifier = Modifier.fillMaxWidth().testTag("sources_load_samples_button"),
                ) {
                  Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Cargar 4 pistas de estudio WAV (con letras)")
                }
              }
            }
          }

          item {
            LargoSurfaceCard(modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Resumen de biblioteca", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("• Canciones cargadas: ${tracks.size}", style = MaterialTheme.typography.bodyMedium)
                Text("• Favoritas: ${favoriteTracks.size}", style = MaterialTheme.typography.bodyMedium)
                Text("• Listas personalizadas: ${playlists.size}", style = MaterialTheme.typography.bodyMedium)
                Text("• Publicidad bloqueada: 100% libre de anuncios", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }
    }
  }

  // Dialogs
  if (showNewPlaylistDialog) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showNewPlaylistDialog = false },
      title = { Text("Nueva lista de reproducción") },
      text = {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Nombre de la lista") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (name.isNotBlank()) {
              onCreatePlaylist(name)
              showNewPlaylistDialog = false
            }
          }
        ) {
          Text("Crear")
        }
      },
      dismissButton = {
        TextButton(onClick = { showNewPlaylistDialog = false }) { Text("Cancelar") }
      },
    )
  }

  trackForPlaylistDialog?.let { targetTrack ->
    AlertDialog(
      onDismissRequest = { trackForPlaylistDialog = null },
      title = { Text("Añadir a lista") },
      text = {
        if (playlists.isEmpty()) {
          Text("Aún no tienes listas creadas. Crea una en la pestaña Listas.")
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            playlists.forEach { pl ->
              LargoSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                  onAddTrackToPlaylist(pl.playlist.id, targetTrack.id)
                  trackForPlaylistDialog = null
                },
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(pl.playlist.name, style = MaterialTheme.typography.titleSmall)
                  Text("${pl.tracks.size}", style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { trackForPlaylistDialog = null }) { Text("Cerrar") }
      },
    )
  }

  trackForLyricsDialog?.let { targetTrack ->
    var draftLyrics by remember(targetTrack.id) { mutableStateOf(targetTrack.lyrics) }
    AlertDialog(
      onDismissRequest = { trackForLyricsDialog = null },
      title = { Text("Editar letra (${targetTrack.title})") },
      text = {
        OutlinedTextField(
          value = draftLyrics,
          onValueChange = { draftLyrics = it },
          label = { Text("Formato LRC [mm:ss.xx] o texto") },
          minLines = 5,
          maxLines = 9,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateLyrics(targetTrack.id, draftLyrics)
            trackForLyricsDialog = null
          }
        ) {
          Text("Guardar")
        }
      },
      dismissButton = {
        TextButton(onClick = { trackForLyricsDialog = null }) { Text("Cancelar") }
      },
    )
  }

  activePlaylistDetail?.let { detail ->
    val liveDetail = playlists.firstOrNull { it.playlist.id == detail.playlist.id } ?: detail
    AlertDialog(
      onDismissRequest = { activePlaylistDetail = null },
      title = { Text(liveDetail.playlist.name) },
      text = {
        if (liveDetail.tracks.isEmpty()) {
          Text("Esta lista está vacía. Usa el menú de cada canción para añadir pistas.")
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            liveDetail.tracks.forEach { t ->
              Row(
                modifier =
                  Modifier.fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable {
                      onPlayTrack(t, liveDetail.tracks)
                      activePlaylistDetail = null
                    }
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                TrackArtwork(track = t, size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(t.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  Text(t.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                IconButton(onClick = { onRemoveTrackFromPlaylist(liveDetail.playlist.id, t.id) }) {
                  Icon(Icons.Rounded.Close, contentDescription = "Quitar de la lista")
                }
              }
            }
          }
        }
      },
      confirmButton = {
        if (liveDetail.tracks.isNotEmpty()) {
          Button(
            onClick = {
              onPlayTrack(liveDetail.tracks.first(), liveDetail.tracks)
              activePlaylistDetail = null
            }
          ) {
            Text(stringResource(R.string.play_all))
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { activePlaylistDetail = null }) { Text("Cerrar") }
      },
    )
  }
}

@Composable
private fun EmptyMusicState(
  onImportAudioClick: () -> Unit,
  onLoadSamplesClick: () -> Unit,
  onOpenAiPlaylistCreator: () -> Unit,
  bottomPadding: androidx.compose.ui.unit.Dp,
) {
  Column(
    modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, bottom = bottomPadding),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.size(84.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.LibraryMusic,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(42.dp),
      )
    }
    Spacer(Modifier.height(16.dp))
    Text(
      text = stringResource(R.string.empty_songs_title),
      style = MaterialTheme.typography.headlineMedium,
      fontWeight = FontWeight.Bold,
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = stringResource(R.string.empty_songs_desc),
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(20.dp))
    Button(
      onClick = onOpenAiPlaylistCreator,
      modifier = Modifier.fillMaxWidth().testTag("empty_ai_playlist_button"),
      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
    ) {
      Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text("Crear playlist con IA")
    }
    Spacer(Modifier.height(10.dp))
    FilledTonalButton(
      onClick = onImportAudioClick,
      modifier = Modifier.fillMaxWidth().testTag("empty_import_audio_button"),
    ) {
      Icon(Icons.Rounded.AudioFile, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text(stringResource(R.string.import_audio))
    }
    Spacer(Modifier.height(10.dp))
    OutlinedButton(
      onClick = onLoadSamplesClick,
      modifier = Modifier.fillMaxWidth().testTag("empty_load_samples_button"),
    ) {
      Icon(Icons.Rounded.Album, contentDescription = null)
      Spacer(Modifier.width(8.dp))
      Text("Probar con 4 pistas de estudio")
    }
  }
}

@Composable
private fun TrackRowItem(
  track: TrackEntity,
  isCurrent: Boolean,
  isPlaying: Boolean,
  onClick: () -> Unit,
  onToggleFavorite: () -> Unit,
  onPlayNext: () -> Unit,
  onAddToPlaylist: () -> Unit,
  onEditLyrics: () -> Unit,
  onDelete: () -> Unit,
) {
  var menuExpanded by remember { mutableStateOf(false) }

  LargoSurfaceCard(
    modifier = Modifier.fillMaxWidth().testTag("track_card_${track.id}"),
    onClick = onClick,
    accentBorder = isCurrent,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(contentAlignment = Alignment.Center) {
        TrackArtwork(track = track, size = 50.dp)
        if (isCurrent) {
          Box(
            modifier =
              Modifier.size(50.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center,
          ) {
            MiniEqualizerBars(isPlaying = isPlaying)
          }
        }
      }

      Spacer(Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
          color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = "${track.artist} · ${formatDuration(track.durationMs)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      IconButton(
        onClick = onToggleFavorite,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Icon(
          imageVector = if (track.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
          contentDescription = stringResource(R.string.cd_favorite),
          tint =
            if (track.isFavorite) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Box {
        IconButton(
          onClick = { menuExpanded = true },
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = stringResource(R.string.cd_more),
          )
        }
        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
          DropdownMenuItem(
            text = { Text("Reproducir a continuación") },
            leadingIcon = { Icon(Icons.Rounded.PlaylistPlay, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onPlayNext()
            },
          )
          DropdownMenuItem(
            text = { Text("Añadir a lista") },
            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onAddToPlaylist()
            },
          )
          DropdownMenuItem(
            text = { Text(stringResource(R.string.edit_lyrics)) },
            leadingIcon = { Icon(Icons.Rounded.EditNote, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onEditLyrics()
            },
          )
          DropdownMenuItem(
            text = { Text("Quitar de la biblioteca") },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onDelete()
            },
          )
        }
      }
    }
  }
}
