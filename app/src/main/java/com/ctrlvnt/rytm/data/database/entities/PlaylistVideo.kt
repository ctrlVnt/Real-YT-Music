package com.ctrlvnt.rytm.data.database.entities

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "playlistvideo",
    primaryKeys = ["playlistName", "videoId"],
    foreignKeys = [
        ForeignKey(
            entity = Playlist::class,
            parentColumns = ["playlistName"],
            childColumns = ["playlistName"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class PlaylistVideo(
    var playlistName: String,
    var videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val position: Int
)
