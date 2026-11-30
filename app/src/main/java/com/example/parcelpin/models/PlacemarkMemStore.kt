package com.example.parcelpin.models

import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.concurrent.atomic.AtomicLong

class PlacemarkMemStore(private val file: File){

    private val placemarks = ArrayList<PlacemarkModel>()
    private val lastId = AtomicLong(0L)

    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    init {
        load()
    }

    private fun load() {
        if (!file.exists()) return

        val type = object : TypeToken<ArrayList<PlacemarkModel>>() {}.type
        val loaded: ArrayList<PlacemarkModel> =
            gson.fromJson(file.readText(), type) ?: arrayListOf()

        placemarks.clear()
        placemarks.addAll(loaded)

        // Restore highest exisiting ID so new marks don't reuse IDs after restart
        lastId.set(placemarks.maxByOrNull { it.id }?.id ?: 0L)
    }

    private fun save() {
        file.parentFile?.mkdirs()
        file.writeText(gson.toJson(placemarks))
    }
    //private fun getId(): Long = lastId++

    fun findAll(): List<PlacemarkModel> {
        return placemarks
    }

    fun create(placemark: PlacemarkModel) {
        placemark.validate()
        placemark.id = lastId.incrementAndGet()
        placemarks.add(placemark)
        save()
    }

    fun update (placemark: PlacemarkModel): Boolean {
        placemark.validate()
        val foundPlacemark = findOne(placemark.id)
        if (foundPlacemark != null) {
            foundPlacemark.title = placemark.title
            foundPlacemark.proximity = placemark.proximity
            foundPlacemark.image = placemark.image
            foundPlacemark.latitude = placemark.latitude
            foundPlacemark.longitude = placemark.longitude
            foundPlacemark.zoom = placemark.zoom
            save()
            return true
        }
        return false
    }


    fun delete(id: Long): Boolean {
        val removed = placemarks.removeIf { it.id == id }
        if (removed){
            save()
        }
        return removed
    }

    fun findOne(id: Long): PlacemarkModel? {
        return placemarks.find { it.id == id }
    }

}