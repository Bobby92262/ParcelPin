package com.example.parcelpin

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.io.File

class MapPickerActivity : AppCompatActivity() {
    private lateinit var map : MapView
    private var selectedPoint: GeoPoint? = null
    private var marker : Marker? = null
    private var markerTitle: String = "Selected location"
    private var myLocationNewOverlay: MyLocationNewOverlay? = null
    private var hasPassedCoordinates: Boolean = false

    private val locationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

            if (granted) {
                enableUserLocationOverlay()
            } else {
                Toast.makeText(
                    this,
                    "Location permission denied",
                    Toast.LENGTH_SHORT)
                    .show()
            }
        }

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
        //Check if editing/re-opening coords or create brand new pin
        hasPassedCoordinates = intent.hasExtra("latitude") && intent.hasExtra("longitude")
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

        //Request runtime location permission to show live user loc
        requestLocationPermissionAndEnable()

        val receiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(point: GeoPoint?): Boolean {
                point?.let {setSelectedPoint(it)}
                return true
            }

            override fun longPressHelper(point: GeoPoint?): Boolean {
                point?.let {setSelectedPoint(it)}
                return true
            }
        }
        map.overlays.add(MapEventsOverlay(receiver))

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

    private fun requestLocationPermissionAndEnable() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            enableUserLocationOverlay()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun enableUserLocationOverlay(){
        if (myLocationNewOverlay != null) return

        val locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(this),map).apply {
            enableMyLocation()
        }
        myLocationNewOverlay = locationOverlay
        map.overlays.add(locationOverlay)

        //Only auto-center and move the pin if the user didn't pass exisiting coords
        if (!hasPassedCoordinates){
            locationOverlay.enableFollowLocation()
            locationOverlay.runOnFirstFix {
                // Switch to UI thread for map update
                runOnUiThread {
                    val currentLocation = locationOverlay.myLocation
                    if (currentLocation != null) {
                        locationOverlay.disableFollowLocation() //freedom of movement after intial snap
                        map.controller.animateTo(currentLocation)
                        setSelectedPoint(currentLocation)
                    }
                }
            }
        }
        map.invalidate()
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
        myLocationNewOverlay?.enableMyLocation()
    }

    override fun onPause() {
        myLocationNewOverlay?.disableMyLocation()
        map.onPause()
        super.onPause()
    }

}