package com.upgrade.fitness
import android.app.Activity
import android.os.Bundle
import android.widget.TextView
class HealthPrivacyActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setContentView(TextView(this).apply {
            text = "Salud en Upgrade\n\nUpgrade puede leer las categorías de actividad, medidas corporales, sueño, nutrición, constantes vitales, bienestar y salud reproductiva que decidas compartir en Health Connect. No tienes que conceder todos los permisos.\n\nLos datos disponibles se muestran en Estadísticas y se conservan como resúmenes diarios en este dispositivo. Los pasos pueden sincronizar tu rueda y tu progreso. No se escriben datos en Health Connect ni se envían a un servidor. Si exportas una copia de seguridad, incluirá tu historial de salud.\n\nPuedes revisar o revocar cada permiso en Ajustes > Health Connect > Permisos de aplicaciones. La lectura inicial abarca los últimos 28 días; los resúmenes ya guardados se mantienen en tu historial local. Revocar el permiso detiene nuevas lecturas. No se consultan expedientes clínicos ni documentos médicos."

            textSize = 18f; setPadding(32, 64, 32, 32)
        })
    }
}
