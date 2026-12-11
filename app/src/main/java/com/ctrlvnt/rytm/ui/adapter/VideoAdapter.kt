package com.ctrlvnt.rytm.ui.adapter

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.text.Html
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.ctrlvnt.rytm.R
import com.ctrlvnt.rytm.data.database.entities.Video
import com.ctrlvnt.rytm.data.model.VideoItem
import com.ctrlvnt.rytm.ui.MainActivity
import com.ctrlvnt.rytm.ui.fragment.YouTubePlayerSupport
import com.ctrlvnt.rytm.utils.savePlaylistFromApi
import java.util.Collections

class VideoAdapter(
    private val videoList: List<VideoItem>,
    private val onItemLongClick: ((VideoItem) -> Unit)? = null,
    private val currentFragmentTag: String,
    private val blackText: Boolean = false,
    private val pinnedVideoIds: Set<String> = emptySet()
) : RecyclerView.Adapter<VideoAdapter.VideoViewHolder>() {

    private var branoInRiproduzionePosition: Int? = null

    var onAddToQueueClickListener: ((VideoItem) -> Unit)? = null

    fun setBranoInRiproduzionePosition(position: Int?) {
        branoInRiproduzionePosition = position
        notifyDataSetChanged()
    }

    interface OnItemClickListener {
        fun onItemClick(videoItem: VideoItem)
    }

    private var onItemClickListener: OnItemClickListener? = null

    private var onPlaybackClickListener: OnPlaybackClickListener? = null
    fun setOnPlaybackClickListener(listener: OnPlaybackClickListener) {
        this.onPlaybackClickListener = listener
    }

    interface OnPlaybackClickListener {
        fun onPlaybackClick(videoItem: VideoItem)
    }

    inner class VideoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val videoTitle: TextView = itemView.findViewById(R.id.video_title)
        val channelTitle: TextView = itemView.findViewById(R.id.channel_title)
        val isPlaylist: com.google.android.material.button.MaterialButton =
            itemView.findViewById(R.id.isPlaylist)
        val videoThumbnail: ImageView = itemView.findViewById(R.id.video_thumbnail)
        val btnAddToQueue: ImageButton = itemView.findViewById(R.id.btn_add_to_queue)
        val pinIcon: ImageView = itemView.findViewById(R.id.pin_icon)

        init {
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    onItemClickListener?.onItemClick(videoList[position])
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VideoViewHolder {
        val itemView = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_song, parent, false)
        return VideoViewHolder(itemView)
    }

    override fun onBindViewHolder(
        holder: VideoViewHolder,
        @SuppressLint("RecyclerView") position: Int
    ) {
        val currentItem = videoList[position]

        holder.videoTitle.text =
            Html.fromHtml(currentItem.snippet.title, Html.FROM_HTML_MODE_LEGACY).toString()
        holder.channelTitle.text =
            Html.fromHtml(currentItem.snippet.channelTitle, Html.FROM_HTML_MODE_LEGACY).toString()

        if (currentItem.id.videoId == null) {
            holder.isPlaylist.visibility = View.VISIBLE
        } else {
            holder.isPlaylist.visibility = View.GONE
        }

        if (position == branoInRiproduzionePosition) {
            holder.videoTitle.setTypeface(null, Typeface.BOLD)
        } else {
            holder.videoTitle.setTypeface(null, Typeface.NORMAL)
        }

        Glide.with(holder.videoThumbnail.context)
            .load(currentItem.snippet.thumbnails.medium?.url)
            .into(holder.videoThumbnail)

        val isPinned = currentItem.id.videoId != null && pinnedVideoIds.contains(currentItem.id.videoId)
        if (isPinned) {
            holder.pinIcon.visibility = View.VISIBLE
        } else {
            holder.pinIcon.visibility = View.GONE
        }

        if (currentFragmentTag == "search" && currentItem.id.videoId != null) {
            holder.btnAddToQueue.visibility = View.VISIBLE
            holder.btnAddToQueue.setOnClickListener {
                onAddToQueueClickListener?.invoke(currentItem)
            }
        } else {
            holder.btnAddToQueue.visibility = View.GONE
        }

        if (currentFragmentTag == "home" || currentFragmentTag == "search") {
            holder.itemView.setOnClickListener {
                if (currentItem.id.videoId == null) {
                    savePlaylistFromApi(holder.itemView.context, currentItem)
                } else {
                    val videoId = videoList[position].id.videoId.toString()
                    val existingVideo = MainActivity.database.videoDao().getVideo(videoId)
                    val wasPinned = existingVideo?.isPinned ?: false

                    val video = Video(
                        id = videoId,
                        title = videoList[position].snippet.title,
                        channelTitle = videoList[position].snippet.channelTitle,
                        thumbnailUrl = videoList[position].snippet.thumbnails.medium?.url ?: "",
                        timestamp = System.currentTimeMillis(),
                        isPinned = wasPinned
                    )
                    MainActivity.database.insertVideo(video)

                    val fragment = YouTubePlayerSupport.newInstance(
                        videoId,
                        ""
                    )
                    (holder.itemView.context as AppCompatActivity).supportFragmentManager.beginTransaction()
                        .setCustomAnimations(R.anim.fade, 0, R.anim.fade, 0)
                        .replace(R.id.main_activity, fragment)
                        .addToBackStack(null)
                        .commit()
                }
            }
        } else {
            holder.itemView.setOnClickListener {
                branoInRiproduzionePosition = position
                notifyDataSetChanged()
                onPlaybackClickListener?.onPlaybackClick(videoList[position])
            }
        }

        holder.itemView.setOnLongClickListener {
            onItemLongClick?.invoke(currentItem)
            true
        }
    }

    override fun getItemCount() = videoList.size

    fun moveItem(from: Int, to: Int) {
        if (from < to) {
            for (i in from until to) {
                Collections.swap(videoList, i, i + 1)
            }
        } else {
            for (i in from downTo to + 1) {
                Collections.swap(videoList, i, i - 1)
            }
        }
        notifyItemMoved(from, to)
    }

    fun getItemAt(position: Int): VideoItem {
        return videoList[position]
    }
}