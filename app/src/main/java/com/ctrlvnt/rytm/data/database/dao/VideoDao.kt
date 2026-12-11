package com.ctrlvnt.rytm.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ctrlvnt.rytm.data.database.entities.Video

@Dao
interface VideoDao {
    @Query("SELECT * FROM videos ORDER BY isPinned DESC, timestamp DESC")
    fun getAll(): MutableList<Video>

    @Query("SELECT * FROM videos WHERE id = :videoId")
    fun getVideo(videoId: String): Video?

    @Query("SELECT id FROM videos WHERE isPinned = 1")
    fun getPinnedVideoIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(yourEntity: Video)

    @Query("UPDATE videos SET isPinned = :isPinned WHERE id = :videoId")
    fun updatePinnedStatus(videoId: String, isPinned: Boolean)

    @Query("DELETE FROM videos WHERE id = :videoId")
    fun delete(videoId: String)

    @Query("DELETE FROM videos")
    fun deleteAll()

    @Query("SELECT COUNT(*) FROM videos WHERE id = :videoId")
    fun alreadyExist(videoId: String): Int
}