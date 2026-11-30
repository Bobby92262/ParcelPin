package com.example.parcelpin

import com.example.parcelpin.models.PlacemarkMemStore
import android.content.Context
import java.io.File

object AppData {

    lateinit var placedMarks: PlacemarkMemStore
    private set
    //val placedMarks = PlacemarkMemStore()

    fun initialize(context: Context){
        if(::placedMarks.isInitialized) return
        val file = File(context.applicationContext.filesDir, "parcelpin_marks.json")
        placedMarks = PlacemarkMemStore(file)
    }
}