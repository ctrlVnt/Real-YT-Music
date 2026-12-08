package com.ctrlvnt.rytm.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ctrlvnt.rytm.data.database.entities.PlaylistVideo
import com.ctrlvnt.rytm.data.database.entities.Video

@Dao
interface PlaylistVideoDao {

    @Query("SELECT videoId AS id, title, channelTitle, thumbnailUrl, 0 AS timestamp, 0 AS isPinned FROM playlistvideo WHERE playlistName = :playlistName ORDER BY position ASC")
    fun getPlaylistVideos(playlistName: String): MutableList<Video>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertVideos(videos: List<PlaylistVideo>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertVideoToPlaylist(playlistVideo: PlaylistVideo)

    @Query("DELETE FROM playlistvideo WHERE playlistName = :playlistName")
    fun deletePlaylistVideos(playlistName: String)

    @Query("DELETE FROM playlistvideo WHERE playlistName = :playlistName AND videoId = :video")
    fun deleteVideoFromPlaylist(playlistName: String, video: String)

    @Query("UPDATE playlistvideo SET playlistName = :newName WHERE playlistName = :oldName")
    fun updatePlaylistName(oldName: String, newName: String)

    @Query("SELECT COUNT(*) FROM playlistvideo WHERE playlistName = :playlistName AND videoId = :video")
    fun alreadyExist(playlistName: String, video: String): Int

    @Query("UPDATE playlistvideo SET position = :newPosition WHERE playlistName = :playlistName AND videoId = :videoId")
    fun updateVideoPosition(playlistName: String, videoId: String, newPosition: Int)

    @Query("SELECT MAX(position) FROM playlistvideo WHERE playlistName = :playlistName")
    fun getMaxPosition(playlistName: String): Int?
}