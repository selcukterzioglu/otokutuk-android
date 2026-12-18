package com.otokutuk.app.station

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.*

data class Station(val brand: String, val name: String, val area: String, val lat: Double, val lng: Double, val meters: Int) {
    val distance: String
        get() = if (meters < 1000) "$meters m" else "%.1f km".format(java.util.Locale.forLanguageTag("tr-TR"), meters / 1000.0)
}

/** Nearby fuel stations from OpenStreetMap (Overpass API); no API key required. */
object Stations {
    fun distance(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return (2 * 6_371_000 * asin(sqrt(a))).roundToInt()
    }

    fun parse(json: String, lat: Double, lng: Double): List<Station> =
        Json.parseToJsonElement(json).jsonObject["elements"]!!.jsonArray.mapNotNull { element ->
            val o = element.jsonObject
            val at = o["center"]?.jsonObject ?: o
            val y = at["lat"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val x = at["lon"]?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
            val tags = o["tags"]?.jsonObject
            fun tag(key: String) = tags?.get(key)?.jsonPrimitive?.contentOrNull
            val brand = tag("brand") ?: tag("operator") ?: tag("name") ?: "Akaryakıt İstasyonu"
            val area = listOfNotNull(tag("addr:street"), tag("addr:district") ?: tag("addr:suburb"), tag("addr:city"))
                .joinToString(", ")
            Station(brand, tag("name") ?: brand, area, y, x, distance(lat, lng, y, x))
        }.sortedBy { it.meters }.take(20)

    /** Parses a Nominatim search result, the fallback when Overpass is overloaded. */
    fun parseSearch(json: String, lat: Double, lng: Double): List<Station> =
        Json.parseToJsonElement(json).jsonArray.mapNotNull { element ->
            val o = element.jsonObject
            val y = o["lat"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@mapNotNull null
            val x = o["lon"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@mapNotNull null
            fun field(group: String, key: String) = (o[group] as? JsonObject)?.get(key)?.jsonPrimitive?.contentOrNull
            val name = o["name"]?.jsonPrimitive?.contentOrNull?.ifBlank { null }
            val brand = field("extratags", "brand") ?: field("extratags", "operator") ?: name ?: "Akaryakıt İstasyonu"
            val area = listOfNotNull(field("address", "road"), field("address", "suburb"), field("address", "town") ?: field("address", "city"))
                .joinToString(", ")
            Station(brand, name ?: brand, area, y, x, distance(lat, lng, y, x))
        }.sortedBy { it.meters }.take(20)

    private fun fetch(url: String, body: String? = null): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 8000
            connection.readTimeout = 15000
            connection.setRequestProperty("User-Agent", "OtoKutuk/1.0")
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.outputStream.use { it.write(body.encodeToByteArray()) }
            }
            if (connection.responseCode != 200) throw IOException("HTTP ${connection.responseCode}")
            return connection.inputStream.use { it.readBytes().decodeToString() }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun nearby(lat: Double, lng: Double): List<Station> = withContext(Dispatchers.IO) {
        val query = "[out:json][timeout:8];nwr[amenity=fuel](around:5000,$lat,$lng);out center 60;"
        try {
            parse(fetch("https://overpass-api.de/api/interpreter", "data=" + URLEncoder.encode(query, "UTF-8")), lat, lng)
        } catch (e: Exception) {
            Log.w("Stations", "Overpass unavailable, using Nominatim: ${e.message}")
            val dLat = 0.045
            val dLng = dLat / cos(Math.toRadians(lat)).coerceAtLeast(0.1)
            val box = "${lng - dLng},${lat + dLat},${lng + dLng},${lat - dLat}"
            parseSearch(
                fetch("https://nominatim.openstreetmap.org/search?q=%5Bfuel%5D&format=jsonv2&bounded=1&limit=40&addressdetails=1&extratags=1&viewbox=$box"),
                lat, lng,
            )
        }
    }
}
