package com.ctrlvnt.rytm.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.ctrlvnt.rytm.R
import com.ctrlvnt.rytm.data.database.entities.Playlist
import com.ctrlvnt.rytm.data.database.entities.Video
import com.ctrlvnt.rytm.data.model.Snippet
import com.ctrlvnt.rytm.data.model.Thumbnail
import com.ctrlvnt.rytm.data.model.Thumbnails
import com.ctrlvnt.rytm.data.model.VideoId
import com.ctrlvnt.rytm.data.model.VideoItem
import com.ctrlvnt.rytm.ui.MainActivity
import com.ctrlvnt.rytm.ui.components.AddToPlaylistDialog
import com.ctrlvnt.rytm.ui.components.ConfirmationDialog
import com.ctrlvnt.rytm.ui.components.PlaylistItem
import com.ctrlvnt.rytm.ui.components.SongItem
import com.ctrlvnt.rytm.ui.components.TextEditDialog
import com.ctrlvnt.rytm.ui.theme.DarkGrey
import com.ctrlvnt.rytm.ui.theme.RYTMTheme
import com.ctrlvnt.rytm.ui.theme.RedPrimary
import com.ctrlvnt.rytm.utils.extractPlaylistId
import com.ctrlvnt.rytm.utils.extractYoutubeId
import com.ctrlvnt.rytm.utils.fetchYoutubeVideoAsync
import com.ctrlvnt.rytm.utils.savePlaylistFromApi

