package com.upgrade.fitness

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.health.connect.client.testing.FakeHealthConnectClient
import androidx.health.connect.client.testing.FakePermissionController
import androidx.health.connect.client.testing.AggregationResult
import androidx.health.connect.client.testing.stubs.Stub
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.aggregate.AggregateMetric
import com.upgrade.fitness.health.HealthConnectManager
import com.upgrade.fitness.health.HealthCatalog
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HealthIntegrationTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    @Suppress("UNCHECKED_CAST")
    private fun stepsResult(count: Long) = AggregationResult(metrics = mapOf((StepsRecord.COUNT_TOTAL as AggregateMetric<Any>) to count))
    @Test fun successfulStepsReadRemainsGrantedWithPartialPermissions() = runBlocking {
        val permission = FakePermissionController(false)
        permission.grantPermission(HealthPermission.getReadPermission(StepsRecord::class))
        val hc = FakeHealthConnectClient(permissionController = permission)
        hc.overrides.aggregate = Stub { stepsResult(4321) }
        val manager = HealthConnectManager(context, hc)
        val result = manager.getTodayHealthSummary()
        assertTrue(result.hasPermissions)
        assertFalse(manager.hasAllPermissions())
        assertEquals(4321L, result.stepsToday)
        assertEquals(28, result.json.getJSONArray("history").length())
        assertEquals(1, result.json.getInt("permissionCount"))
    }
    @Test fun absentDataIsNotAFabricatedZero() = runBlocking {
        val permission = FakePermissionController(false)
        permission.grantPermission(HealthPermission.getReadPermission(StepsRecord::class))
        val hc = FakeHealthConnectClient(permissionController = permission)
        hc.overrides.aggregate = Stub { AggregationResult() }
        val result = HealthConnectManager(context, hc).getTodayHealthSummary()
        assertTrue(result.hasPermissions)
        assertTrue(result.json.isNull("steps"))
    }
    @Test fun failingOptionalMeasurementDoesNotBlockSteps() = runBlocking {
        val permission = FakePermissionController(false)
        permission.grantPermissions(setOf(HealthPermission.getReadPermission(StepsRecord::class), HealthPermission.getReadPermission(WeightRecord::class)))
        val hc = FakeHealthConnectClient(permissionController = permission)
        hc.overrides.aggregate = Stub { request ->
            val metrics = request.javaClass.getDeclaredField("metrics").apply { isAccessible = true }.get(request) as Set<*>
            if (metrics.contains(WeightRecord.WEIGHT_AVG)) throw IllegalStateException("Optional provider unavailable")
            stepsResult(9876)
        }
        val result = HealthConnectManager(context, hc).getTodayHealthSummary()
        assertTrue(result.hasPermissions)
        assertEquals(9876L, result.stepsToday)
        assertTrue(result.json.getJSONArray("readErrors").length() > 0)
    }
    @Test fun revokedPermissionsStopReturningCachedHistory() = runBlocking {
        val permission = FakePermissionController(false)
        permission.grantPermission(HealthPermission.getReadPermission(StepsRecord::class))
        val hc = FakeHealthConnectClient(permissionController = permission)
        hc.overrides.aggregate = Stub { stepsResult(100) }
        val manager = HealthConnectManager(context, hc)
        assertTrue(manager.getTodayHealthSummary().hasPermissions)
        permission.revokeAllPermissions()
        val result = manager.getTodayHealthSummary()
        assertFalse(result.hasPermissions)
        assertEquals(0, result.json.getJSONArray("history").length())
    }
    @Test fun catalogIncludesVitalsSleepActivityAndNutrition() {
        val keys = HealthCatalog.types.map { it.key }
        assertTrue(keys.containsAll(listOf("StepsRecord", "BloodPressureRecord", "SleepSessionRecord", "NutritionRecord", "HeartRateRecord", "WeightRecord")))
        assertEquals(41, keys.size)
        assertTrue(HealthCatalog.types.first { it.key == "StepsRecord" }.metrics.any { it.first == "COUNT_TOTAL" })
    }
}
