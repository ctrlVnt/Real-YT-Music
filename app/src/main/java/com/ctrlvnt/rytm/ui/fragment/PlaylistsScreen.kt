package com.ctrlvnt.rytm.ui.fragment

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import coil.compose.AsyncImage
import com.ctrlvnt.rytm.R
import com.ctrlvnt.rytm.data.YouTubeApiManager
import com.ctrlvnt.rytm.data.database.entities.Playlist
import com.ctrlvnt.rytm.data.model.PlaylistItemsResponse
import com.ctrlvnt.rytm.data.model.SearchResponse
import com.ctrlvnt.rytm.data.model.VideoItem
import com.ctrlvnt.rytm.ui.MainActivity
import com.ctrlvnt.rytm.ui.components.TextEditDialog
import com.ctrlvnt.rytm.ui.theme.RYTMTheme
import com.ctrlvnt.rytm.ui.theme.RedPrimary
import com.ctrlvnt.rytm.utils.apikey.APIKEY
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

class PlaylistsScreen : Fragment() {

    companion object {
        fun newInstance() = PlaylistsScreen()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setContent {
                RYTMTheme {
                    PlaylistsFragmentContent(fragmentManager = childFragmentManager)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistsFragmentContent(
    fragmentManager: FragmentManager
) {
    val context = LocalContext.current
    val database = MainActivity.database

    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var isSearchByChannel by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var showSearchResults by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf(listOf<VideoItem>()) }
    var customPlaylists by remember { mutableStateOf(listOf<Playlist>()) }

    fun runSearch(query: String?, channelId: String?) {
        if (isLoading) return
        isLoading = true

        val geoCode = if (Locale.getDefault().language == "hi") "in" else "US"
        val queryParam = if (query.isNullOrBlank()) null else query
        val channelIdParam = if (isSearchByChannel) channelId else null

        YouTubeApiManager().searchPlaylists(
            query = queryParam,
            channelId = channelIdParam,
            apiKey = APIKEY,
            geoCode = geoCode,
            callback = object : Callback<SearchResponse> {
                override fun onFailure(call: Call<SearchResponse>, t: Throwable) {
                    isLoading = false
                    Toast.makeText(context, "Failed to search playlists", Toast.LENGTH_SHORT).show()
                }

                override fun onResponse(
                    call: Call<SearchResponse>,
                    response: Response<SearchResponse>
                ) {
                    isLoading = false
                    if (response.isSuccessful && response.body() != null) {
                        searchResults = response.body()!!.items.filter { it.id.playlistId != null }
                        showSearchResults = true
                    }
                }
            }
        )
    }

    fun refreshPlaylists() {
        customPlaylists = database.playlistDao().getAllPlaylists()
    }

    LaunchedEffect(Unit) {
        refreshPlaylists()
    }

    if (showCreateDialog) {
        TextEditDialog(
            title = "New Custom Playlist",
            hint = "Playlist Name",
            confirmButtonText = "Create",
            onConfirm = { name ->
                if (name.isNotBlank() && database.playlistDao().alreadyExist(name) == 0) {
                    database.playlistDao().insertPlaylist(Playlist(playlistName = name))
                    showCreateDialog = false
                    refreshPlaylists()
                    Toast.makeText(context, "Playlist created!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Playlist already exists", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Playlists",
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = RedPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isBlank()) {
                            showSearchResults = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            if (isSearchByChannel) "Search playlists by name or channel..."
                            else "Search playlists by name"
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (searchQuery.isNotBlank()) {
                                runSearch(searchQuery, null)
                            } else {
                                showSearchResults = false
                            }
                        }) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Black,
                        unfocusedContainerColor = Color.Black,
                        focusedBorderColor = RedPrimary,
                        unfocusedBorderColor = Color.Gray,
                        unfocusedLabelColor = Color.Gray
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isSearchByChannel,
                        onClick = {
                            isSearchByChannel = false
                            searchQuery = ""
                            showSearchResults = false
                            refreshPlaylists()
                        },
                        label = { Text("By Name") }
                    )
                    FilterChip(
                        selected = isSearchByChannel,
                        onClick = { isSearchByChannel = true },
                        label = { Text("By Channel") }
                    )
                }
            }

            if (showSearchResults) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(searchResults) { item ->
                        val thumbnail = item.snippet.thumbnails.medium?.url
                            ?: item.snippet.thumbnails.default?.url
                            ?: ""
                        val channelName = item.snippet.channelTitle
                        val playlistId = item.id.playlistId

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (playlistId != null) {
                                        loadPlaylistVideos(
                                            context = context,
                                            fragmentManager = fragmentManager,
                                            playlistId = playlistId,
                                            playlistName = item.snippet.title,
                                            toastFallback = "Failed to load playlist"
                                        )
                                    }
                                },
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AsyncImage(
                                model = thumbnail,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(100.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.snippet.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = channelName,
                                    fontSize = 14.sp,
                                    color = Color.Gray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            Toast.makeText(
                                                context,
                                                "Importing: ${item.snippet.title}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Import")
                                    }
                                }
                            }
                        }
                    }

