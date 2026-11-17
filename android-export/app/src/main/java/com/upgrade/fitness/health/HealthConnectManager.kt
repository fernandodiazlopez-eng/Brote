package com.upgrade.fitness.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import org.json.JSONArray
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.reflect.KClass

data class HealthSummary(val json: JSONObject) {
    val hasPermissions get() = json.optBoolean("hasPermissions")
    val stepsToday get() = json.optLong("steps", 0)
}

class HealthConnectManager(private val context: Context, private val injectedClient: HealthConnectClient? = null) {
    private val mutex = Mutex()
    private var cache = linkedMapOf<String, JSONObject>()
    private var cachePermissions = emptySet<String>()
    private var historySync = 0L
    private var cacheDate = ""
    private val client: HealthConnectClient? get() = injectedClient ?: if (isAvailable()) HealthConnectClient.getOrCreate(context) else null
    private fun supportedTypes(): List<HealthType> {
        val features = client?.features
        return HealthCatalog.types.filter { type ->
            val feature = when (type.key) { "SkinTemperatureRecord" -> 2; "PlannedExerciseSessionRecord" -> 3; "MindfulnessSessionRecord" -> 5; else -> null }
            feature == null || features?.getFeatureStatus(feature) == 2
        }
    }
    val requiredPermissions get() = supportedTypes().map { it.permission }.toSet()
    fun isAvailable() = injectedClient != null || HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    suspend fun hasAllPermissions(): Boolean = client?.permissionController?.getGrantedPermissions()?.containsAll(requiredPermissions) == true
    fun invalidate() { historySync = 0 }

