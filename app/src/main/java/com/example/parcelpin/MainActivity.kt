package com.example.parcelpin


import android.animation.ObjectAnimator
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.Button
import android.content.Intent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.animation.AccelerateInterpolator
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {

        //Call before super.onCreate()
        val splashScreen = installSplashScreen()

        super.onCreate(savedInstanceState)

        //Load JSON placemarks from disk and hold splash screen until ready
        AppData.initialize(this)

        val startTime = android.os.SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            android.os.SystemClock.uptimeMillis() - startTime < 1000L }

        //Smooth fade out transition into main activity
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            val fadeOut = ObjectAnimator.ofFloat(
                splashScreenView.view,
                View.ALPHA,
                1f,
                0f
            )
            fadeOut.interpolator = AccelerateInterpolator()
            fadeOut.duration = 250L
            fadeOut.doOnEnd { splashScreenView.remove() }
            fadeOut.start()
        }

        setContentView(R.layout.activity_main)

        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        val viewMarksButton =
            findViewById<Button>(R.id.viewMarksButton)

        val addMarkButton =
            findViewById<Button>(R.id.addMarkButton)

        viewMarksButton.setOnClickListener {
            startActivity(
                Intent(this, MarkListActivity::class.java)
            )
        }

        addMarkButton.setOnClickListener {
            startActivity(
                Intent(this, AddEditActivity::class.java)
            )
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.item_add_mark -> {
                startActivity(
                    Intent(this, AddEditActivity::class.java)
                )
                true
            }

            R.id.item_view_marks -> {
                startActivity(
                    Intent(this, MarkListActivity::class.java)
                )
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }
}

