package com.tamilnature.ephemeratest

import android.app.Activity
import android.app.AlertDialog
import android.location.Address
import android.location.Geocoder
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Birth-place picker for the astrology chart.
 *
 * Country is selected independently; place search is then restricted by the
 * selected country name. A selected result returns its display name and
 * coordinates to MainActivity. Geocoder results depend on the device's
 * installed geocoding service and internet/network availability.
 */
object BirthPlacePicker {

    data class Selection(
        val country: String,
        val place: String,
        val latitude: Double,
        val longitude: Double
    )

    private val executor = Executors.newSingleThreadExecutor()

    private val countryNames: List<String> by lazy {
        Locale.getISOCountries()
            .mapNotNull { code ->
                Locale("", code).getDisplayCountry(Locale.getDefault())
                    .takeIf { it.isNotBlank() }
            }
            .distinct()
            .sorted()
    }

    fun show(
        activity: Activity,
        initialCountry: String = "India",
        initialPlace: String = "",
        onSelected: (Selection) -> Unit
    ) {
        if (activity.isFinishing || activity.isDestroyed) return

        val density = activity.resources.displayMetrics.density
        fun dp(value: Int): Int = (value * density).toInt()

        val container = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(8))
        }

        val countryLabel = TextView(activity).apply {
            text = "COUNTRY / நாடு"
            textSize = 14f
            setTextColor(Color.rgb(36, 75, 56))
        }
        container.addView(countryLabel)

        val countrySpinner = Spinner(activity)
        val countries = (listOf("Select country") + countryNames)
        countrySpinner.adapter = ArrayAdapter(
            activity,
            android.R.layout.simple_spinner_dropdown_item,
            countries
        )
        container.addView(countrySpinner, LinearLayout.LayoutParams(-1, dp(48)))

        val initialCountryIndex = countries.indexOfFirst {
            it.equals(initialCountry, ignoreCase = true)
        }
        countrySpinner.setSelection(if (initialCountryIndex >= 0) initialCountryIndex else 0)

        val placeLabel = TextView(activity).apply {
            text = "PLACE / CITY / ஊர் அல்லது நகரம்"
            textSize = 14f
            setTextColor(Color.rgb(36, 75, 56))
            setPadding(0, dp(12), 0, 0)
        }
        container.addView(placeLabel)

        val searchInput = EditText(activity).apply {
            hint = "Enter place or city name"
            setSingleLine(true)
            textSize = 16f
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }
        searchInput.setText(initialPlace)
        container.addView(searchInput, LinearLayout.LayoutParams(-1, dp(52)))

        val searchButton = Button(activity).apply {
            text = "SEARCH PLACE"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(25, 70, 55))
        }
        container.addView(searchButton, LinearLayout.LayoutParams(-1, dp(48)))

        val progress = ProgressBar(activity).apply {
            visibility = View.GONE
        }
        container.addView(progress, LinearLayout.LayoutParams(-2, dp(42)).apply {
            gravity = Gravity.CENTER
        })

        val resultLabel = TextView(activity).apply {
            text = "SEARCH RESULTS"
            textSize = 13f
            setTextColor(Color.rgb(36, 75, 56))
            setPadding(0, dp(8), 0, dp(4))
        }
        container.addView(resultLabel)

        val resultList = ListView(activity).apply {
            dividerHeight = dp(1)
        }
        container.addView(resultList, LinearLayout.LayoutParams(-1, dp(210)))

        val dialog = AlertDialog.Builder(activity)
            .setTitle("Select Birth Place / பிறந்த இடம்")
            .setView(container)
            .setNegativeButton("CANCEL", null)
            .create()

        val results = mutableListOf<Selection>()

        fun showMessage(message: String) {
            if (!activity.isFinishing && !activity.isDestroyed) {
                Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()
            }
        }

        searchButton.setOnClickListener {
            val country = countrySpinner.selectedItem?.toString().orEmpty()
            val placeQuery = searchInput.text.toString().trim()

            if (country == "Select country" || country.isBlank()) {
                showMessage("முதலில் Country தேர்வு செய்யுங்கள்")
                return@setOnClickListener
            }
            if (placeQuery.isBlank()) {
                showMessage("Place / City பெயரை உள்ளிடுங்கள்")
                return@setOnClickListener
            }
            if (!Geocoder.isPresent()) {
                showMessage("இந்த சாதனத்தில் Geocoder வசதி இல்லை")
                return@setOnClickListener
            }

            searchButton.isEnabled = false
            progress.visibility = View.VISIBLE
            resultLabel.text = "Searching..."

            executor.execute {
                val found = try {
                    val geocoder = Geocoder(activity, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocationName("$placeQuery, $country", 12)
                        .orEmpty()
                        .mapNotNull { address ->
                            val lat = address.latitude
                            val lon = address.longitude
                            if (!lat.isFinite() || !lon.isFinite() ||
                                lat !in -90.0..90.0 || lon !in -180.0..180.0
                            ) null else Selection(
                                country = country,
                                place = formatAddress(address, placeQuery, country),
                                latitude = lat,
                                longitude = lon
                            )
                        }
                        .distinctBy {
                            "${it.place.lowercase(Locale.ROOT)}:${"%.5f".format(Locale.US, it.latitude)}:${"%.5f".format(Locale.US, it.longitude)}"
                        }
                } catch (_: Exception) {
                    emptyList()
                }

                activity.runOnUiThread {
                    if (activity.isFinishing || activity.isDestroyed || !dialog.isShowing) return@runOnUiThread

                    searchButton.isEnabled = true
                    progress.visibility = View.GONE
                    results.clear()
                    results.addAll(found)

                    if (found.isEmpty()) {
                        resultLabel.text = "No results. Check spelling or try a nearby major city."
                        resultList.adapter = ArrayAdapter(
                            activity,
                            android.R.layout.simple_list_item_1,
                            listOf("No places found")
                        )
                    } else {
                        resultLabel.text = "Tap a result to select it"
                        resultList.adapter = ArrayAdapter(
                            activity,
                            android.R.layout.simple_list_item_1,
                            found.map {
                                "${it.place}\n${"%.5f".format(Locale.US, it.latitude)}, ${"%.5f".format(Locale.US, it.longitude)}"
                            }
                        )
                    }
                }
            }
        }

        resultList.setOnItemClickListener { _, _, position, _ ->
            val selected = results.getOrNull(position) ?: return@setOnItemClickListener
            onSelected(selected)
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun formatAddress(address: Address, fallback: String, country: String): String {
        val parts = listOfNotNull(
            address.subLocality,
            address.locality,
            address.subAdminArea,
            address.adminArea
        ).map { it.trim() }.filter { it.isNotBlank() }.distinct()

        val place = parts.joinToString(", ").ifBlank { fallback }
        return "$place, $country"
    }
}
