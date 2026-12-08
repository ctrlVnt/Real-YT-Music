package com.ctrlvnt.rytm.data

import com.ctrlvnt.rytm.data.model.PlaylistItemsResponse
import com.ctrlvnt.rytm.data.model.PlaylistMetadataResponse
import com.ctrlvnt.rytm.data.model.SearchResponse
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

interface YouTubeApiService {
    @GET("search")
    fun searchVideos(
        @Query("key") apiKey: String,
        @Query("q") query: String,
        @Query("regionCode") regionCode: String,
        @Query("part") part: String = "snippet",
        @Query("maxResults") maxResults: Int = 20,
        @Query("type") type: String = "video,playlist"
    ): Call<SearchResponse>

    @GET("search")
    fun searchPlaylists(
        @Query("key") apiKey: String,
        @Query("q") query: String? = null,
        @Query("channelId") channelId: String? = null,
        @Query("regionCode") regionCode: String = "US",
        @Query("part") part: String = "snippet",
        @Query("maxResults") maxResults: Int = 25,
        @Query("type") type: String = "playlist"
    ): Call<SearchResponse>

    @GET("playlistItems")
    fun getPlaylistItems(
        @Query("key") apiKey: String,
        @Query("playlistId") playlistId: String,
        @Query("part") part: String = "snippet",
        @Query("maxResults") maxResults: Int = 50,
        @Query("pageToken") pageToken: String? = null
    ): Call<PlaylistItemsResponse>

    @GET("playlists")
    fun getPlaylistInfo(
        @Query("key") apiKey: String,
        @Query("id") playlistId: String,
        @Query("part") part: String = "snippet"
    ): Call<PlaylistMetadataResponse>
}