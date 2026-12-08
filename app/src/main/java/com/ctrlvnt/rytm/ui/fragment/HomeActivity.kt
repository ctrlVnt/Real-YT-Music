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
import com.ctrlvnt.rytm.ui.components.RYTMTopAppBar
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
                onExecuteSearch(link)
                showImportDialog = false
            },
            onDismiss = { showImportDialog = false }
        )
    }

    if (playlistToDelete != null) {
        ConfirmationDialog(
            title = "Delete Playlist?",
            message = "Are you sure you want to delete ${playlistToDelete?.playlistName}?",
            onConfirm = {
                MainActivity.database.playlistDao().deletePlaylist(playlistToDelete!!)
                playlistToDelete = null
                refreshData()
            },
            onDismiss = { playlistToDelete = null }
        )
    }

    if (showDeleteHistoryDialog) {
        ConfirmationDialog(
            title = "Delete All History?",
            message = "Are you sure you want to clear your entire history?",
            onConfirm = {
                MainActivity.database.deleteAllVideos()
                showDeleteHistoryDialog = false
                refreshData()
            },
            onDismiss = { showDeleteHistoryDialog = false }
        )
    }

    Scaffold(
        topBar = {
            RYTMTopAppBar(
                title = stringResource(R.string.app_name),
                navigationIcon = {
                    Image(
                        painter = painterResource(R.drawable.logo_dark),
                        contentDescription = "Logo",
                        modifier = Modifier
                            .size(36.dp)
                            .padding(start = 8.dp)
                    )
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(top = 8.dp)
                .background(MaterialTheme.colorScheme.background)
        ) {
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
                        text = "Playlists",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row {
                        IconButton(onClick = { showAddMenu = true }) {
                            Icon(Icons.Default.Add, contentDescription = "Add")
                        }
                        DropdownMenu(
                            expanded = showAddMenu,
                            onDismissRequest = { showAddMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Create Playlist") },
                                onClick = {
                                    showCreateDialog = true
                                    showAddMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Import Playlist") },
                                onClick = {
                                    showImportDialog = true
                                    showAddMenu = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "History",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(onClick = { showDeleteHistoryDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear History")
                    }
                }
            }

            items(historyVideos) { video ->
                val videoItem = VideoItem(
                    kind = "youtube#video",
                    id = VideoId(videoId = video.id, playlistId = null),
                    snippet = Snippet(
                        title = video.title,
                        channelTitle = video.channelTitle,
                        thumbnails = Thumbnails(
                            high = Thumbnail(video.thumbnailUrl),
                            medium = Thumbnail(video.thumbnailUrl),
                            default = Thumbnail(video.thumbnailUrl)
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
                    }
                )
            }
        }
    }
}
