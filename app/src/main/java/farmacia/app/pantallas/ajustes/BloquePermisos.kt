package farmacia.app.pantallas.ajustes

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import farmacia.app.avisos.Revision

private fun abrir(c: Context, intent: Intent) {
    runCatching { c.startActivity(intent) }
}

@Composable
private fun FilaPermiso(tag: String, nombre: String, listo: Boolean, nota: String?, botonTag: String, alPedir: () -> Unit) {
    Column(Modifier.fillMaxWidth().testTag(tag), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$nombre: ${if (listo) "Listo" else "Falta"}", style = MaterialTheme.typography.titleMedium)
        if (nota != null && !listo) Text(nota, style = MaterialTheme.typography.bodySmall)
        if (!listo) {
            Button(onClick = alPedir, modifier = Modifier.testTag(botonTag)) { Text("Arreglar") }
        }
    }
}

@Composable
fun BloquePermisos() {
    val c = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { revision++ }

    val notificaciones = revision.let { NotificationManagerCompat.from(c).areNotificationsEnabled() }
    val bateria = revision.let {
        runCatching { (c.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(c.packageName) }
            .getOrDefault(false)
    }
    val alarmas = revision.let {
        Build.VERSION.SDK_INT < 31 ||
            runCatching { (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms() }.getOrDefault(true)
    }

    fun abrirAjustesNotificaciones() = abrir(
        c,
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName),
    )

    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        revision++
        if (!concedido) abrirAjustesNotificaciones()
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Permisos", style = MaterialTheme.typography.titleLarge)
        FilaPermiso("permiso-notificaciones", "Notificaciones", notificaciones, null, "pedir-notificaciones") {
            if (Build.VERSION.SDK_INT >= 33) lanzador.launch(Manifest.permission.POST_NOTIFICATIONS) else abrirAjustesNotificaciones()
        }
        FilaPermiso(
            "permiso-bateria", "Batería sin restricciones", bateria,
            "Sin esto, algunos celulares pueden demorar o saltear los avisos", "pedir-bateria",
        ) {
            abrir(c, Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${c.packageName}")))
        }
        if (Build.VERSION.SDK_INT >= 31) {
            FilaPermiso("permiso-alarmas", "Alarmas exactas", alarmas, null, "pedir-alarmas") {
                abrir(c, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${c.packageName}")))
            }
        }
    }
}

@Composable
fun BloqueProbar() {
    val c = LocalContext.current
    val version = remember {
        runCatching { c.packageManager.getPackageInfo(c.packageName, 0).versionName }.getOrNull() ?: "?"
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Probar", style = MaterialTheme.typography.titleLarge)
        Button(onClick = { runCatching { Revision.publicarPrueba(c) } }, modifier = Modifier.testTag("probar-aviso")) {
            Text("Probar aviso")
        }
        Text("Si no ves la notificación, revisá los permisos de arriba.")
        Text("Versión $version", modifier = Modifier.testTag("ajustes-version"))
    }
}
