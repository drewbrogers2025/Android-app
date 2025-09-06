package com.example.myapplication.ui.files.adapter

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import com.example.myapplication.R
import com.example.myapplication.databinding.ItemFileBinding
import com.example.myapplication.ui.files.model.DriveFile
import com.example.myapplication.ui.files.model.FileType

class FileAdapter(
    private val onFileClick: (DriveFile) -> Unit,
    private val onMoreClick: (DriveFile) -> Unit
) : ListAdapter<DriveFile, FileAdapter.FileViewHolder>(FileDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FileViewHolder {
        val binding = ItemFileBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return FileViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: FileViewHolder, position: Int) {
        holder.bind(getItem(position))

        // Add entrance animation
        holder.itemView.alpha = 0f
        holder.itemView.translationY = 50f

        val fadeIn = ObjectAnimator.ofFloat(holder.itemView, "alpha", 0f, 1f)
        val slideUp = ObjectAnimator.ofFloat(holder.itemView, "translationY", 50f, 0f)

        val animatorSet = AnimatorSet()
        animatorSet.playTogether(fadeIn, slideUp)
        animatorSet.duration = 300
        animatorSet.startDelay = (position * 50).toLong() // Stagger animation
        animatorSet.interpolator = DecelerateInterpolator()
        animatorSet.start()
    }
    
    inner class FileViewHolder(
        private val binding: ItemFileBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(file: DriveFile) {
            binding.fileName.text = file.name
            binding.fileType.text = getFileTypeDescription(file.fileType)
            binding.fileSize.text = file.formattedSize
            binding.fileDate.text = file.formattedModifiedTime
            
            // Set file icon based on type
            setFileIcon(file)
            
            // Set click listeners with touch feedback
            binding.root.setOnClickListener { view ->
                // Add touch animation
                val scaleDown = ObjectAnimator.ofFloat(view, "scaleX", 1f, 0.95f)
                val scaleDownY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 0.95f)
                val scaleUp = ObjectAnimator.ofFloat(view, "scaleX", 0.95f, 1f)
                val scaleUpY = ObjectAnimator.ofFloat(view, "scaleY", 0.95f, 1f)

                val scaleDownSet = AnimatorSet()
                scaleDownSet.playTogether(scaleDown, scaleDownY)
                scaleDownSet.duration = 100

                val scaleUpSet = AnimatorSet()
                scaleUpSet.playTogether(scaleUp, scaleUpY)
                scaleUpSet.duration = 100

                scaleDownSet.addListener(object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {
                        scaleUpSet.start()
                        onFileClick(file)
                    }
                })

                scaleDownSet.start()
            }

            binding.btnMore.setOnClickListener {
                onMoreClick(file)
            }
            
            // Load thumbnail if available with rounded corners
            if (file.thumbnailUrl != null) {
                val requestOptions = RequestOptions()
                    .transform(RoundedCorners(16))
                    .placeholder(getFileIconResource(file.fileType))
                    .error(getFileIconResource(file.fileType))

                Glide.with(binding.fileIcon.context)
                    .load(file.thumbnailUrl)
                    .apply(requestOptions)
                    .into(binding.fileIcon)
            }
        }
        
        private fun setFileIcon(file: DriveFile) {
            val iconResource = getFileIconResource(file.fileType)
            val iconColor = getFileIconColor(file.fileType)
            
            binding.fileIcon.setImageResource(iconResource)
            binding.fileIcon.setColorFilter(
                ContextCompat.getColor(binding.root.context, iconColor)
            )
        }
        
        private fun getFileIconResource(fileType: FileType): Int {
            return when (fileType) {
                FileType.FOLDER -> R.drawable.ic_folder
                FileType.DOCUMENT -> R.drawable.ic_file_document
                FileType.IMAGE -> R.drawable.ic_file_image
                FileType.VIDEO -> R.drawable.ic_file_video
                FileType.AUDIO -> R.drawable.ic_file_audio
                FileType.UNKNOWN -> R.drawable.ic_file_unknown
            }
        }
        
        private fun getFileIconColor(fileType: FileType): Int {
            return when (fileType) {
                FileType.FOLDER -> R.color.file_folder
                FileType.DOCUMENT -> R.color.file_document
                FileType.IMAGE -> R.color.file_image
                FileType.VIDEO -> R.color.file_video
                FileType.AUDIO -> R.color.file_audio
                FileType.UNKNOWN -> R.color.file_unknown
            }
        }
        
        private fun getFileTypeDescription(fileType: FileType): String {
            return when (fileType) {
                FileType.FOLDER -> binding.root.context.getString(R.string.file_type_folder)
                FileType.DOCUMENT -> binding.root.context.getString(R.string.file_type_document)
                FileType.IMAGE -> binding.root.context.getString(R.string.file_type_image)
                FileType.VIDEO -> binding.root.context.getString(R.string.file_type_video)
                FileType.AUDIO -> binding.root.context.getString(R.string.file_type_audio)
                FileType.UNKNOWN -> binding.root.context.getString(R.string.file_type_unknown)
            }
        }
    }
    
    private class FileDiffCallback : DiffUtil.ItemCallback<DriveFile>() {
        override fun areItemsTheSame(oldItem: DriveFile, newItem: DriveFile): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: DriveFile, newItem: DriveFile): Boolean {
            return oldItem == newItem
        }
    }
}
