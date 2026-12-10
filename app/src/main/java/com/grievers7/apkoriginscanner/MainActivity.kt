package com.grievers7.apkoriginscanner

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InstalledApp(
    val label: String,
    val packageName: String,
    val version: String,
    val installer: String?,
    val source: String,
    val installedAt: Long,
    val isSystem: Boolean
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { ScannerScreen() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<InstalledApp?>(null) }
    var showSystem by remember { mutableStateOf(true) }

    fun scan() {
        scope.launch {
            loading = true
            apps = withContext(Dispatchers.IO) {
                val pm = context.packageManager
                @Suppress("DEPRECATION")
                val installed = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                installed.mapNotNull { info ->
                    try {
                        val pkg = info.packageName
                        val packageInfo = pm.getPackageInfo(pkg, 0)
                        val installerInfo = if (android.os.Build.VERSION.SDK_INT >= 30) {
                            pm.getInstallSourceInfo(pkg)
                        } else null
                        val installer = installerInfo?.installingPackageName
                            ?: installerInfo?.initiatingPackageName
                        InstalledApp(
                            label = pm.getApplicationLabel(info).toString(),
                            packageName = pkg,
                            version = packageInfo.versionName ?: "Tidak diketahui",
                            installer = installer,
                            source = classifySource(installer, info),
                            installedAt = packageInfo.firstInstallTime,
                            isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                        )
                    } catch (_: Exception) { null }
                }.sortedBy { it.label.lowercase() }
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { scan() }

    val visible = apps.filter {
        (showSystem || !it.isSystem) &&
            (it.label.contains(query, true) || it.packageName.contains(query, true) ||
             it.source.contains(query, true))
    }
    val known = apps.count { it.installer != null }
    val unknown = apps.size - known

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("APK Origin Scanner", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { scan() }, enabled = !loading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Pindai ulang")
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().padding(horizontal = 16.dp)) {
            Text("Pemeriksa sumber instalasi aplikasi", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryCard("Terpasang", apps.size.toString(), Modifier.weight(1f))
                SummaryCard("Sumber tercatat", known.toString(), Modifier.weight(1f))
                SummaryCard("Tidak diketahui", unknown.toString(), Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Cari nama, package, atau sumber") },
                singleLine = true
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = showSystem, onCheckedChange = { showSystem = it })
                Spacer(Modifier.width(8.dp))
                Text("Tampilkan aplikasi sistem")
                Spacer(Modifier.weight(1f))
                Text("${visible.size} aplikasi", style = MaterialTheme.typography.labelMedium)
            }
            if (loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text("Memindai aplikasi…", style = MaterialTheme.typography.bodySmall)
            }
            if (apps.isEmpty() && !loading) {
                Text("Belum ada data aplikasi. Tekan tombol pindai ulang.")
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(visible, key = { it.packageName }) { app ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth().clickable { selected = app }
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text(app.label, fontWeight = FontWeight.SemiBold)
                            Text(app.source, color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium)
                            Text(app.packageName, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }

    selected?.let { app ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(app.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailLine("Package", app.packageName)
                    DetailLine("Versi", app.version)
                    DetailLine("Kategori sumber", app.source)
                    DetailLine("Installer tercatat", app.installer ?: "Tidak tersedia")
                    DetailLine("Jenis aplikasi", if (app.isSystem) "Sistem" else "Pengguna")
                    DetailLine("Waktu instalasi", java.text.DateFormat.getDateTimeInstance()
                        .format(java.util.Date(app.installedAt)))
                }
            },
            confirmButton = { TextButton(onClick = { selected = null }) { Text("Tutup") } }
        )
    }
}

@Composable
fun SummaryCard(title: String, value: String, modifier: Modifier = Modifier) {
    ElevatedCard(modifier) {
        Column(Modifier.padding(10.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun DetailLine(label: String, value: String) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    Text(value, style = MaterialTheme.typography.bodyMedium)
}

fun classifySource(installer: String?, info: ApplicationInfo): String {
    if ((info.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return "Aplikasi sistem Android"
    if (installer == null) return "Tidak diketahui (metadata tidak tersedia)"
    val id = installer.lowercase()
    return when {
        id == "com.android.vending" -> "Google Play Store"
        id.contains("samsung") && id.contains("store") -> "Samsung Galaxy Store"
        id.contains("xiaomi") || id == "com.xiaomi.mipicks" -> "Xiaomi GetApps"
        id.contains("huawei") && id.contains("appmarket") -> "Huawei AppGallery"
        id.contains("oppo") && id.contains("store") -> "OPPO App Market"
        id.contains("vivo") && id.contains("store") -> "vivo App Store"
        id.contains("amazon") -> "Amazon Appstore"
        else -> "Installer lainnya: $installer"
    }
}
