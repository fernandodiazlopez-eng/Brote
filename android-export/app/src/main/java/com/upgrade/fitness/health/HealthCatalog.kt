package com.upgrade.fitness.health

import androidx.health.connect.client.records.Record
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import java.time.Duration
import kotlin.reflect.KClass

data class HealthType(val key: String, val label: String, val record: KClass<out Record>, val permission: String) {
    val metrics: List<Pair<String, AggregateMetric<Any>>> by lazy {
        record.java.fields.mapNotNull { field ->
            if (!AggregateMetric::class.java.isAssignableFrom(field.type)) null else {
                @Suppress("UNCHECKED_CAST")
                field.name to (field.get(null) as AggregateMetric<Any>)
            }
        }
    }
}
object HealthCatalog {
    private val names = linkedMapOf(
        "ActiveCaloriesBurnedRecord" to "Calorías activas",
        "BasalBodyTemperatureRecord" to "Temperatura basal",
        "BasalMetabolicRateRecord" to "Metabolismo basal",
        "BloodGlucoseRecord" to "Glucosa",
        "BloodPressureRecord" to "Presión arterial",
        "BodyFatRecord" to "Grasa corporal",
        "BodyTemperatureRecord" to "Temperatura corporal",
        "BodyWaterMassRecord" to "Agua corporal",
        "BoneMassRecord" to "Masa ósea",
        "CervicalMucusRecord" to "Moco cervical",
        "CyclingPedalingCadenceRecord" to "Cadencia de ciclismo",
        "DistanceRecord" to "Distancia",
        "ElevationGainedRecord" to "Desnivel",
        "ExerciseSessionRecord" to "Entrenamiento",
        "FloorsClimbedRecord" to "Pisos subidos",
        "HeartRateRecord" to "Frecuencia cardíaca",
        "HeartRateVariabilityRmssdRecord" to "Variabilidad cardíaca",
        "HeightRecord" to "Altura",
        "HydrationRecord" to "Hidratación",
        "IntermenstrualBleedingRecord" to "Sangrado intermenstrual",
        "LeanBodyMassRecord" to "Masa magra",
        "MenstruationFlowRecord" to "Flujo menstrual",
        "MenstruationPeriodRecord" to "Periodo menstrual",
        "MindfulnessSessionRecord" to "Atención plena",
        "NutritionRecord" to "Nutrición",
        "OvulationTestRecord" to "Test de ovulación",
        "OxygenSaturationRecord" to "Oxígeno en sangre",
        "PlannedExerciseSessionRecord" to "Entrenamientos previstos",
        "PowerRecord" to "Potencia",
        "RespiratoryRateRecord" to "Frecuencia respiratoria",
        "RestingHeartRateRecord" to "Pulso en reposo",
        "SexualActivityRecord" to "Actividad sexual",
        "SkinTemperatureRecord" to "Temperatura de la piel",
        "SleepSessionRecord" to "Sueño",
        "SpeedRecord" to "Velocidad",
        "StepsCadenceRecord" to "Cadencia de pasos",
        "StepsRecord" to "Pasos",
        "TotalCaloriesBurnedRecord" to "Calorías totales",
        "Vo2MaxRecord" to "VO₂ máx.",
        "WeightRecord" to "Peso",
        "WheelchairPushesRecord" to "Impulsos de silla de ruedas"
    )
    val types: List<HealthType> = names.mapNotNull { (key, label) ->
        try {
            val cls = Class.forName("androidx.health.connect.client.records.$key").asSubclass(Record::class.java).kotlin
            HealthType(key, label, cls, HealthPermission.getReadPermission(cls))
        } catch (_: Exception) { null }
    }
    fun number(value: Any?): Pair<Double, String>? {
        if (value is Number) return value.toDouble().takeIf { it.isFinite() }?.let { it to "" }
        if (value is Duration) return value.toMillis()/60000.0 to "min"
        if (value == null) return null
        val conversion = when (value.javaClass.simpleName) {
            "Energy" -> "getInKilocalories" to "kcal"
            "Length" -> "getInMeters" to "m"
            "Mass" -> "getInKilograms" to "kg"
            "Volume" -> "getInLiters" to "L"
            "Power" -> "getInWatts" to "W"
            "Pressure" -> "getInMillimetersOfMercury" to "mmHg"
            "Temperature", "TemperatureDelta" -> "getInCelsius" to "°C"
            "Percentage" -> "getValue" to "%"
            "Velocity" -> "getInMetersPerSecond" to "m/s"
            "BloodGlucose" -> "getInMillimolesPerLiter" to "mmol/L"
            else -> return null
        }
        return try { (value.javaClass.getMethod(conversion.first).invoke(value) as Number).toDouble().takeIf { it.isFinite() }?.let { it to conversion.second } } catch (_: Exception) { null }
    }
    private val words = mapOf(
        "BPM" to "pulso", "AVG" to "media", "MIN" to "mínimo", "MAX" to "máximo", "TOTAL" to "total",
        "COUNT" to "cantidad", "MEASUREMENTS" to "mediciones", "ENERGY" to "energía", "DURATION" to "duración",
        "WEIGHT" to "peso", "HEIGHT" to "altura", "DISTANCE" to "distancia", "SLEEP" to "sueño",
        "EXERCISE" to "actividad", "VOLUME" to "volumen", "POWER" to "potencia", "SPEED" to "velocidad",
        "ELEVATION" to "desnivel", "FLOORS" to "pisos", "RATE" to "ritmo", "TEMPERATURE" to "temperatura",
        "CAFFEINE" to "cafeína", "CALCIUM" to "calcio", "CHLORIDE" to "cloruro", "CHOLESTEROL" to "colesterol",
        "CHROMIUM" to "cromo", "COPPER" to "cobre", "DIETARY" to "alimentaria", "FIBER" to "fibra",
        "FOLATE" to "folato", "FOLIC" to "fólico", "ACID" to "ácido", "IODINE" to "yodo", "IRON" to "hierro",
        "MAGNESIUM" to "magnesio", "MANGANESE" to "manganeso", "MOLYBDENUM" to "molibdeno", "MONOUNSATURATED" to "monoinsaturadas",
        "FAT" to "grasas", "NIACIN" to "niacina", "PANTOTHENIC" to "pantoténico", "PHOSPHORUS" to "fósforo",
        "POLYUNSATURATED" to "poliinsaturadas", "POTASSIUM" to "potasio", "PROTEIN" to "proteínas",
        "RIBOFLAVIN" to "riboflavina", "SATURATED" to "saturadas", "SELENIUM" to "selenio", "SODIUM" to "sodio",
        "SUGAR" to "azúcar", "THIAMIN" to "tiamina", "CARBOHYDRATE" to "hidratos", "TRANS" to "trans",
        "UNSATURATED" to "insaturadas", "VITAMIN" to "vitamina", "ZINC" to "zinc", "BIOTIN" to "biotina",
        "systolic" to "sistólica", "diastolic" to "diastólica", "level" to "nivel", "percentage" to "porcentaje",
        "temperature" to "temperatura", "rate" to "ritmo", "heartRateVariabilityMillis" to "variabilidad (ms)",
        "beatsPerMinute" to "pulso (lpm)", "mass" to "masa", "bodyFat" to "grasa", "vo2MillilitersPerMinuteKilogram" to "VO₂ (ml/kg/min)",
        "flow" to "flujo (categoría)", "result" to "resultado (categoría)", "appearance" to "aspecto (categoría)", "sensation" to "sensación (categoría)",
        "protectionUsed" to "protección (categoría)", "bodyPosition" to "postura (categoría)", "measurementLocation" to "lugar (categoría)",
        "specimenSource" to "muestra (categoría)", "mealType" to "comida (categoría)", "relationToMeal" to "relación con comida (categoría)",
        "exerciseType" to "tipo de ejercicio (categoría)", "exercisePhase" to "fase (categoría)", "sleepStage" to "fase de sueño (categoría)",
        "sampleType" to "tipo de muestra (categoría)", "measurementMethod" to "método (categoría)"
    )
    fun fieldLabel(field: String): String = words[field] ?: field.split('_').joinToString(" ") { words[it] ?: it.lowercase() }
}
