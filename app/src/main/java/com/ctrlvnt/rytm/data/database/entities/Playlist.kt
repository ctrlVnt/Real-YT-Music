package com.ctrlvnt.rytm.data.database.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "playlist",
    indices = [Index(value = ["playlistName"], unique = true)]
)
data class Playlist(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    var playlistName: String
)