package com.ctrlvnt.rytm.ui.components

import android.text.Html
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ctrlvnt.rytm.R
import com.ctrlvnt.rytm.data.model.VideoItem
import com.ctrlvnt.rytm.ui.theme.RedPrimary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongItem(
    videoItem: VideoItem,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onAddToQueue: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    onPinClick: (() -> Unit)? = null,
    isPinned: Boolean = false,
    isCurrentPlaying: Boolean = false,
    textColor: Color = Color.Unspecified
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val thumbnailUrl = videoItem.snippet.thumbnails.high?.url
                ?: videoItem.snippet.thumbnails.medium?.url
                ?: videoItem.snippet.thumbnails.default?.url.orEmpty()

            AsyncImage(
                model = thumbnailUrl,
                contentDescription = videoItem.snippet.title,
                modifier = Modifier
                    .width(100.dp)
                    .height(56.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                val decodedTitle = Html.fromHtml(videoItem.snippet.title, Html.FROM_HTML_MODE_LEGACY).toString()
                val decodedChannel = Html.fromHtml(videoItem.snippet.channelTitle, Html.FROM_HTML_MODE_LEGACY).toString()

                Text(
                    text = decodedTitle,
                    fontSize = 16.sp,
                    fontWeight = if (isCurrentPlaying) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (textColor != Color.Unspecified) textColor else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = decodedChannel,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (videoItem.id.videoId == null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { },
                        colors = ButtonDefaults.buttonColors(containerColor = RedPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Text(text = "Playlist", fontSize = 12.sp, color = Color.White)
                    }
                }
            }

            if (onPinClick != null) {
                IconButton(onClick = onPinClick) {
                    Icon(
                        painter = painterResource(if (isPinned) R.drawable.baseline_pin else R.drawable.baseline_pin_outlined),
                        contentDescription = if (isPinned) "Unpin" else "Pin",
                        tint = if (isPinned) RedPrimary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            if (onAddToPlaylist != null && videoItem.id.videoId != null) {
                IconButton(onClick = onAddToPlaylist) {
                    Icon(
                        painter = painterResource(R.drawable.baseline_playlist_add_circle_24),
                        contentDescription = "Add to Playlist",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (onAddToQueue != null) {
                IconButton(onClick = onAddToQueue) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add to Queue",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}