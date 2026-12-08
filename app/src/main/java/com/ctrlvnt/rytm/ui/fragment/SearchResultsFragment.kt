package com.ctrlvnt.rytm.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import com.ctrlvnt.rytm.R
import com.ctrlvnt.rytm.data.YouTubeApiManager
import com.ctrlvnt.rytm.data.database.entities.Video
import com.ctrlvnt.rytm.data.model.SearchResponse
import com.ctrlvnt.rytm.data.model.VideoItem
import com.ctrlvnt.rytm.ui.MainActivity
import com.ctrlvnt.rytm.ui.components.AddToPlaylistDialog
import com.ctrlvnt.rytm.ui.components.SongItem
import com.ctrlvnt.rytm.ui.theme.RYTMTheme
import com.ctrlvnt.rytm.utils.apikey.APIKEY
import com.ctrlvnt.rytm.utils.savePlaylistFromApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.util.Locale

class SearchResultsFragment : Fragment() {

    companion object {
        private const val ARG_QUERY = "query"

        fun newInstance(query: String): SearchResultsFragment {
            val fragment = SearchResultsFragment()
            val args = Bundle()
            args.putString(ARG_QUERY, query)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val query = arguments?.getString(ARG_QUERY).orEmpty()

        return ComposeView(requireContext()).apply {
            setContent {
                RYTMTheme {
                    SearchResultsScreen(
                        query = query,
                        onBackClick = { parentFragmentManager.popBackStack() },
                        onItemClick = { videoItem ->
                            if (videoItem.id.videoId != null) {
                                val videoIdStr = videoItem.id.videoId
                                val videoToSave = Video(
                                    id = videoIdStr,
                                    title = videoItem.snippet.title,
                                    channelTitle = videoItem.snippet.channelTitle,
                                    thumbnailUrl = videoItem.snippet.thumbnails.high?.url
                                        ?: videoItem.snippet.thumbnails.medium?.url
                                        ?: videoItem.snippet.thumbnails.default?.url ?: "",
                                    timestamp = System.currentTimeMillis()
                                )
                                CoroutineScope(Dispatchers.IO).launch {
                                    MainActivity.database.videoDao().insert(videoToSave)
                                }

                                val fragment = YouTubePlayerSupport.newInstance(videoIdStr, "Prev Search")
                                parentFragmentManager.beginTransaction()
                                    .replace(R.id.main_activity, fragment)
                                    .addToBackStack(null)
                                    .commit()
                            } else if (videoItem.id.playlistId != null) {
                                savePlaylistFromApi(requireContext(), videoItem)
                            }
                        },
                        onAddToQueue = { videoItem ->
                            videoItem.id.videoId?.let { videoIdStr ->
                                val videoToQueue = Video(
                                    id = videoIdStr,
                                    title = videoItem.snippet.title,
                                    channelTitle = videoItem.snippet.channelTitle,
                                    thumbnailUrl = videoItem.snippet.thumbnails.high?.url
                                        ?: videoItem.snippet.thumbnails.medium?.url
                                        ?: videoItem.snippet.thumbnails.default?.url ?: "",
                                    timestamp = System.currentTimeMillis()
                                )
                                CoroutineScope(Dispatchers.IO).launch {
                                    MainActivity.database.videoDao().insert(videoToQueue)
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(requireContext(), "Added to the queue!", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchResultsScreen(
    query: String,
    onBackClick: () -> Unit,
    onItemClick: (VideoItem) -> Unit,
    onAddToQueue: (VideoItem) -> Unit
) {
    var searchResults by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var videoForPlaylist by remember { mutableStateOf<VideoItem?>(null) }

    if (videoForPlaylist != null) {
        AddToPlaylistDialog(
            videoItem = videoForPlaylist!!,
            onDismiss = { videoForPlaylist = null }
        )
    }

    LaunchedEffect(query) {
        if (query.isNotBlank()) {
            val apiManager = YouTubeApiManager()
            val locale = Locale.getDefault()
            var country = locale.country
            if (locale.language == "en") country = "us"
            else if (locale.language == "hi") country = "in"

            apiManager.searchVideos(query, APIKEY, country, object : Callback<SearchResponse> {
                override fun onResponse(call: Call<SearchResponse>, response: Response<SearchResponse>) {
                    isLoading = false
                    if (response.isSuccessful) {
                        val videos = response.body()?.items ?: emptyList()
                        searchResults = videos.map { VideoItem(it.kind, it.id, it.snippet) }
                    }
                }

                override fun onFailure(call: Call<SearchResponse>, t: Throwable) {
                    isLoading = false
                }
            })
        } else {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Search: $query") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (searchResults.isEmpty()) {
                Text(
                    text = "No results found",
                    fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(searchResults) { item ->
                        SongItem(
                            videoItem = item,
                            onClick = { onItemClick(item) },
                            onAddToPlaylist = { videoForPlaylist = item },
                            onAddToQueue = { onAddToQueue(item) }
                        )
                    }
                }
            }
        }
    }
}