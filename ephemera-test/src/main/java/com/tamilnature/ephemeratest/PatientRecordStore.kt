package com.tamilnature.ephemeratest

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.text.Editable
import android.text.TextWatcher
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class PatientBirthRecord(
    val id: String,
    val name: String,
    val phone: String,
    val dob: String,
    val time: String,
    val country: String,
    val place: String,
    val latitude: String,
    val longitude: String,
    val updatedAt: Long = System.currentTimeMillis()
)

/** Local-only patient record storage using Android SharedPreferences. */
object PatientRecordStore {
    private const val PREFS = "tn_patient_birth_records"
    private const val KEY_RECORDS = "records_json"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun newId(): String = UUID.randomUUID().toString()

    fun all(context: Context): List<PatientBirthRecord> {
        return try {
            val array = JSONArray(prefs(context).getString(KEY_RECORDS, "[]") ?: "[]")
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    add(
                        PatientBirthRecord(
                            id = item.optString("id"),
                            name = item.optString("name"),
                            phone = item.optString("phone"),
                            dob = item.optString("dob"),
                            time = item.optString("time"),
                            country = item.optString("country"),
                            place = item.optString("place"),
                            latitude = item.optString("latitude"),
                            longitude = item.optString("longitude"),
                            updatedAt = item.optLong("updatedAt")
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Insert a new record or replace the record with the same ID. */
    fun save(context: Context, record: PatientBirthRecord) {
        val records = all(context).toMutableList()
        val index = records.indexOfFirst { it.id == record.id }
        if (index >= 0) records[index] = record else records.add(record)
        persist(context, records)
    }

    /** Find a saved record by normalized phone number, ignoring spaces and punctuation. */
    fun findByPhone(
        context: Context,
        phone: String,
        excludeId: String? = null
    ): PatientBirthRecord? {
        val normalized = phone.filter { it.isDigit() }
        if (normalized.isBlank()) return null
        return all(context).firstOrNull {
            it.id != excludeId && it.phone.filter { ch -> ch.isDigit() } == normalized
        }
    }

    fun delete(context: Context, id: String) {
        persist(context, all(context).filterNot { it.id == id })
    }

    private fun persist(context: Context, records: List<PatientBirthRecord>) {
        val array = JSONArray()
        records.forEach { r ->
            array.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("phone", r.phone)
                    put("dob", r.dob)
                    put("time", r.time)
                    put("country", r.country)
                    put("place", r.place)
                    put("latitude", r.latitude)
                    put("longitude", r.longitude)
                    put("updatedAt", r.updatedAt)
                }
            )
        }
        prefs(context).edit().putString(KEY_RECORDS, array.toString()).apply()
    }

    fun showRecords(activity: Activity, onEdit: (PatientBirthRecord) -> Unit) {
        fun displayList() {
            val allRecords = all(activity)
            if (allRecords.isEmpty()) {
                AlertDialog.Builder(activity)
                    .setTitle("PATIENT RECORDS")
                    .setMessage("No patient records saved yet.")
                    .setPositiveButton("OK", null)
                    .show()
                return
            }

            val searchInput = EditText(activity).apply {
                hint = "Search by name or phone number"
                singleLine = true
                textSize = 16f
                setPadding(24, 18, 24, 18)
            }
            val listView = ListView(activity)
            val container = LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(20, 8, 20, 0)
                addView(searchInput, LinearLayout.LayoutParams(-1, -2))
                addView(listView, LinearLayout.LayoutParams(-1, 0, 1f))
            }
            var filteredRecords = allRecords
            val adapter = ArrayAdapter(
                activity,
                android.R.layout.simple_list_item_1,
                filteredRecords.map { "${it.name}\n${it.phone}  •  ${it.dob}  •  ${it.place}" }.toMutableList()
            )
            listView.adapter = adapter

            searchInput.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    val query = s?.toString()?.trim().orEmpty()
                    filteredRecords = allRecords.filter {
                        it.name.contains(query, ignoreCase = true) ||
                            it.phone.contains(query, ignoreCase = true) ||
                            it.phone.filter { ch -> ch.isDigit() }.contains(query.filter { ch -> ch.isDigit() })
                    }
                    adapter.clear()
                    adapter.addAll(filteredRecords.map {
                        "${it.name}\n${it.phone}  •  ${it.dob}  •  ${it.place}"
                    })
                    adapter.notifyDataSetChanged()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })

            val listDialog = AlertDialog.Builder(activity)
                .setTitle("PATIENT RECORDS (${allRecords.size})")
                .setView(container)
                .setNegativeButton("CLOSE", null)
                .create()

            listView.setOnItemClickListener { _, _, position, _ ->
                val selected = filteredRecords.getOrNull(position) ?: return@setOnItemClickListener
                AlertDialog.Builder(activity)
                    .setTitle(selected.name)
                    .setItems(arrayOf("VIEW DETAILS", "EDIT", "DELETE")) { _, action ->
                        when (action) {
                            0 -> AlertDialog.Builder(activity)
                                .setTitle("PATIENT DETAILS")
                                .setMessage(
                                    "Name: ${selected.name}\n" +
                                    "Phone: ${selected.phone}\n" +
                                    "DOB: ${selected.dob}\n" +
                                    "Time: ${selected.time}\n" +
                                    "Country: ${selected.country}\n" +
                                    "Place: ${selected.place}\n" +
                                    "Latitude: ${selected.latitude}\n" +
                                    "Longitude: ${selected.longitude}"
                                )
                                .setPositiveButton("OK", null)
                                .show()
                            1 -> {
                                listDialog.dismiss()
                                onEdit(selected)
                            }
                            2 -> AlertDialog.Builder(activity)
                                .setTitle("Delete patient record?")
                                .setMessage("Delete ${selected.name}'s saved birth details?")
                                .setNegativeButton("CANCEL", null)
                                .setPositiveButton("DELETE") { _, _ ->
                                    delete(activity, selected.id)
                                    Toast.makeText(activity, "Record deleted", Toast.LENGTH_SHORT).show()
                                    listDialog.dismiss()
                                    displayList()
                                }
                                .show()
                        }
                    }
                    .show()
            }
            listDialog.show()
            listDialog.window?.setLayout(
                (activity.resources.displayMetrics.widthPixels * 0.92).toInt(),
                (activity.resources.displayMetrics.heightPixels * 0.72).toInt()
            )
        }
        displayList()
    }

}
