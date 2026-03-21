package com.example.stepsnap

import android.media.ThumbnailUtils
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.stepsnap.models.SnapItem

class SnapAdapter(private val snaps: MutableList<SnapItem>, private val onDeleteClick:(Int)->Unit) :
    RecyclerView.Adapter<SnapAdapter.ViewHolder>() {

    // This class "holds" the references to the UI inside each row
    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvLocation: TextView = view.findViewById(R.id.tv_snap_location)
        val tvSteps: TextView = view.findViewById(R.id.tv_snap_steps)
        val tvTime: TextView = view.findViewById(R.id.tv_snap_time)
        val ivSnapPreview: ImageView = view.findViewById(R.id.iv_snap_preview)
        val btnDelete: View = view.findViewById(R.id.btn_delete_snap)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // This connects the SnapAdapter to your item_snap.xml layout
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_snap, parent, false)
        return ViewHolder(view)
    }
//override fun onBindViewHolder(holder: ViewHolder, position: Int) {
//    val item = snaps[position]
//
//    holder.tvLocation.text = "📍 ${item.locationName}"
//    holder.tvSteps.text = "👟 ${item.stepCount} Steps"
//    holder.tvTime.text = item.timestamp
//
//    val uri = Uri.parse(item.uri)
//
//    if (item.isVideo) {
//        try {
//            // Android 10+ ke liye in-built thumbnail loader
//            val thumbnail = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
//                context.contentResolver.loadThumbnail(uri, Size(300, 300), null)
//            } else {
//                // Purane version ke liye
//                ThumbnailUtils.createVideoThumbnail(item.uri, MediaStore.Video.Thumbnails.MINI_KIND)
//            }
//            holder.ivSnapPreview.setImageBitmap(thumbnail)
//        } catch (e: Exception) {
//            // Agar thumbnail load na ho to koi icon dikha do
//            holder.ivSnapPreview.setImageResource(android.R.drawable.ic_media_play)
//        }
//    } else {
//        // Agar normal image hai to purana tarika
//        holder.ivSnapPreview.setImageURI(uri)
//    }
//    holder.btnDelete.setOnClickListener {
//        onDeleteClick(position)
//    }
//}

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = snaps[position]
        val context = holder.itemView.context // Context yahan se milega

        holder.tvLocation.text = "📍 ${item.locationName}"
        holder.tvSteps.text = "👟 ${item.stepCount} Steps"
        holder.tvTime.text = item.timestamp

        val uri = Uri.parse(item.uri)

        if (item.isVideo) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    // Fix: context.contentResolver aur android.util.Size use kiya
                    val thumbnail = context.contentResolver.loadThumbnail(uri, Size(300, 300), null)
                    holder.ivSnapPreview.setImageBitmap(thumbnail)
                } else {
                    // Fix: MediaStore ka pura path
                    val thumbnail = ThumbnailUtils.createVideoThumbnail(item.uri, MediaStore.Video.Thumbnails.MINI_KIND)
                    holder.ivSnapPreview.setImageBitmap(thumbnail)
                }
            } catch (e: Exception) {
                holder.ivSnapPreview.setImageResource(android.R.drawable.ic_media_play)
            }
        } else {
            holder.ivSnapPreview.setImageURI(uri)
        }

        holder.btnDelete.setOnClickListener {
            onDeleteClick(position)
        }
    }
    override fun getItemCount() = snaps.size
}