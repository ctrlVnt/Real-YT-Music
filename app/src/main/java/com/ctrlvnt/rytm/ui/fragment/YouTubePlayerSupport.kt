package com.ctrlvnt.rytm.ui.fragment

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.preference.PreferenceManager
import com.ctrlvnt.rytm.R
import com.ctrlvnt.rytm.data.database.entities.PlaylistVideo
import com.ctrlvnt.rytm.data.database.entities.SaveMinutes
import com.ctrlvnt.rytm.data.database.entities.Video
import com.ctrlvnt.rytm.data.model.Snippet
import com.ctrlvnt.rytm.data.model.Thumbnail
import com.ctrlvnt.rytm.data.model.Thumbnails
import com.ctrlvnt.rytm.data.model.VideoId
import com.ctrlvnt.rytm.data.model.VideoItem
import com.ctrlvnt.rytm.ui.MainActivity
import com.ctrlvnt.rytm.ui.components.AddToPlaylistDialog
import com.ctrlvnt.rytm.ui.components.ConfirmationDialog
import com.ctrlvnt.rytm.ui.components.SongItem
import com.ctrlvnt.rytm.ui.components.TextEditDialog
import com.ctrlvnt.rytm.ui.theme.RYTMTheme
import com.ctrlvnt.rytm.ui.theme.RedPrimary
import com.ctrlvnt.rytm.ui.services.YouTubeNotificationService
import com.ctrlvnt.rytm.utils.fetchYoutubeVideoAsync
import com.ctrlvnt.rytm.utils.getFlagEmojiForLanguage
import com.ctrlvnt.rytm.utils.setLocale
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.YouTubePlayerCallback
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.utils.YouTubePlayerTracker
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import java.util.Locale
import kotlin.random.Random

class YouTubePlayerSupport : Fragment() {

    var isVideoPlaying: Boolean = true

    companion object {
        fun newInstance(videoId: String, playlistName: String): YouTubePlayerSupport {
            val fragment = YouTubePlayerSupport()
            val args = Bundle()
            args.putString("video_id", videoId)
            args.putString("playlist_name", playlistName)
            fragment.arguments = args
            return fragment
        }
    }

    private var activeYouTubePlayer: YouTubePlayer? = null
    private var youTubePlayerViewRef: YouTubePlayerView? = null
    private val tracker = YouTubePlayerTracker()

    private var saveMinutesHandler: Handler? = null
    private var saveMinutesRunnable: Runnable? = null
    private var exitTimer: CountDownTimer? = null

    private val notificationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.getStringExtra("ACTION_TYPE")
            when (action) {
                YouTubeNotificationService.ACTION_PAUSE -> activeYouTubePlayer?.pause()
                YouTubeNotificationService.ACTION_PLAY -> activeYouTubePlayer?.play()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val videoIdArg = arguments?.getString("video_id").orEmpty()
        val playlistTitleArg = arguments?.getString("playlist_name").orEmpty()

        (activity as? MainActivity)?.setBottomNavVisibility(false)

        return ComposeView(requireContext()).apply {
            setContent {
                RYTMTheme {
                    YouTubePlayerScreen(
                        videoId = videoIdArg,
                        playlistTitle = playlistTitleArg,
                        onBackClick = { requireActivity().supportFragmentManager.popBackStack() },
                        onPlayerReady = { player, playerView ->
                            activeYouTubePlayer = player
                            youTubePlayerViewRef = playerView
                        },
                        tracker = tracker,
                        onStartTimer = { minutes -> startExitTimer(minutes) },
                        onCancelTimer = { cancelExitTimer() }
                    )
                }
            }
        }
    }

    private fun startSaveMinutesTimer(videoId: String) {
        saveMinutesHandler = Handler(Looper.getMainLooper())
        saveMinutesRunnable = object : Runnable {
            override fun run() {
                val currentSeconds = tracker.currentSecond
                MainActivity.database.saveMinutesVideo(SaveMinutes(videoId, currentSeconds))
                MainActivity.database.updateMinutes(videoId, currentSeconds)
                saveMinutesHandler?.postDelayed(this, 10_000)
            }
        }
        saveMinutesHandler?.post(saveMinutesRunnable!!)
    }

    fun startExitTimer(minutes: Long) {
        val millis = minutes * 60 * 1000
        Toast.makeText(requireContext(), "App will close in $minutes minute(s)", Toast.LENGTH_SHORT).show()
        exitTimer = object : CountDownTimer(millis, 1000) {
            override fun onTick(millisUntilFinished: Long) {}
            override fun onFinish() { requireActivity().finish() }
        }.start()
    }

    fun cancelExitTimer() {
        exitTimer?.cancel()
        exitTimer = null
        stopSaveMinutesTimer()
    }

    private fun stopSaveMinutesTimer() {
        saveMinutesHandler?.removeCallbacks(saveMinutesRunnable!!)
        saveMinutesHandler = null
        saveMinutesRunnable = null
    }

