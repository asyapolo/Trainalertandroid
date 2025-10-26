package com.example.trainalert

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import android.content.Intent
class MainActivity : AppCompatActivity() {

    private lateinit var locationClient: FusedLocationProviderClient

    // 📍 Координаты "виртуальных" переездов
    private val railwayCrossings = listOf(
        Crossing(55.7558, 37.6173, "Переезд 1 - ОПАСНО!"),
        Crossing(55.7512, 37.6185, "Переезд 2 - ВНИМАНИЕ!"),
        Crossing(55.7500, 37.6200, "Переезд 3 - ТОРМОЗИ!")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val startButton = findViewById<Button>(R.id.startButton)
        locationClient = LocationServices.getFusedLocationProviderClient(this)

        // Когда нажимаем кнопку "СТАРТ"
        startButton.setOnClickListener {
            // 🗺️ ОТКРЫВАЕМ АКТИВНОСТЬ С КАРТОЙ
            val intent = Intent(this, MapActivity::class.java)
            startActivity(intent)
        }
    }

    private fun startTracking() {
        // Проверяем разрешения на GPS
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            // Просим разрешение
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 100)
        } else {
            // Если разрешение есть - запускаем отслеживание
            startLocationUpdates()
            Toast.makeText(this, "🎯 Слежение запущено!", Toast.LENGTH_SHORT).show()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 5000
        ).build()

        locationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            mainLooper
        )
    }

    // 📍 Этот код срабатывает когда находит твое местоположение
    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult) {
            val location = locationResult.lastLocation
            if (location != null) {
                checkRailwayCrossings(location.latitude, location.longitude)
            }
        }
    }

    private fun checkRailwayCrossings(currentLat: Double, currentLng: Double) {
        for (crossing in railwayCrossings) {
            val distance = calculateDistance(currentLat, currentLng, crossing.lat, crossing.lng)

            // Если ближе чем 500 метров - показываем предупреждение
            if (distance < 500) {
                showWarning("🚂 ${crossing.warning}\nРасстояние: ${distance.toInt()}м")
                return
            }
        }
    }

    // 📐 Простой расчет расстояния
    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0]
    }

    private fun showWarning(message: String) {
        // Показываем всплывающее уведомление
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    // 📋 Простой класс для хранения данных о переезде
    data class Crossing(val lat: Double, val lng: Double, val warning: String)

    // 📞 Обработка ответа на запрос разрешений
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates()
            Toast.makeText(this, "🎯 Слежение запущено!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "❌ Нужно разрешение на GPS!", Toast.LENGTH_LONG).show()
        }
    }
}