class HomeActivity : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setContent {
                RYTMTheme {
                    HomeScreen(
                        onOpenVideo = { videoId ->
                            val existing = MainActivity.database.videoDao().getVideo(videoId)
                            if (existing != null) {
                                existing.timestamp = System.currentTimeMillis()
                                MainActivity.database.videoDao().insert(existing)
                            }
                            val fragment = YouTubePlayerSupport.newInstance(videoId, "Prev Search")
                            parentFragmentManager.beginTransaction()
                                .replace(R.id.main_activity, fragment)
                                .addToBackStack(null)
                                .commit()
                        },
                        onOpenPlaylist = { playlistName ->
                            val videos = MainActivity.database.playlisVideotDao().getPlaylistVideos(playlistName)
                            if (videos.isEmpty()) {
                                Toast.makeText(requireContext(), "This playlist is empty", Toast.LENGTH_SHORT).show()
                            } else {
                                val fragment = YouTubePlayerSupport.newInstance(videos[0].id, playlistName)
                                parentFragmentManager.beginTransaction()
                                    .replace(R.id.main_activity, fragment)
                                    .addToBackStack(null)
                                    .commit()
                            }
                        },
                        onExecuteSearch = { query ->
                            if (query.startsWith("https://")) {
                                val videoId = extractYoutubeId(query)
                                if (videoId != null) {
                                    fetchYoutubeVideoAsync(videoId) { video ->
                                        if (video != null) {
                                            video.timestamp = System.currentTimeMillis()
                                            MainActivity.database.videoDao().insert(video)
                                        }
                                    }
                                    val fragment = YouTubePlayerSupport.newInstance(videoId, "fromoutside")
                                    parentFragmentManager.beginTransaction()
                                        .replace(R.id.main_activity, fragment)
                                        .addToBackStack(null)
                                        .commit()
                                } else {
                                    val playlistId = extractPlaylistId(query)
                                    if (playlistId != null) {
                                        val fakeItem = VideoItem(
                                            kind = "youtube#playlist",
                                            id = VideoId(videoId = null, playlistId = playlistId),
                                            snippet = Snippet("", "", Thumbnails(Thumbnail(""), Thumbnail(""), Thumbnail("")))
                                        )
                                        savePlaylistFromApi(requireContext(), fakeItem)
                                    } else {
                                        Toast.makeText(requireContext(), "Not valid link", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            } else {
                                val fragment = SearchResultsFragment.newInstance(query)
                                parentFragmentManager.beginTransaction()
                                    .replace(R.id.main_activity, fragment)
                                    .addToBackStack(null)
                                    .commit()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    onOpenVideo: (String) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onExecuteSearch: (String) -> Unit
) {
    var playlists by remember { mutableStateOf(emptyList<Playlist>()) }
    var historyVideos by remember { mutableStateOf(emptyList<Video>()) }

    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }

    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    var videoToDelete by remember { mutableStateOf<VideoItem?>(null) }
    var videoForPlaylist by remember { mutableStateOf<VideoItem?>(null) }
    var showDeleteHistoryDialog by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }

    fun refreshData() {
        playlists = MainActivity.database.playlistDao().getAllPlaylists()
        historyVideos = MainActivity.database.videoDao().getAll()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshData()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val context = LocalContext.current

    if (videoForPlaylist != null) {
        AddToPlaylistDialog(
            videoItem = videoForPlaylist!!,
            onDismiss = { videoForPlaylist = null }
        )
    }

    if (showCreateDialog) {
        TextEditDialog(
            title = stringResource(R.string.add_playlist),
            hint = "Playlist Name",
            onConfirm = { name ->
                if (name.isNotBlank() && MainActivity.database.playlistDao().alreadyExist(name) == 0) {
                    MainActivity.database.playlistDao().insertPlaylist(Playlist(playlistName = name))
                    refreshData()
                    showCreateDialog = false
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    if (showImportDialog) {
        TextEditDialog(
            title = stringResource(R.string.import_popup_title),
            hint = "Link",
            confirmButtonText = "Import",
            onConfirm = { link ->
                if (link.isNotBlank()) {
                    val playlistId = extractPlaylistId(link)
                    if (playlistId != null) {
                        val fakeItem = VideoItem(
                            kind = "youtube#playlist",
                            id = VideoId(videoId = null, playlistId = playlistId),
                            snippet = Snippet("", "", Thumbnails(Thumbnail(""), Thumbnail(""), Thumbnail("")))
                        )
                        savePlaylistFromApi(context, fakeItem)
                        showImportDialog = false
                    }
                }
            },
            onDismiss = { showImportDialog = false }
        )
    }

    if (playlistToDelete != null) {
        ConfirmationDialog(
            title = stringResource(R.string.delete_confirmation_title),
            message = stringResource(R.string.delete_confirmation),
            onConfirm = {
                MainActivity.database.deletePlaylist(playlistToDelete!!)
                playlistToDelete = null
                refreshData()
            },
            onDismiss = { playlistToDelete = null }
        )
    }

    if (videoToDelete != null) {
        ConfirmationDialog(
            title = stringResource(R.string.delete_confirmation_title),
            message = stringResource(R.string.delete_confirmation),
            onConfirm = {
                videoToDelete?.id?.videoId?.let { MainActivity.database.videoDao().delete(it) }
                videoToDelete = null
                refreshData()
            },
            onDismiss = { videoToDelete = null }
        )
    }

    if (showDeleteHistoryDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.confirm_delete_history),
            message = stringResource(R.string.confirm_delete_history_message),
            confirmText = stringResource(R.string.accept),
            onConfirm = {
                MainActivity.database.deleteAllVideos()
                showDeleteHistoryDialog = false
                refreshData()
            },
            onDismiss = { showDeleteHistoryDialog = false }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            // Header: Logo & App Name
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_dark),
                    contentDescription = "Logo",
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        item {
            // Search Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(text = stringResource(R.string.placeholder)) },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (searchQuery.isNotBlank()) onExecuteSearch(searchQuery)
                        }) {
                            Icon(imageVector = Icons.Default.Search, contentDescription = "Search")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (searchQuery.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { onExecuteSearch(searchQuery) },
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Text(text = "Search", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            // Playlists Header & FAB
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.playlists).uppercase(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Box {
                    FloatingActionButton(
                        onClick = { showAddMenu = true },
                        containerColor = RedPrimary,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "Add Playlist", tint = Color.White)
                    }

                    DropdownMenu(
                        expanded = showAddMenu,
                        onDismissRequest = { showAddMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Create Playlist") },
                            onClick = {
                                showAddMenu = false
                                showCreateDialog = true
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Import Playlist") },
                            onClick = {
                                showAddMenu = false
                                showImportDialog = true
                            }
                        )
                    }
                }
            }
        }

        item {
            // Playlists Horizontal List or No Playlists Card
            if (playlists.isEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkGrey)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.you_don_t_have_already_playlist_create_the_firstone),
                            color = Color.White,
                            fontSize = 16.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { showCreateDialog = true },
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(text = "Create")
                            }
                            Button(
                                onClick = { showImportDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                                shape = RoundedCornerShape(5.dp)
                            ) {
                                Text(text = "Import", color = Color.White)
                            }
                        }
                    }
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(playlists) { playlist ->
                        PlaylistItem(
                            playlist = playlist,
                            onClick = { onOpenPlaylist(playlist.playlistName) },
                            onLongClick = { playlistToDelete = playlist }
                        )
                    }
                }
            }
        }

        item {
            // Search History Header & Clear FAB
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.prev_search).uppercase(),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                if (historyVideos.isNotEmpty()) {
                    FloatingActionButton(
                        onClick = { showDeleteHistoryDialog = true },
                        containerColor = RedPrimary,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "Clear History", tint = Color.White)
                    }
                }
            }
        }

        if (historyVideos.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.share),
                        contentDescription = "Empty History",
                        modifier = Modifier.size(140.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.empty_cronology),
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        } else {
            items(historyVideos, key = { it.id }) { video ->
                val videoItem = VideoItem(
                    kind = "youtube#video",
                    id = VideoId(video.id),
                    snippet = Snippet(
                        title = video.title,
                        channelTitle = video.channelTitle,
                        thumbnails = Thumbnails(
                            default = Thumbnail(video.thumbnailUrl),
                            medium = Thumbnail(video.thumbnailUrl),
                            high = Thumbnail(video.thumbnailUrl)
                        )
                    )
                )

                SongItem(
                    videoItem = videoItem,
                    isPinned = video.isPinned,
                    onClick = {
                        onOpenVideo(video.id)
                    },
                    onPinClick = {
                        val newPinned = !video.isPinned
                        MainActivity.database.videoDao().updatePinnedStatus(video.id, newPinned)
                        refreshData()
                    },
                    onAddToPlaylist = {
                        videoForPlaylist = videoItem
                    },
                    onLongClick = { videoToDelete = videoItem }
                )
            }
        }
    }
}