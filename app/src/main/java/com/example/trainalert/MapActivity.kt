package com.example.trainalert

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*

class MapActivity : AppCompatActivity() {

    private lateinit var locationClient: FusedLocationProviderClient
    private lateinit var carCursor: ImageView
    private lateinit var coordinatesText: TextView
    private lateinit var crossingWarning: TextView

    // Центр карты (начальные координаты - можно поменять на свои)
    private var mapCenterLat = 55.7558
    private var mapCenterLng = 37.6173

    // 📍 Железнодорожные переезды (поменяй координаты на реальные!)
    private val railwayCrossings = listOf(
        Crossing(55.7558, 37.6173, "🚂 ОПАСНО! ЖД ПЕРЕЕЗД!"),
        Crossing(55.7512, 37.6185, "🚂 ВНИМАНИЕ! ПЕРЕЕЗД ВПЕРЕДИ!"),
        Crossing(55.7500, 37.6200, "🚂 ТОРМОЗИ! ПРИБЛИЖАЕШЬСЯ К ПЕРЕЕЗДУ!"),
        Crossing(55.7450, 37.6150, "🚂 ОСТОРОЖНО! ЖЕЛЕЗНАЯ ДОРОГА!")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_map)

        setupViews()
        startLocationTracking()

        // Показываем стартовое сообщение
        Toast.makeText(this, "🗺️ Карта запущена! ", Toast.LENGTH_SHORT).show()
    }

    private fun setupViews() {
        // 🚗 Находим все элементы на экране
        carCursor = findViewById(R.id.carCursor)
        coordinatesText = findViewById(R.id.coordinatesText)
        crossingWarning = findViewById(R.id.crossingWarning)

        locationClient = LocationServices.getFusedLocationProviderClient(this)

        // Устанавливаем начальный текст
        coordinatesText.text = "📍 Ищем ваше местоположение..."
        crossingWarning.text = "✅ Впереди переездов нет"
    }

    private fun startLocationTracking() {
        // Проверяем разрешения на GPS
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            // Просим разрешение
            ActivityCompat.requestPermissions(this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 100)
        } else {
            // Если разрешение есть - запускаем отслеживание
            startLocationUpdates()
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 3000  // 👈 обновляем каждые 3 секунды
        ).setMinUpdateIntervalMillis(2000).build()

        locationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            mainLooper
        )

        coordinatesText.text = "📍 Слежение запущено..."
    }

    // 📍 Этот код срабатывает когда находит твое местоположение
    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(locationResult: LocationResult) {
            val location = locationResult.lastLocation
            if (location != null) {
                updateCarPosition(location)
                checkRailwayCrossings(location.latitude, location.longitude)
            }
        }
    }

    private fun updateCarPosition(location: Location) {
        val lat = location.latitude
        val lng = location.longitude

        // 🎯 ОБНОВЛЯЕМ КООРДИНАТЫ НА ЭКРАНЕ
        coordinatesText.text = "📍 Ш: ${"%.5f".format(lat)}\n📍 Д: ${"%.5f".format(lng)}"

        // 🚗 ДВИГАЕМ МАШИНКУ ПО ЭКРАНУ
        moveCarCursor(lat, lng)
    }

    private fun moveCarCursor(lat: Double, lng: Double) {
        // 📐 ПРОСТОЕ ПРЕОБРАЗОВАНИЕ КООРДИНАТ В СМЕЩЕНИЕ
        // Умножаем на большой коэффициент чтобы движение было заметнее
        val latDiff = (lat - mapCenterLat) * 500000
        val lngDiff = (lng - mapCenterLng) * 500000

        // 🚗 СМЕЩАЕМ МАШИНКУ ПО ЭКРАНУ
        carCursor.translationX = lngDiff.toFloat()
        carCursor.translationY = latDiff.toFloat()

        // 🔄 МОЖНО ДОБАВИТЬ ПОВОРОТ МАШИНКИ (если есть данные о направлении)
        // Для простоты просто немного повернем машинку
        // carCursor.rotation = 45f

        // 💫 Добавляем плавную анимацию движения
        carCursor.animate()
            .translationX(lngDiff.toFloat())
            .translationY(latDiff.toFloat())
            .setDuration(1000)  // 👈 анимация 1 секунда
            .start()
    }

    private fun checkRailwayCrossings(currentLat: Double, currentLng: Double) {
        var warningShown = false
        var closestDistance = Float.MAX_VALUE
        var closestCrossing: Crossing? = null

        // 🔍 Проверяем все переезды
        for (crossing in railwayCrossings) {
            val distance = calculateDistance(currentLat, currentLng, crossing.lat, crossing.lng)

            // Запоминаем самый близкий переезд
            if (distance < closestDistance) {
                closestDistance = distance
                closestCrossing = crossing
            }

            // 🚨 Если ближе чем 300 метров - показываем срочное предупреждение
            if (distance < 300) {
                showCrossingWarning("🚨 ${crossing.warning}\nРасстояние: ${distance.toInt()} метров!")
                warningShown = true
                break
            }
        }

        // 📊 Показываем информацию о ближайшем переезде
        if (!warningShown && closestCrossing != null) {
            if (closestDistance < 1000) {
                // Если переезд ближе 1 км - показываем информацию
                crossingWarning.text = "📏 Ближайший переезд: ${closestDistance.toInt()}м"
                crossingWarning.setBackgroundColor(0xFFFFA500.toInt()) // оранжевый
            } else {
                // Если переезды далеко - зеленый статус
                crossingWarning.text = "✅ Впереди переездов нет"
                crossingWarning.setBackgroundColor(0xFF4CAF50.toInt()) // зеленый
            }
        }
    }

    private fun showCrossingWarning(message: String) {
        // 🔴 Показываем красное предупреждение
        crossingWarning.text = message
        crossingWarning.setBackgroundColor(0xFFFF0000.toInt()) // красный

        // 🔔 ДОПОЛНИТЕЛЬНОЕ УВЕДОМЛЕНИЕ (чтобы точно заметил)
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

        // 📳 Можно добавить вибрацию здесь (опционально)
        // val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        // vibrator.vibrate(500)
    }

    // 📐 Расчет расстояния между двумя точками
    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lon1, lat2, lon2, results)
        return results[0]
    }

    // 📋 Класс для хранения данных о переезде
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
            Toast.makeText(this, "📍 GPS включен!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "❌ Нужно разрешение на GPS для работы карты!", Toast.LENGTH_LONG).show()
            coordinatesText.text = "❌ Разрешение на GPS не получено"
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Останавливаем отслеживание когда закрываем приложение
        locationClient.removeLocationUpdates(locationCallback)
    }

    override fun onPause() {
        super.onPause()
        // Можно остановить отслеживание когда приложение не активно
        // locationClient.removeLocationUpdates(locationCallback)
    }

    override fun onResume() {
        super.onResume()
        // Перезапускаем отслеживание когда возвращаемся в приложение
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
            startLocationUpdates()
        }
    }
}