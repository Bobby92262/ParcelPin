package com.example.parcelpin

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File

class MapPickerActivity : AppCompatActivity() {
    private lateinit var map : MapView
    private var selectedPoint: GeoPoint? = null
    private var marker : Marker? = null
    private var markerTitle: String = "Selected location"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val osmConfig = Configuration.getInstance()
        val prefs = getSharedPreferences("osmdroid", MODE_PRIVATE)
        osmConfig.load(applicationContext, prefs)


        osmConfig.userAgentValue = "ParcelPin/1.0 (https://github.com/ParcelPin; contact: dev@parcelpin.local)"


        val cacheRoot = File(filesDir, "osmdroid")
        osmConfig.osmdroidBasePath = cacheRoot
        osmConfig.osmdroidTileCache = File(cacheRoot, "tiles")
        osmConfig.expirationOverrideDuration = 7L * 24 * 60 * 60 * 1000 // 7 days
        osmConfig.save(applicationContext, prefs)
        setContentView(R.layout.activity_map_picker)

        map = findViewById(R.id.map)
        map.setTileSource(
            XYTileSource(
                "OSM_Standard_Policy",
                0,
                19,
                256,
                ".png",
                arrayOf("https://tile.openstreetmap.org/"),
                "© OpenStreetMap contributors"
            )
        )
        map.setMultiTouchControls(true)
        map.overlays.add(CopyrightOverlay(this))

        // Read passed coordinates and title ( Fallback to Waterford Default)
        val lat = intent.getDoubleExtra("latitude", 52.245954)
        val lon = intent.getDoubleExtra("longitude", -7.139539)
        val passedTitle = intent.getStringExtra("title")
        if (!passedTitle.isNullOrBlank()){
            markerTitle = passedTitle
        }

        val start = GeoPoint(lat, lon)
        map.controller.setZoom(18.0)
        map.controller.setCenter(start)

        showExistingMarkers()
        setSelectedPoint(start)

        val reciever = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(point: GeoPoint?): Boolean {
                point?.let {setSelectedPoint(it)}
                return true
            }

            override fun longPressHelper(point: GeoPoint?): Boolean {
                point?.let {setSelectedPoint(it)}
                return true
            }
        }
        map.overlays.add(MapEventsOverlay(reciever))

        findViewById<Button>(R.id.confirmLocButton).setOnClickListener {
            val point = selectedPoint?: return@setOnClickListener
            val result = Intent().apply {
                putExtra("latitude", point.latitude)
                putExtra("longitude", point.longitude)
            }
            setResult(Activity.RESULT_OK, result)
            finish()
        }
    }

    private fun setSelectedPoint(point: GeoPoint){
        selectedPoint = point
        if (marker == null){
            marker = Marker(map).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = ContextCompat.getDrawable(this@MapPickerActivity, R.drawable.pushpin)
            }
            map.overlays.add(marker)
        }
        marker?.position = point
        marker?.title = markerTitle
        marker?.showInfoWindow()
        map.invalidate()
    }

    private fun showExistingMarkers(){
        val placemarks = AppData.placedMarks.findAll()
        placemarks.forEach { mark ->
            val point = GeoPoint(mark.latitude, mark.longitude)
            val existingMarker = Marker(map).apply {
                position = point
                title = mark.title
                snippet = "Proximity Zone: ${mark.proximity}"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                icon = ContextCompat.getDrawable(this@MapPickerActivity, R.drawable.pushpin)
            }
            map.overlays.add(existingMarker)
            }
        map.invalidate()
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        map.onPause()
        super.onPause()
    }

}