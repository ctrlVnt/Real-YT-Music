package com.ctrlvnt.rytm.ui.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ctrlvnt.rytm.R
import com.ctrlvnt.rytm.data.database.entities.Playlist
import com.ctrlvnt.rytm.data.database.entities.PlaylistVideo
import com.ctrlvnt.rytm.data.model.VideoItem
import com.ctrlvnt.rytm.ui.MainActivity

@Composable
fun AddToPlaylistDialog(
    videoItem: VideoItem,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var playlists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var showCreateDialog by remember { mutableStateOf(false) }

    fun loadPlaylists() {
        playlists = MainActivity.database.playlistDao().getAllPlaylists()
    }

    LaunchedEffect(Unit) {
        loadPlaylists()
    }

    if (showCreateDialog) {
        TextEditDialog(
            title = stringResource(R.string.add_playlist),
            hint = "Playlist Name",
            onConfirm = { name ->
                if (name.isNotBlank() && MainActivity.database.playlistDao().alreadyExist(name) == 0) {
                    MainActivity.database.playlistDao().insertPlaylist(Playlist(playlistName = name))
                    loadPlaylists()
                    showCreateDialog = false
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Add to Playlist", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = videoItem.snippet.title,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Create playlist button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCreateDialog = true }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Playlist",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Text(
                        text = "New Playlist",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                if (playlists.isEmpty()) {
                    Text(
                        text = "No playlists found. Create one first!",
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                    ) {
                        items(playlists) { playlist ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val videoIdStr = videoItem.id.videoId
                                        if (videoIdStr != null) {
                                            val exist = MainActivity.database
                                                .playlisVideotDao()
                                                .alreadyExist(playlist.playlistName, videoIdStr)
                                            if (exist > 0) {
                                                Toast.makeText(context, "Already in ${playlist.playlistName}", Toast.LENGTH_SHORT).show()
                                            } else {
                                                val maxPos = MainActivity.database
                                                    .playlisVideotDao()
                                                    .getMaxPosition(playlist.playlistName) ?: 0
                                                val playlistVideo = PlaylistVideo(
                                                    playlistName = playlist.playlistName,
                                                    videoId = videoIdStr,
                                                    title = videoItem.snippet.title,
                                                    channelTitle = videoItem.snippet.channelTitle,
                                                    thumbnailUrl = videoItem.snippet.thumbnails.high?.url
                                                        ?: videoItem.snippet.thumbnails.medium?.url
                                                        ?: videoItem.snippet.thumbnails.default?.url.orEmpty(),
                                                    position = maxPos + 1
                                                )
                                                MainActivity.database
                                                    .playlisVideotDao()
                                                    .insertVideoToPlaylist(playlistVideo)
                                                Toast.makeText(context, "Added to ${playlist.playlistName}!", Toast.LENGTH_SHORT).show()
                                                onDismiss()
                                            }
                                        }
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = playlist.playlistName,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancel")
            }
        }
    )
}