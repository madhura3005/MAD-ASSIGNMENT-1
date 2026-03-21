package com.example.stepsnap

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.stepsnap.data.LocationHelper
import com.example.stepsnap.models.SnapItem
import com.example.stepsnap.utils.Constants
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var recyclerView: RecyclerView
    private val snapList = mutableListOf<SnapItem>()
    private lateinit var adapter: SnapAdapter
    private lateinit var progressCircle: CircularProgressIndicator
    private lateinit var stepCountText: TextView

    private var sensorManager: SensorManager? = null
    private var accelSensor: Sensor? = null
    private var currentSteps = 0
    private var isDialogShowing = false
    private var lastShakeTime: Long = 0

    // Receiver to get steps from StepService
    private val stepReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            currentSteps = intent?.getIntExtra("steps", 0) ?: currentSteps
            updateUI()
        }
    }
    private var mediaUri: Uri? = null // Ye variable yaad rakhega ki file kahan save hui

    private fun createMediaUri(isVideo: Boolean): Uri? {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = if (isVideo) "VID_$timeStamp.mp4" else "IMG_$timeStamp.jpg"

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, if (isVideo) "video/mp4" else "image/jpeg")
            // Gallery mein "StepSnap" naam ka alag folder ban jayega
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/StepSnap")
        }

        val collection = if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        else MediaStore.Images.Media.EXTERNAL_CONTENT_URI

        return contentResolver.insert(collection, contentValues)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize UI
        progressCircle = findViewById(R.id.stats_progress_circle)
        stepCountText = findViewById(R.id.tv_step_count)
        recyclerView = findViewById(R.id.rv_memories)



        adapter = SnapAdapter(snapList) { position ->
            showDeleteDialog(position)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        // ... inside onCreate, after setting up RecyclerView
        val fabCamera: View = findViewById(R.id.fab_camera)
        fabCamera.setOnClickListener {
            showMediaSelectionDialog() // Wahi purana dialog khulega
        }

        // 1. Load saved photos from SharedPreferences
        loadListFromPrefs()

        // 2. Start Foreground Service for steps
        val serviceIntent = Intent(this, StepService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }

        // 3. Register Receiver for Step Updates
        val filter = IntentFilter("STEP_UPDATE")
        ContextCompat.registerReceiver(this, stepReceiver, filter, ContextCompat.RECEIVER_EXPORTED)

        // 4. Sensors for Shake Detection
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        checkAndRequestPermissions()
    }

    private fun checkAndRequestPermissions() {
        val permissions = mutableListOf(
            Manifest.permission.CAMERA,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) permissions.add(Manifest.permission.ACTIVITY_RECOGNITION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) permissions.add(Manifest.permission.POST_NOTIFICATIONS)

        ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 100)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            val gForce = sqrt((event.values[0] * event.values[0] + event.values[1] * event.values[1] + event.values[2] * event.values[2]).toDouble()) / SensorManager.GRAVITY_EARTH
            if (gForce > Constants.SHAKE_THRESHOLD) {
                val currentTime = System.currentTimeMillis()
                if (!isDialogShowing && (currentTime - lastShakeTime > 2000)) {
                    lastShakeTime = currentTime
                    isDialogShowing = true
                    showMediaSelectionDialog()
                }
            }
        }
    }

    private fun showMediaSelectionDialog() {
        val options = arrayOf("Take Photo", "Record Video")
        AlertDialog.Builder(this)
            .setTitle("StepSnap Moment")
            .setItems(options) { _, which ->
                isDialogShowing = false
//                val action = if (which == 0) MediaStore.ACTION_IMAGE_CAPTURE else MediaStore.ACTION_VIDEO_CAPTURE
//                val code = if (which == 0) Constants.REQUEST_CODE_IMAGE else Constants.REQUEST_CODE_VIDEO
//                startActivityForResult(Intent(action), code)
                val isVideo = (which == 1)

                // 1. Pehle Gallery mein jagah banao
                mediaUri = createMediaUri(isVideo)

                val action = if (isVideo) MediaStore.ACTION_VIDEO_CAPTURE else MediaStore.ACTION_IMAGE_CAPTURE
                val intent = Intent(action)

                // 2. Camera ko asli file path pass karo (Yahi HD quality ki key hai!)
                intent.putExtra(MediaStore.EXTRA_OUTPUT, mediaUri)

                startActivityForResult(intent, if (isVideo) Constants.REQUEST_CODE_VIDEO else Constants.REQUEST_CODE_IMAGE)
            }
            .setOnCancelListener { isDialogShowing = false }
            .show()
    }


