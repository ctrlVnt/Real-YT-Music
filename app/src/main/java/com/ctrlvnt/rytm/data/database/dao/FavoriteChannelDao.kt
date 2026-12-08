package com.ctrlvnt.rytm.data.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ctrlvnt.rytm.data.database.entities.FavoriteChannel

@Dao
interface FavoriteChannelDao {
    @Query("SELECT * FROM favorite_channels ORDER BY channelTitle ASC")
    fun getAll(): List<FavoriteChannel>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(channel: FavoriteChannel)

    @Query("DELETE FROM favorite_channels WHERE channelId = :channelId")
    fun delete(channelId: String)

    @Query("SELECT COUNT(*) FROM favorite_channels WHERE channelId = :channelId")
    fun isFavorite(channelId: String): Int
}