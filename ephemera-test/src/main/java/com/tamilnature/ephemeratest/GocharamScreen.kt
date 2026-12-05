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
 * Gocharam / Prasannam screen.
 * Existing location selection, date/time selection and chart rendering retained.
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
    private lateinit var datePickerButton: Button
    private lateinit var timePickerButton: Button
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
        SimpleDateFormat("dd-MM-yyyy hh:mm:ss a", Locale.getDefault())
            .format(Date(timeMillis))

    private fun updateDateTimeButtons() {
        if (::datePickerButton.isInitialized) {
            datePickerButton.text = SimpleDateFormat(
                "dd-MM-yyyy", Locale.getDefault()
            ).format(Date(selectedCalculationTimeMillis))
        }
        if (::timePickerButton.isInitialized) {
            timePickerButton.text = SimpleDateFormat(
                "hh:mm a", Locale.getDefault()
            ).format(Date(selectedCalculationTimeMillis))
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
                updateDateTimeButtons()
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
                updateDateTimeButtons()
            },
            calendar.get(Calendar.HOUR_OF_DAY),
            calendar.get(Calendar.MINUTE),
            false
        ).show()
    }

    fun createView(): View {
        root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(Color.rgb(250, 250, 246))
        }

        val heading = TextView(activity).apply {
            text = "கோட்சாரம் - பிரசன்னம்"
            textSize = 22f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(Color.rgb(0, 83, 61))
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
            makeButton("Location") { openCityPicker() },
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        root.addView(locationButtons, LinearLayout.LayoutParams(-1, -2))

        val dateTimeButtons = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        datePickerButton = makeButton("") { openDatePicker() }
        timePickerButton = makeButton("") { openTimePicker() }
        dateTimeButtons.addView(
            datePickerButton,
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        dateTimeButtons.addView(
            timePickerButton,
            LinearLayout.LayoutParams(0, -2, 1f)
        )
        root.addView(dateTimeButtons, LinearLayout.LayoutParams(-1, -2))
        updateDateTimeButtons()

        root.addView(
            makeButton("கோட்சாரம் - பிரசன்னம் கணக்கிடு") { calculateAndRender() },
            LinearLayout.LayoutParams(-1, -2)
        )

        resultArea = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, 0)
        }
        root.addView(resultArea, LinearLayout.LayoutParams(-1, -2))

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
                    selectedPlaceLabel =
                        "GPS (±${result.coordinates.accuracyMeters.toInt()} m)"
                    updateLocationLabel()
                    calculateAndRender()
                }
                is GocharamLocationManager.LocationResult.PermissionRequested -> {
                    showMessage(
                        "Location permission கேட்கப்பட்டுள்ளது. அனுமதி வழங்கிய பின் GPS-ஐ மீண்டும் அழுத்தவும்."
                    )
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
                    append(
                        "%.5f, %.5f".format(
                            Locale.US,
                            selectedLatitude,
                            selectedLongitude
                        )
                    )
                }
            }
        }
    }

    private fun calculateAndRender() {
        val lat = selectedLatitude
        val lon = selectedLongitude
        if (lat == null || lon == null) {
            showMessage("முதலில் GPS Location அல்லது Location தேர்வு செய்யவும்.")
            return
        }

        try {
            val result = engine.calculateCurrent(
                latitude = lat,
                longitude = lon,
                calculationTimeMillis = selectedCalculationTimeMillis
            )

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
            updateDateTimeButtons()
            resultArea.removeAllViews()

            val dateTimeRow = TextView(activity).apply {
                text = "தேதி: ${
                    SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
                        .format(Date(result.calculationTimeMillis))
                }  |  நேரம்: ${
                    SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
                        .format(Date(result.calculationTimeMillis))
                }"
                textSize = 15f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(Color.rgb(90, 45, 15))
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(10), dp(10), dp(10))
                setBackgroundColor(Color.rgb(255, 243, 220))
            }
            resultArea.addView(
                dateTimeRow,
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(4)
                }
            )

            val basicPanchanga = TextView(activity).apply {
                text = buildString {
                    append("கிழமை: ").append(panchanga.weekday).append("\n")
                    append("நட்சத்திரம்: ").append(panchanga.nakshatra)
                        .append("  |  அதிபதி: ").append(panchanga.nakshatraLord)
                        .append("\n")
                    append("திதி: ").append(analysis.tithiName)
                        .append(" (").append(analysis.paksha).append(")\n")
                    append("கரணம்: ").append(panchanga.karana)
                        .append("  |  அதிபதி: ").append(panchanga.karanaLord)
                }
                textSize = 15f
                setTextColor(Color.rgb(45, 55, 55))
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setBackgroundColor(Color.rgb(232, 246, 242))
            }
            resultArea.addView(
                basicPanchanga,
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(4)
                }
            )

            // NKV yoga, yogi and avayogi colored rows.
            resultArea.addView(
                GocharamNkvYogaDisplay.create(activity, panchanga),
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

            screenScrollView.post {
                screenScrollView.requestLayout()
            }
        } catch (error: Exception) {
            showMessage(
                "கோட்சார கணக்கீட்டில் பிழை: ${error.message ?: "Unknown error"}"
            )
        }
    }

    private fun showLocationDisabledDialog() {
        AlertDialog.Builder(activity)
            .setTitle("Location OFF")
            .setMessage(
                "GPS / Network Location அணைக்கப்பட்டுள்ளது. " +
                    "GPS பயன்படுத்த Location Settings-ல் ON செய்யவும். " +
                    "GPS வேண்டாம் என்றால் Location பயன்படுத்தலாம்."
            )
            .setPositiveButton("Location Settings") { _, _ ->
                try {
                    activity.startActivity(
                        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                    )
                } catch (_: Exception) {
                    showMessage(
                        "Settings திறக்க முடியவில்லை. மொபைல் Settings-ல் Location-ஐ ON செய்யவும்."
                    )
                }
            }
            .setNegativeButton("Location") { _, _ ->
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
            showMessage("GPS அனுமதி வழங்கப்படவில்லை. Location பயன்படுத்தலாம்.")
        }
    }

    fun onDestroy() {
        locationManager.stopUpdates()
    }
}