    override fun onDestroy() {
        super.onDestroy()
        requireActivity().requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        (activity as? MainActivity)?.setBottomNavVisibility(true)
        LocalBroadcastManager.getInstance(requireContext()).unregisterReceiver(notificationReceiver)
        val intent = Intent(requireContext(), YouTubeNotificationService::class.java)
        requireActivity().window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        requireContext().stopService(intent)
        cancelExitTimer()
    }

    override fun onPause() {
        super.onPause()
        youTubePlayerViewRef?.enableBackgroundPlayback(true)
    }

    override fun onResume() {
        super.onResume()
        youTubePlayerViewRef?.enableBackgroundPlayback(false)
        requireActivity().window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }
}

@Composable
fun YouTubePlayerScreen(
    videoId: String,
    playlistTitle: String,
    onBackClick: () -> Unit,
    onPlayerReady: (YouTubePlayer, YouTubePlayerView) -> Unit,
    tracker: YouTubePlayerTracker,
    onStartTimer: (Long) -> Unit,
    onCancelTimer: () -> Unit
) {
    val context = LocalContext.current
    var isLocked by remember { mutableStateOf(false) }
    var repeatOption by remember { mutableStateOf(false) }
    var shuffleOption by remember { mutableStateOf(false) }
    var timerOption by remember { mutableStateOf(false) }

    var currentPlaylistName by remember { mutableStateOf(if (playlistTitle.isBlank()) "Prev Search" else playlistTitle) }
    var videosList by remember { mutableStateOf(emptyList<Video>()) }
    var currentPlayingIndex by remember { mutableStateOf(0) }

    var showEditDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var videoToDeleteFromPlaylist by remember { mutableStateOf<VideoItem?>(null) }
    var videoForPlaylist by remember { mutableStateOf<VideoItem?>(null) }
    var activePlayer by remember { mutableStateOf<YouTubePlayer?>(null) }

    fun ensureVideoInHistory(vId: String) {
        if (vId.isBlank()) return
        val existing = MainActivity.database.videoDao().getVideo(vId)
        if (existing != null) {
            existing.timestamp = System.currentTimeMillis()
            MainActivity.database.videoDao().insert(existing)
        } else {
            val cacheItem = MainActivity.database.cacheDao().getById(vId)
            if (cacheItem != null) {
                val video = Video(
                    id = cacheItem.videoId,
                    title = cacheItem.title,
                    channelTitle = cacheItem.channelTitle,
                    thumbnailUrl = cacheItem.thumbnailUrl,
                    timestamp = System.currentTimeMillis()
                )
                MainActivity.database.videoDao().insert(video)
            } else {
                fetchYoutubeVideoAsync(vId) { fetchedVideo ->
                    if (fetchedVideo != null) {
                        fetchedVideo.timestamp = System.currentTimeMillis()
                        MainActivity.database.videoDao().insert(fetchedVideo)
                    }
                }
            }
        }
    }

    fun loadVideos() {
        videosList = if (currentPlaylistName == "fromoutside" || currentPlaylistName == "Prev Search") {
            MainActivity.database.videoDao().getAll()
        } else {
            MainActivity.database.playlisVideotDao().getPlaylistVideos(currentPlaylistName)
        }
        val idx = videosList.indexOfFirst { it.id == videoId }
        if (idx >= 0) currentPlayingIndex = idx
    }

    LaunchedEffect(currentPlaylistName) {
        loadVideos()
    }

    if (videoForPlaylist != null) {
        AddToPlaylistDialog(
            videoItem = videoForPlaylist!!,
            onDismiss = { videoForPlaylist = null }
        )
    }

    if (showEditDialog) {
        TextEditDialog(
            title = stringResource(R.string.edit_playlist_name),
            initialText = currentPlaylistName,
            onConfirm = { newName ->
                if (newName.isNotBlank() && MainActivity.database.playlistDao().alreadyExist(newName) == 0) {
                    MainActivity.database.editPlaylistName(currentPlaylistName, newName)
                    currentPlaylistName = newName
                    showEditDialog = false
                }
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showTimerDialog) {
        TextEditDialog(
            title = stringResource(R.string.timer_title),
            hint = "Minutes",
            confirmButtonText = "Start",
            onConfirm = { minutesStr ->
                val mins = minutesStr.toLongOrNull()
                if (mins != null && mins > 0) {
                    timerOption = true
                    onStartTimer(mins)
                    showTimerDialog = false
                }
            },
            onDismiss = { showTimerDialog = false }
        )
    }

    if (videoToDeleteFromPlaylist != null) {
        ConfirmationDialog(
            title = stringResource(R.string.delete_confirmation_title),
            message = stringResource(R.string.delete_confirmation),
            onConfirm = {
                videoToDeleteFromPlaylist?.id?.videoId?.let { id ->
                    MainActivity.database.playlisVideotDao().deleteVideoFromPlaylist(currentPlaylistName, id)
                    loadVideos()
                }
                videoToDeleteFromPlaylist = null
            },
            onDismiss = { videoToDeleteFromPlaylist = null }
        )
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                }

                Text(
                    text = currentPlaylistName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row {
                    if (currentPlaylistName != "fromoutside" && currentPlaylistName != "Prev Search") {
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = "Edit Playlist", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    IconButton(onClick = { isLocked = !isLocked }) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock",
                            tint = if (isLocked) RedPrimary else MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (!isLocked) {
                // YouTube Player View Container
                AndroidView(
                    factory = { ctx ->
                        YouTubePlayerView(ctx).apply {
                            enableAutomaticInitialization = false
                            val prefs = PreferenceManager.getDefaultSharedPreferences(ctx)
                            val captions = if (prefs.getBoolean("captions_option", false)) 1 else 0
                            val options = IFramePlayerOptions.Builder(ctx)
                                .controls(1)
                                .fullscreen(1)
                                .ccLoadPolicy(captions)
                                .privacyEnhancedMode(true)
                                .build()

                            initialize(object : AbstractYouTubePlayerListener() {
                                override fun onReady(youTubePlayer: YouTubePlayer) {
                                    activePlayer = youTubePlayer
                                    youTubePlayer.addListener(tracker)
                                    onPlayerReady(youTubePlayer, this@apply)
                                    val minutes = MainActivity.database.getMinutesByVideoId(videoId)
                                    youTubePlayer.loadVideo(videoId, minutes)
                                    ensureVideoInHistory(videoId)
                                }

                                override fun onStateChange(
                                    youTubePlayer: YouTubePlayer,
                                    state: PlayerConstants.PlayerState
                                ) {
                                    if (state == PlayerConstants.PlayerState.ENDED) {
                                        if (repeatOption) {
                                            val nextId = videosList.getOrNull(currentPlayingIndex)?.id ?: videoId
                                            youTubePlayer.loadVideo(nextId, 0f)
                                            ensureVideoInHistory(nextId)
                                        } else if (shuffleOption && videosList.isNotEmpty()) {
                                            val randomIndex = Random.nextInt(0, videosList.size)
                                            currentPlayingIndex = randomIndex
                                            val nextId = videosList[randomIndex].id
                                            youTubePlayer.loadVideo(nextId, 0f)
                                            ensureVideoInHistory(nextId)
                                        } else if (videosList.isNotEmpty() && currentPlayingIndex < videosList.size - 1) {
                                            currentPlayingIndex++
                                            val nextId = videosList[currentPlayingIndex].id
                                            youTubePlayer.loadVideo(nextId, 0f)
                                            ensureVideoInHistory(nextId)
                                        }
                                    }
                                }
                            }, options)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                )

                // Control Bar (Shuffle, Repeat, Timer, Add to Playlist)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        shuffleOption = !shuffleOption
                        if (shuffleOption) repeatOption = false
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_shuffle),
                            contentDescription = "Shuffle",
                            tint = if (shuffleOption) RedPrimary else MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(onClick = {
                        repeatOption = !repeatOption
                        if (repeatOption) shuffleOption = false
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_repeat_one),
                            contentDescription = "Repeat",
                            tint = if (repeatOption) RedPrimary else MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(onClick = {
                        if (timerOption) {
                            timerOption = false
                            onCancelTimer()
                        } else {
                            showTimerDialog = true
                        }
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.timer),
                            contentDescription = "Timer",
                            tint = if (timerOption) RedPrimary else MaterialTheme.colorScheme.onBackground
                        )
                    }

                    IconButton(onClick = {
                        val currentVideo = videosList.getOrNull(currentPlayingIndex)
                        if (currentVideo != null) {
                            videoForPlaylist = VideoItem(
                                kind = "youtube#video",
                                id = VideoId(currentVideo.id),
                                snippet = Snippet(
                                    title = currentVideo.title,
                                    channelTitle = currentVideo.channelTitle,
                                    thumbnails = Thumbnails(Thumbnail(currentVideo.thumbnailUrl), Thumbnail(currentVideo.thumbnailUrl), Thumbnail(currentVideo.thumbnailUrl))
                                )
                            )
                        }
                    }) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_playlist_add_circle_24),
                            contentDescription = "Add to Playlist",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Playlist videos list
                val videoItems = videosList.map {
                    VideoItem(
                        kind = "youtube#video",
                        id = VideoId(it.id),
                        snippet = Snippet(
                            title = it.title,
                            channelTitle = it.channelTitle,
                            thumbnails = Thumbnails(Thumbnail(it.thumbnailUrl), Thumbnail(it.thumbnailUrl), Thumbnail(it.thumbnailUrl))
                        )
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(videoItems) { index, item ->
                        SongItem(
                            videoItem = item,
                            isCurrentPlaying = (index == currentPlayingIndex),
                            onClick = {
                                currentPlayingIndex = index
                                item.id.videoId?.let { vId ->
                                    activePlayer?.loadVideo(vId, 0f)
                                    ensureVideoInHistory(vId)
                                }
                            },
                            onAddToPlaylist = {
                                videoForPlaylist = item
                            },
                            onLongClick = { videoToDeleteFromPlaylist = item }
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Screen Locked",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}