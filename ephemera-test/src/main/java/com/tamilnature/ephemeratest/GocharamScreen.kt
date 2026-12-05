package com.tamilnature.ephemeratest

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.ScrollView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Gocharam screen coordinator.
 *
 * Reuses the existing BirthPlacePicker for city selection and uses
 * GocharamLocationManager for current GPS coordinates.
 */
class GocharamScreen(
    private val activity: Activity
) {
    private val engine = GocharamEngine()
    private val locationManager = GocharamLocationManager(activity)
    private val chartView = GocharamChartView(activity)
    private val panchangaEngine = GocharamPanchangaEngine()

    private var selectedLatitude: Double? = null
    private var selectedLongitude: Double? = null
    private var selectedPlaceLabel: String = "இடம் தேர்வு செய்யப்படவில்லை"
    private var selectedCalculationTimeMillis: Long = System.currentTimeMillis()

    private lateinit var root: LinearLayout
    private lateinit var locationLabel: TextView
    private lateinit var currentDateTimeLabel: TextView
    private lateinit var selectedDateTimeLabel: TextView
    private lateinit var resultArea: LinearLayout
    private lateinit var screenScrollView: ScrollView

    private fun dp(value: Int): Int =
        (value * activity.resources.displayMetrics.density).toInt()

    private fun makeButton(label: String, action: () -> Unit): Button =
        Button(activity).apply {
            text = label
            isAllCaps = false
            setOnClickListener { action() }
        }

    private fun formatDateTime(timeMillis: Long): String =
        SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.getDefault())
            .format(Date(timeMillis))

    private fun updateDateTimeLabels() {
        if (::currentDateTimeLabel.isInitialized) {
            currentDateTimeLabel.text =
                "Current Date & Time: ${formatDateTime(System.currentTimeMillis())}"
        }
        if (::selectedDateTimeLabel.isInitialized) {
            selectedDateTimeLabel.text =
                "Calculation Date & Time: ${formatDateTime(selectedCalculationTimeMillis)}"
        }
    }

    private fun openDatePicker() {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = selectedCalculationTimeMillis
        }
        DatePickerDialog(
            activity,
            { _, year, month, dayOfMonth ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = selectedCalculationTimeMillis
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                selectedCalculationTimeMillis = updated.timeInMillis
                updateDateTimeLabels()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun openTimePicker() {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = selectedCalculationTimeMillis
        }
        TimePickerDialog(
            activity,
            { _, hourOfDay, minute ->
                val updated = Calendar.getInstance().apply {
                    timeInMillis = selectedCalculationTimeMillis
                    set(Calendar.HOUR_OF_DAY, hourOfDay)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                selectedCalculationTimeMillis = updated.timeInMillis
                updateDateTimeLabels()
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            true
        ).show()
    }

    fun createView(): View {
        root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(Color.rgb(250, 250, 246))
        }

        val heading = TextView(activity).apply {
            text = "கோட்சாரம்"
            textSize = 22f
            setTextColor(Color.rgb(36, 75, 56))
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(12))
        }
        root.addView(heading, LinearLayout.LayoutParams(-1, -2))

        locationLabel = TextView(activity).apply {
            text = selectedPlaceLabel
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        root.addView(locationLabel, LinearLayout.LayoutParams(-1, -2))

        val locationButtons = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        locationButtons.addView(
            makeButton("GPS Location") { requestGps() },
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        locationButtons.addView(
            makeButton("City Selection") { openCityPicker() },
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        root.addView(locationButtons, LinearLayout.LayoutParams(-1, -2))

        currentDateTimeLabel = TextView(activity).apply {
            textSize = 14f
            setTextColor(Color.rgb(36, 75, 56))
            setPadding(dp(8), dp(8), dp(8), dp(4))
        }
        root.addView(currentDateTimeLabel, LinearLayout.LayoutParams(-1, -2))

        selectedDateTimeLabel = TextView(activity).apply {
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        root.addView(selectedDateTimeLabel, LinearLayout.LayoutParams(-1, -2))

        val dateTimeButtons = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        dateTimeButtons.addView(
            makeButton("தேதி தேர்வு") { openDatePicker() },
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        dateTimeButtons.addView(
            makeButton("நேரம் தேர்வு") { openTimePicker() },
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        root.addView(dateTimeButtons, LinearLayout.LayoutParams(-1, -2))
        updateDateTimeLabels()

        root.addView(
            makeButton("கோட்சார Chart கணக்கிடு") { calculateAndRender() },
            LinearLayout.LayoutParams(-1, -2)
        )

        resultArea = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, 0)
        }
        root.addView(
            resultArea,
            LinearLayout.LayoutParams(-1, -2)
        )

        screenScrollView = ScrollView(activity).apply {
            isFillViewport = true
            clipToPadding = false
            isVerticalScrollBarEnabled = true
            setPadding(0, 0, 0, dp(48))
            addView(
                root,
                android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        return screenScrollView
    }

    private fun requestGps() {
        locationManager.getCurrentLocation { result ->
            when (result) {
                is GocharamLocationManager.LocationResult.Success -> {
                    selectedLatitude = result.coordinates.latitude
                    selectedLongitude = result.coordinates.longitude
                    selectedPlaceLabel = "GPS (±${result.coordinates.accuracyMeters.toInt()} m)"
                    updateLocationLabel()
                    calculateAndRender()
                }
                is GocharamLocationManager.LocationResult.PermissionRequested -> {
                    showMessage("Location permission கேட்கப்பட்டுள்ளது. அனுமதி வழங்கிய பின் GPS-ஐ மீண்டும் அழுத்தவும்.")
                }
                is GocharamLocationManager.LocationResult.Failure -> {
                    if (result.message.contains("disabled", ignoreCase = true)) {
                        showLocationDisabledDialog()
                    } else {
                        showMessage(result.message)
                    }
                }
            }
        }
    }

    private fun openCityPicker() {
        // Reuse the exact city picker already used by MainActivity.
        BirthPlacePicker.show(
            activity = activity,
            initialCountry = "India",
            initialPlace = ""
        ) { selection ->
            selectedLatitude = selection.latitude
            selectedLongitude = selection.longitude
            selectedPlaceLabel = "${selection.place}, ${selection.country}"
            updateLocationLabel()
            calculateAndRender()
        }
    }

    private fun updateLocationLabel() {
        if (::locationLabel.isInitialized) {
            locationLabel.text = buildString {
                append(selectedPlaceLabel)
                if (selectedLatitude != null && selectedLongitude != null) {
                    append("\n")
                    append("%.5f, %.5f".format(
                        Locale.US,
                        selectedLatitude,
                        selectedLongitude
                    ))
                }
            }
        }
    }

    private fun calculateAndRender() {
        val lat = selectedLatitude
        val lon = selectedLongitude
        if (lat == null || lon == null) {
            showMessage("முதலில் GPS Location அல்லது City Selection தேர்வு செய்யவும்.")
            return
        }

        try {
            val result = engine.calculateCurrent(
                latitude = lat,
                longitude = lon,
                calculationTimeMillis = selectedCalculationTimeMillis
            )

            // Apply the existing STEP 19 / STEP 20 rules to CURRENT
            // Lahiri sidereal transit longitudes (not natal positions).
            val currentTransitLongitudes = result.planets.associate {
                it.name to it.siderealLongitude
            }
            val analysis = GocharamAnalysisEngine.calculate(currentTransitLongitudes)
            val panchanga = panchangaEngine.calculate(
                sunLongitude = currentTransitLongitudes["சூரியன்"]
                    ?: throw IllegalStateException("சூரியன் longitude கிடைக்கவில்லை"),
                moonLongitude = currentTransitLongitudes["சந்திரன்"]
                    ?: throw IllegalStateException("சந்திரன் longitude கிடைக்கவில்லை"),
                calculationTimeMillis = result.calculationTimeMillis
            )

            val dateTime = formatDateTime(result.calculationTimeMillis)
            updateDateTimeLabels()

            resultArea.removeAllViews()

            val analysisSummary = TextView(activity).apply {
                text = buildString {
                    append("கிழமை: ").append(panchanga.weekday).append("\n")
                    append("நட்சத்திரம்: ").append(panchanga.nakshatra).append("\n")
                    append("திதி: ").append(analysis.tithiName)
                        .append(" (").append(analysis.paksha).append(")\n")
                    append("யோகம்: ").append(panchanga.yoga).append("\n")
                    append("கரணம்: ").append(panchanga.karana).append("\n")
                }
                textSize = 14f
                setTextColor(Color.rgb(70, 70, 60))
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }
            resultArea.addView(
                analysisSummary,
                LinearLayout.LayoutParams(-1, -2)
            )

            resultArea.addView(
                chartView.create(
                    result = result,
                    tithiSunyaSigns = analysis.tithiSunyaSigns,
                    mudakkuSign = analysis.mudakkuSign,
                    dateTimeText = dateTime,
                    placeText = selectedPlaceLabel
                ),
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(48)
                }
            )

            // Keep the chart's lower row reachable above the Android navigation bar.
            screenScrollView.post {
                screenScrollView.requestLayout()
            }
        } catch (error: Exception) {
            showMessage("கோட்சார கணக்கீட்டில் பிழை: ${error.message ?: "Unknown error"}")
        }
    }

    private fun showLocationDisabledDialog() {
        AlertDialog.Builder(activity)
            .setTitle("Location OFF")
            .setMessage(
                "GPS / Network Location அணைக்கப்பட்டுள்ளது. " +
                    "GPS பயன்படுத்த Location Settings-ல் ON செய்யவும். " +
                    "GPS வேண்டாம் என்றால் City Selection பயன்படுத்தலாம்."
            )
            .setPositiveButton("Location Settings") { _, _ ->
                try {
                    activity.startActivity(
                        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                    )
                } catch (_: Exception) {
                    showMessage("Settings திறக்க முடியவில்லை. மொபைல் Settings-ல் Location-ஐ ON செய்யவும்.")
                }
            }
            .setNegativeButton("City Selection") { _, _ ->
                openCityPicker()
            }
            .setNeutralButton("பிறகு", null)
            .show()
    }

    private fun showMessage(message: String) {
        AlertDialog.Builder(activity)
            .setMessage(message)
            .setPositiveButton("சரி", null)
            .show()
    }

    /** Call from Activity.onRequestPermissionsResult(). */
    fun onRequestPermissionsResult(
        requestCode: Int,
        grantResults: IntArray
    ) {
        if (requestCode != GocharamLocationManager.LOCATION_PERMISSION_REQUEST_CODE) return

        val granted = grantResults.any {
            it == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (granted) {
            requestGps()
        } else {
            showMessage("GPS அனுமதி வழங்கப்படவில்லை. City Selection பயன்படுத்தலாம்.")
        }
    }

    fun onDestroy() {
        locationManager.stopUpdates()
    }
}