                    if (isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Your Playlists",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    if (customPlaylists.isNotEmpty()) {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(customPlaylists) { playlist ->
                                val videos = database.playlisVideotDao()
                                    .getPlaylistVideos(playlist.playlistName)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(0.5f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (videos.isEmpty()) {
                                                Toast.makeText(context, "Empty playlist", Toast.LENGTH_SHORT).show()
                                            } else {
                                                loadPlaylistVideos(
                                                    context = context,
                                                    fragmentManager = fragmentManager,
                                                    playlistId = playlist.playlistName,
                                                    playlistName = playlist.playlistName,
                                                    toastFallback = "Failed to open playlist"
                                                )
                                            }
                                        }
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    AsyncImage(
                                        model = videos.firstOrNull()?.thumbnailUrl ?: "",
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.playlistName,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Button(
                                            onClick = {
                                                val fragment = AddToPlaylistDialogFragment()
                                                fragmentManager.beginTransaction()
                                                    .add(R.id.main_activity, fragment)
                                                    .addToBackStack(null)
                                                    .commit()
                                            },
                                            modifier = Modifier
                                                .padding(top = 8.dp)
                                                .width(120.dp)
                                        ) {
                                            Text("Add Video")
                                        }
                                    }

                                    IconButton(onClick = {
                                        database.playlistDao().deletePlaylist(playlist)
                                        Toast.makeText(context, "Playlist deleted", Toast.LENGTH_SHORT).show()
                                        refreshPlaylists()
                                    }) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = Color.Red
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "No playlists yet!",
                                    fontSize = 18.sp,
                                    color = Color.White
                                )
                                Button(
                                    onClick = { showCreateDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 32.dp)
                                ) {
                                    Text("Create Playlist")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

fun loadPlaylistVideos(
    context: Context,
    fragmentManager: FragmentManager,
    playlistId: String,
    playlistName: String,
    toastFallback: String
) {
    YouTubeApiManager().getPlaylistsVideos(
        APIKEY,
        playlistId,
        null,
        callback = object : Callback<PlaylistItemsResponse> {
            override fun onFailure(call: Call<PlaylistItemsResponse>, t: Throwable) {
                Toast.makeText(context, toastFallback, Toast.LENGTH_SHORT).show()
            }

            override fun onResponse(
                call: Call<PlaylistItemsResponse>,
                response: Response<PlaylistItemsResponse>
            ) {
                val body = response.body()
                if (body != null && body.items.isNotEmpty()) {
                    val videoId = body.items.firstOrNull()?.snippet?.resourceId?.videoId
                    if (videoId != null) {
                        val fragment = YouTubePlayerSupport.newInstance(videoId, playlistName)
                        fragmentManager.beginTransaction()
                            .replace(R.id.main_activity, fragment)
                            .addToBackStack(null)
                            .commit()
                    }
                } else {
                    Toast.makeText(context, "No videos found", Toast.LENGTH_SHORT).show()
                }
            }
        }
    )
}

class AddToPlaylistDialogFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(inflater.context).apply {
            setContent {
                RYTMTheme {
                    AlertDialog(
                        onDismissRequest = { requireActivity().onBackPressedDispatcher.onBackPressed() },
                        title = { Text("Add to Playlist") },
                        text = { Text("Please implement the full dialog with playlist list.") },
                        confirmButton = {
                            TextButton(onClick = { requireActivity().onBackPressedDispatcher.onBackPressed() }) {
                                Text("Close")
                            }
                        }
                    )
                }
            }
        }
    }
}