    suspend fun getTodayHealthSummary(): HealthSummary = withContext(Dispatchers.IO) { mutex.withLock {
        val today = LocalDate.now()
        val json = JSONObject().put("dateIso", today.toString()).put("syncedAt", Instant.now().toString())
            .put("isHealthConnectAvailable", isAvailable()).put("hasPermissions", false)
            .put("steps", JSONObject.NULL).put("history", JSONArray()).put("grantedMetrics", JSONArray())
        val hc = client ?: return@withLock HealthSummary(json)
        try {
            val granted = hc.permissionController.getGrantedPermissions()
            val permitted = supportedTypes().filter { it.permission in granted }
            json.put("hasPermissions", permitted.isNotEmpty())
            json.put("grantedMetrics", JSONArray(permitted.map { it.key }))
            json.put("permissionCount", permitted.map { it.permission }.distinct().size)
            json.put("requestedPermissionCount", requiredPermissions.size)
            if (permitted.isEmpty()) return@withLock HealthSummary(json)
            val full = granted != cachePermissions || cacheDate != today.toString() || System.currentTimeMillis() - historySync > 900000
            val errors = mutableSetOf<String>()
            if (full) cache.clear()
            val days = if (full) (27 downTo 0).map { today.minusDays(it.toLong()) } else listOf(today)
            val metrics = permitted.flatMap { type -> type.metrics.map { (name, metric) -> Triple(type, name, metric) } }
            for (date in days) {
                val values = if (!full) JSONObject(cache[date.toString()]?.optJSONObject("metrics")?.toString() ?: "{}") else JSONObject()
                metrics.forEach { values.remove(it.first.key + "." + it.second) }
                val range = TimeRangeFilter.between(date.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                    if (date == today) Instant.now() else date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant())
                if (metrics.isNotEmpty()) {
                    try {
                        val result = hc.aggregate(AggregateRequest(metrics.map { it.third }.toSet(), range))
                        for ((type, name, metric) in metrics) {
                            val number = HealthCatalog.number(result[metric]) ?: continue
                            putMetric(values, type, name, number.first, number.second)
                        }
                    } catch (e: Exception) {
                        // One unavailable optional type must never prevent steps from synchronizing.
                        for (type in permitted.filter { it.metrics.isNotEmpty() }) {
                            try {
                                val result = hc.aggregate(AggregateRequest(type.metrics.map { it.second }.toSet(), range))
                                for ((name, metric) in type.metrics) {
                                    val number = HealthCatalog.number(result[metric]) ?: continue
                                    putMetric(values, type, name, number.first, number.second)
                                }
                            } catch (_: Exception) { errors.add(type.label) }
                        }
                    }
                }
                cache[date.toString()] = JSONObject().put("dateIso", date.toString()).put("metrics", values)
            }
            if (full) {
                // Non-aggregatable records: retain daily last values and record counts, not identifiers or clinical metadata.
                val range = TimeRangeFilter.between(today.minusDays(27).atStartOfDay(ZoneId.systemDefault()).toInstant(), Instant.now())
                for (type in permitted.filter { it.metrics.isEmpty() }) {
                    try {
                        @Suppress("UNCHECKED_CAST") val recordType = type.record as KClass<Record>
                        var token: String? = null
                        var pages = 0
                        do {
                            val response = hc.readRecords(ReadRecordsRequest(recordType, range, pageSize = 1000, pageToken = token))
                            for (record in response.records) {
                                val instant = record.javaClass.methods.firstOrNull {
                                    it.parameterCount == 0 && it.name in setOf("getTime", "getStartTime")
                                }?.invoke(record) as? Instant ?: continue
                                val iso = instant.atZone(ZoneId.systemDefault()).toLocalDate().toString()
                                val values = cache[iso]?.optJSONObject("metrics") ?: continue
                                val countKey = type.key + ".RECORD_COUNT"
                                putMetric(values, type, "RECORD_COUNT", (values.optJSONObject(countKey)?.optDouble("value") ?: 0.0)+1, "registros")
                                for (method in record.javaClass.methods.filter { it.parameterCount == 0 && it.name.startsWith("get") }) {
                                    val field = method.name.removePrefix("get").replaceFirstChar { it.lowercase() }
                                    val value = try { method.invoke(record) } catch (_: Exception) { null }
                                    val number = HealthCatalog.number(value) ?: continue
                                    val key = type.key + "." + field
                                    val existing = values.optJSONObject(key)?.optString("measuredAt")
                                    if (existing.isNullOrEmpty() || existing < instant.toString()) {
                                        putMetric(values, type, field, number.first, number.second, instant.toString())
                                    }
                                }
                            }
                            token = response.pageToken
                            pages++
                        } while (token != null && pages < 20)
                        if (token != null) errors.add(type.label + " (lectura parcial)")
                    } catch (_: Exception) { errors.add(type.label) }
                }
                historySync = System.currentTimeMillis(); cachePermissions = granted; cacheDate = today.toString()
            }
            val current = cache[today.toString()]?.optJSONObject("metrics") ?: JSONObject()
            json.put("steps", current.optJSONObject("StepsRecord.COUNT_TOTAL")?.opt("value") ?: JSONObject.NULL)
            json.put("history", JSONArray(cache.values.toList()))
            json.put("readErrors", JSONArray(errors.toList()))
        } catch (_: Exception) { json.put("error", "No se pudieron consultar los permisos de salud") }
        HealthSummary(json)
    } }
    private fun putMetric(values: JSONObject, type: HealthType, field: String, value: Double, unit: String, at: String? = null) {
        val nutrientGrams = setOf("PROTEIN_TOTAL", "TOTAL_FAT_TOTAL", "TOTAL_CARBOHYDRATE_TOTAL", "SUGAR_TOTAL", "DIETARY_FIBER_TOTAL", "MONOUNSATURATED_FAT_TOTAL", "POLYUNSATURATED_FAT_TOTAL", "SATURATED_FAT_TOTAL", "UNSATURATED_FAT_TOTAL", "TRANS_FAT_TOTAL")
        val nutrient = type.key == "NutritionRecord" && unit == "kg"
        val finalValue = if (nutrient) value * (if (field in nutrientGrams) 1000 else 1000000) else value
        val finalUnit = if (nutrient) { if (field in nutrientGrams) "g" else "mg" } else if (type.key in setOf("HeartRateRecord", "RestingHeartRateRecord") && field.startsWith("BPM")) "lpm" else unit
        values.put(type.key + "." + field, JSONObject().put("value", finalValue).put("unit", finalUnit)
            .put("label", if (field == "RECORD_COUNT") "Registros" else HealthCatalog.fieldLabel(field))
            .put("group", type.label).put("measuredAt", at ?: JSONObject.NULL))
    }
}