override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
    super.onActivityResult(requestCode, resultCode, data)
    if (requestCode == 200 && resultCode == RESULT_OK) { loadListFromPrefs(); return }
    if (resultCode == RESULT_OK) {
        // Hamari asli HD file yahan save ho chuki hai
        val currentUri = mediaUri ?: return

        LocationHelper(this).getSnapLocation { city ->
            val fullDateTime = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(
                Date()
            )

            val newSnap = SnapItem(
                uri = currentUri.toString(), // Future mein delete karne ke kaam aayega
                stepCount = currentSteps,
                locationName = "$city • $fullDateTime",
                isVideo = (requestCode == Constants.REQUEST_CODE_VIDEO),
                timestamp = fullDateTime,
                bitmap = null
            )

            snapList.add(0, newSnap)
            saveListToPrefs()
            runOnUiThread {
                adapter.notifyItemInserted(0)
                recyclerView.scrollToPosition(0)
            }
        }
    }
}

    private fun saveImageToGallery(bitmap: Bitmap): String {
        val filename = "Snap_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/StepSnap")
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        uri?.let {
            contentResolver.openOutputStream(it).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out!!)
            }
        }
        return uri.toString()
    }

    private fun saveListToPrefs() {
        val json = Gson().toJson(snapList)
        getSharedPreferences("StepSnapPrefs", MODE_PRIVATE).edit().putString("media_list", json).apply()
    }

    private fun loadListFromPrefs() {
        val json = getSharedPreferences("StepSnapPrefs", MODE_PRIVATE).getString("media_list", null)
        if (json != null) {
            val type = object : TypeToken<MutableList<SnapItem>>() {}.type
            val allitems: MutableList<SnapItem> = Gson().fromJson(json, type)
            val existingItems=allitems.filter{item->
                try{
                    contentResolver.openFileDescriptor(Uri.parse(item.uri),"r")?.close()
                    true
                }catch (e: Exception){false}
            }
            snapList.clear()
            snapList.addAll(existingItems)
            saveListToPrefs()
            adapter.notifyDataSetChanged()
        }
    }

    private fun updateUI() {
        runOnUiThread {
            stepCountText.text = currentSteps.toString()
            val progress = (currentSteps.toFloat() / Constants.STEP_GOAL * 100).toInt()
            progressCircle.setProgress(progress.coerceAtMost(100), true)
        }
    }

    override fun onResume() {
        super.onResume()
        loadListFromPrefs()
        accelSensor?.let { sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }

    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        try { unregisterReceiver(stepReceiver) } catch (e: Exception) {}
    }private fun showDeleteDialog(position: Int) {
        AlertDialog.Builder(this)
            .setTitle("Delete Memory?")
            .setMessage("Are you sure you want to delete this photo from the app and Gallery?")
            .setPositiveButton("Delete") { _, _ ->
                deleteMedia(position)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

//private fun deleteMedia(position: Int) {
//    val item = snapList[position]
//    val uri = Uri.parse(item.uri)
//
//    AlertDialog.Builder(this)
//        .setTitle("Delete Memory?")
//        .setMessage("This photo/video will be permanently delete from Gallery.")
//        .setPositiveButton("Delete") { _, _ ->
//            try {
//                // Ye line Gallery se file uda degi
//                contentResolver.delete(uri, null, null)
//
//                // App ki list se hatao
//                snapList.removeAt(position)
//                saveListToPrefs()
//                adapter.notifyItemRemoved(position)
//                Toast.makeText(this, "Deleted from Gallery!", Toast.LENGTH_SHORT).show()
//            } catch (e: Exception) {
//                // Agar Android 10+ permission maange
//                Toast.makeText(this, "Permission required to delete", Toast.LENGTH_SHORT).show()
//            }
//        }
//        .setNegativeButton("Cancel", null)
//        .show()
//}
//
private fun deleteMedia(position: Int) {
    val item = snapList[position]
    val uri = Uri.parse(item.uri)

    AlertDialog.Builder(this)
        .setTitle("Delete Memory?")
        .setMessage("This photo/video will be permanently deleted from Gallery.")
        .setPositiveButton("Delete") { _, _ ->
            try {
                // Pehle delete karne ki koshish
                val deleted = contentResolver.delete(uri, null, null)

                // Agar bina error ke delete ho gaya
                if (deleted > 0) {
                    snapList.removeAt(position)
                    saveListToPrefs()
                    adapter.notifyItemRemoved(position)
                    Toast.makeText(this, "Deleted from Gallery!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: SecurityException) {
                // Agar system ne permission maangi (Android 10+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val intentSender = (e as? RecoverableSecurityException)?.userAction?.actionIntent?.intentSender
                    intentSender?.let {
                        // Isse system ka "Allow StepSnap to delete?" popup aayega
                        startIntentSenderForResult(it, 200, null, 0, 0, 0)
                    }
                } else {
                    Toast.makeText(this, "Permission required", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
        .setNegativeButton("Cancel", null)
        .show()
}
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}
}