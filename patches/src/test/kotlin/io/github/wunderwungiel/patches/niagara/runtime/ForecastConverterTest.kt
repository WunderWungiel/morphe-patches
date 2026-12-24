package io.github.wunderwungiel.patches.niagara.runtime

import kotlin.test.*
import org.json.JSONException
import org.json.JSONObject

class ForecastConverterTest {
    // 2026-12-20 00:00 in Copenhagen (UTC+1).
    private val midnight = 1797721200L
    private val now = midnight + 10 * 3600 + 900

    private fun source(edit: JSONObject.() -> Unit = {}): JSONObject {
        val hours = 0 until 72
        return JSONObject(mapOf(
            "current" to mapOf(
                "time" to now, "temperature_2m" to 4.3, "apparent_temperature" to 1.1, "weather_code" to 61, "is_day" to 1,
            ),
            "hourly" to mapOf(
                "time" to hours.map { midnight + it * 3600 },
                "temperature_2m" to hours.map { it + 0.5 },
                "apparent_temperature" to hours.map { it - 2.5 },
                "precipitation_probability" to hours.map { if (it == 12) 55 else 0 },
                "weather_code" to hours.map { if (it == 12) 63 else 3 },
                "is_day" to hours.map { if (it % 24 in 8..15) 1 else 0 },
            ),
            "daily" to mapOf(
                "time" to listOf(midnight, midnight + 86400),
                "temperature_2m_max" to listOf(5.5, 6.0),
                "temperature_2m_min" to listOf(-1.5, 0.0),
                "sunrise" to listOf(midnight + 31000, midnight + 117400),
                "sunset" to listOf(midnight + 56000, midnight + 142400),
                "precipitation_probability_max" to listOf(55, 10),
                "weather_code" to listOf(63, 95),
            ),
        )).apply(edit)
    }

    private fun convert(source: JSONObject) =
        JSONObject(ForecastConverter.convert(source.toString(), 55.67f, 12.56f, "pl", now))

    private fun JSONObject.list(name: String) = getJSONArray(name).map { it as JSONObject }
    private fun JSONObject.condition() = getJSONArray("weather").getJSONObject(0)
    private fun JSONObject.blank(section: String, field: String, index: Int) {
        getJSONObject(section).getJSONArray(field).put(index, JSONObject.NULL)
    }

    @Test
    fun `echoes the request and converts the current weather`() {
        val result = convert(source())
        assertEquals(setOf("timestamp", "provider", "lat", "long", "lang", "forecast"), result.keySet())
        assertEquals(now, result.getLong("timestamp"))
        assertEquals(listOf("55.67", "12.56", "pl"), listOf("lat", "long", "lang").map(result::getString))
        val forecast = result.getJSONObject("forecast")
        assertEquals(setOf("current", "minutely", "hourly", "daily"), forecast.keySet())
        val current = forecast.getJSONObject("current")
        assertEquals(now, current.getLong("dt"))
        assertEquals(4.3, current.getDouble("temp"))
        assertEquals(1.1, current.getDouble("feels_like"))
        assertEquals(mapOf("id" to 500, "description" to "light rain", "icon" to "10d"), current.condition().toMap())
    }

    @Test
    fun `returns 48 hours from the current one`() {
        val hourly = convert(source()).getJSONObject("forecast").list("hourly")
        assertEquals((10L until 58).map { midnight + it * 3600 }, hourly.map { it.getLong("dt") })
        assertEquals(setOf("dt", "temp", "feels_like", "pop", "weather"), hourly[0].keySet())
        assertEquals(0.55, hourly[2].getDouble("pop"), 1e-9)
        assertEquals("10d", hourly[2].condition().getString("icon"))
        assertEquals("04n", hourly[7].condition().getString("icon"))
    }

    @Test
    fun `converts daily temperatures and sun times`() {
        val daily = convert(source()).getJSONObject("forecast").list("daily")
        assertEquals(2, daily.size)
        val today = daily[0]
        assertEquals(setOf("dt", "sunrise", "sunset", "temp", "pop", "weather"), today.keySet())
        assertEquals(midnight + 12 * 3600, today.getLong("dt"))
        assertEquals(midnight + 31000, today.getLong("sunrise"))
        assertEquals(midnight + 56000, today.getLong("sunset"))
        val temperatures = today.getJSONObject("temp")
        assertEquals(setOf("day", "min", "max", "night", "eve", "morn"), temperatures.keySet())
        assertEquals(listOf(-1.5, 5.5, 2.0), listOf("min", "max", "day").map(temperatures::getDouble))
        assertEquals(0.55, today.getDouble("pop"), 1e-9)
    }

    @Test
    fun `leaves out sun times when the sun does not rise or set`() {
        // Open-Meteo's answers for polar night, midnight sun (also on a 23-hour day) and missing values.
        for (sunset in listOf(midnight, midnight + 86400, midnight + 82800, null)) {
            val daily = convert(source {
                getJSONObject("daily").getJSONArray("sunrise").put(0, if (sunset == null) JSONObject.NULL else midnight)
                getJSONObject("daily").getJSONArray("sunset").put(0, sunset ?: JSONObject.NULL)
            }).getJSONObject("forecast").list("daily")
            assertEquals(listOf(0L, 0L), listOf("sunrise", "sunset").map(daily[0]::getLong), "sunset $sunset")
            assertEquals(midnight + 117400, daily[1].getLong("sunrise"))
        }
    }

    @Test
    fun `missing temperatures drop the point and missing rain counts as none`() {
        val forecast = convert(source {
            blank("hourly", "temperature_2m", 11)
            blank("hourly", "precipitation_probability", 12)
            blank("daily", "temperature_2m_min", 0)
            blank("daily", "precipitation_probability_max", 1)
        }).getJSONObject("forecast")
        val hourly = forecast.list("hourly")
        assertEquals(listOf(10L, 12L).map { midnight + it * 3600 }, hourly.take(2).map { it.getLong("dt") })
        assertEquals(0.0, hourly[1].getDouble("pop"))
        assertEquals(midnight + 36 * 3600, forecast.list("daily").single().getLong("dt"))
        assertEquals(0.0, forecast.list("daily").single().getDouble("pop"))
    }

    @Test
    fun `rejects answers without a usable forecast`() {
        val broken = listOf(
            JSONObject("""{"error":true,"reason":"Too many requests"}"""),
            source { remove("daily") },
            source { getJSONObject("hourly").put("time", emptyList<Long>()) },
            source { getJSONObject("current").put("temperature_2m", JSONObject.NULL) },
            source { getJSONObject("current").put("weather_code", 12345) },
        )
        broken.forEach { assertFailsWith<JSONException> { convert(it) } }
        assertFailsWith<JSONException> { ForecastConverter.convert("<html>", 0f, 0f, "en", now) }
    }

    @Test
    fun `knows every weather code Open-Meteo documents`() {
        val codes = listOf(0, 1, 2, 3, 45, 48, 51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99)
        for (code in codes) {
            val condition = convert(source { getJSONObject("current").put("weather_code", code) })
                .getJSONObject("forecast").getJSONObject("current").condition()
            assertTrue(condition.getInt("id") in 200..804, "code $code")
            assertTrue(Regex("(01|02|03|04|09|10|11|13|50)d").matches(condition.getString("icon")), "code $code")
        }
    }
}
