package com.example.stepsnap.models
import android.graphics.Bitmap

data class SnapItem(
    val uri: String,
    val stepCount: Int,
    val locationName: String,
    val isVideo: Boolean,
    val timestamp: String,
    val bitmap: Bitmap? = null // New field for the photo
)