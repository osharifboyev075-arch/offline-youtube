package uz.offlineyoutube

import android.Manifest
import android.app.Activity
import android.content.ContentUris
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.VideoView
import android.widget.Toast

class MainActivity : Activity() {
    private val videos = mutableListOf<Pair<String, Uri>>()
    private lateinit var list: ListView
    private lateinit var player: VideoView
    private lateinit var empty: TextView
    private val requestCode = 41

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildScreen()
        if (hasPermission()) loadVideos() else requestVideoPermission()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 28, 20, 16)
            setBackgroundColor(0xFF101116.toInt())
        }
        val title = TextView(this).apply {
            text = "▶  Offline YouTube"
            textSize = 25f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 8, 0, 18)
        }
        val subtitle = TextView(this).apply {
            text = "Telefoningizdagi videolar — internetsiz"
            textSize = 14f
            setTextColor(0xFFB8BBC6.toInt())
            setPadding(0, 0, 0, 14)
        }
        player = VideoView(this).apply {
            setBackgroundColor(0xFF000000.toInt())
            visibility = VideoView.GONE
        }
        empty = TextView(this).apply {
            text = "Hozircha video topilmadi. Telefoningizga video saqlang."
            textSize = 16f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(12, 24, 12, 24)
        }
        list = ListView(this).apply {
            dividerHeight = 1
            setBackgroundColor(0xFF1B1D25.toInt())
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(player, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 220
        ).apply { bottomMargin = 14 })
        root.addView(empty, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        root.addView(list, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        list.setOnItemClickListener { _, _, position, _ -> playVideo(position) }
    }

    private fun hasPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= 33)
            Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestVideoPermission() {
        val permission = if (Build.VERSION.SDK_INT >= 33)
            Manifest.permission.READ_MEDIA_VIDEO else Manifest.permission.READ_EXTERNAL_STORAGE
        requestPermissions(arrayOf(permission), requestCode)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            loadVideos()
        } else {
            Toast.makeText(this, "Videolarni ko‘rish uchun ruxsat kerak", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadVideos() {
        videos.clear()
        val collection = if (Build.VERSION.SDK_INT >= 29)
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        else MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME
        )
        val sort = "${MediaStore.Video.Media.DATE_ADDED} DESC"
        val cursor: Cursor? = contentResolver.query(collection, projection, null, null, sort)
        cursor?.use {
            val idColumn = it.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameColumn = it.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            while (it.moveToNext()) {
                val id = it.getLong(idColumn)
                val name = it.getString(nameColumn) ?: "Video"
                videos.add(name to ContentUris.withAppendedId(collection, id))
            }
        }
        list.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1,
            videos.map { "▶  ${it.first}" }).also {
            it.setDropDownViewResource(android.R.layout.simple_list_item_1)
        }
        empty.visibility = if (videos.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun playVideo(position: Int) {
        val item = videos.getOrNull(position) ?: return
        player.visibility = VideoView.VISIBLE
        player.setVideoURI(item.second)
        player.setOnPreparedListener { it.isLooping = false; player.start() }
        player.setOnErrorListener { _, _, _ ->
            Toast.makeText(this, "Videoni ochib bo‘lmadi", Toast.LENGTH_SHORT).show()
            true
        }
    }

    override fun onPause() {
        if (::player.isInitialized && player.isPlaying) player.pause()
        super.onPause()
    }
}
