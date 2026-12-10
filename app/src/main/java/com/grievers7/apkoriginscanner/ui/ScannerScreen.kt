package com.grievers7.apkoriginscanner.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.grievers7.apkoriginscanner.data.AppScanner
import com.grievers7.apkoriginscanner.model.CategoryBasis
import com.grievers7.apkoriginscanner.model.InstalledAppInfo
import com.grievers7.apkoriginscanner.model.SourceCategory
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen() {
    val context = LocalContext.current
    val scanner = remember { AppScanner(context) }
    val scope = rememberCoroutineScope()

    var apps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var scanning by remember { mutableStateOf(false) }
    var processed by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var hasScanned by remember { mutableStateOf(false) }
    var scanJob by remember { mutableStateOf<Job?>(null) }

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<SourceCategory?>(null) }
    var selected by remember { mutableStateOf<InstalledAppInfo?>(null) }
    var showDeviceInfo by remember { mutableStateOf(false) }

    fun scan() {
        scanJob?.cancel()
        scanJob = scope.launch {
            scanning = true
            processed = 0
            total = 0
            try {
                apps = scanner.scan { done, all ->
                    processed = done
                    total = all
                }
                hasScanned = true
            } finally {
                scanning = false
            }
        }
    }

    // Scan otomatis saat aplikasi dibuka.
    LaunchedEffect(Unit) { scan() }

    val playCount = apps.count { it.category == SourceCategory.GOOGLE_PLAY }
    val unknownCount = apps.count { it.category == SourceCategory.UNKNOWN }
    val otherCount = apps.size - playCount - unknownCount

    val visible = apps.filter { app ->
        (filter == null || app.category == filter) &&
            (query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("APK Origin Scanner", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { showDeviceInfo = true }) {
                        Icon(Icons.Default.Info, contentDescription = "Info perangkat")
                    }
                    IconButton(onClick = { scan() }, enabled = !scanning) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan ulang")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            Text(
                "Sumber instalasi setiap aplikasi, dibaca langsung dari Android. " +
                    "Semua pemindaian lokal di perangkat ini.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(12.dp))

            SummaryGrid(
                totalApps = apps.size,
                playCount = playCount,
                otherCount = otherCount,
                unknownCount = unknownCount,
            )
            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { scan() },
                enabled = !scanning,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (hasScanned) "Scan Ulang" else "Scan Sekarang")
            }

            if (scanning) {
                Spacer(Modifier.height(10.dp))
                if (total > 0) {
                    LinearProgressIndicator(
                        progress = { processed.toFloat() / total.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        "Memindai $processed dari $total aplikasi…",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Memulai pemindaian…", style = MaterialTheme.typography.bodySmall)
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Cari nama aplikasi atau package") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filter == null,
                    onClick = { filter = null },
                    label = { Text("Semua (${apps.size})") },
                )
                SourceCategory.entries.forEach { category ->
                    val count = apps.count { it.category == category }
                    FilterChip(
                        selected = filter == category,
                        onClick = { filter = if (filter == category) null else category },
                        label = { Text("${category.label} ($count)") },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Menampilkan ${visible.size} aplikasi",
                style = MaterialTheme.typography.labelMedium,
            )
            Spacer(Modifier.height(8.dp))

            if (!scanning && hasScanned && visible.isEmpty()) {
                Text(
                    if (apps.isEmpty()) {
                        "Tidak ada aplikasi yang terbaca. Tekan Scan Ulang untuk mencoba lagi."
                    } else {
                        "Tidak ada aplikasi yang cocok dengan pencarian/filter ini."
                    },
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                items(visible, key = { it.packageName }) { app ->
                    AppRow(app) { selected = app }
                }
            }
        }
    }

    selected?.let { app ->
        AppDetailDialog(app) { selected = null }
    }
    if (showDeviceInfo) {
        DeviceInfoDialog(scanner) { showDeviceInfo = false }
    }
}

@Composable
private fun SummaryGrid(totalApps: Int, playCount: Int, otherCount: Int, unknownCount: Int) {
    // Responsif: 4 kartu sebaris di layar lebar, 2x2 di layar sempit.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 600.dp) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryCard("Total aplikasi", totalApps, Modifier.weight(1f))
                SummaryCard("Google Play Store", playCount, Modifier.weight(1f))
                SummaryCard("Sumber lain", otherCount, Modifier.weight(1f))
                SummaryCard("Unknown", unknownCount, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryCard("Total aplikasi", totalApps, Modifier.weight(1f))
                    SummaryCard("Google Play Store", playCount, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryCard("Sumber lain", otherCount, Modifier.weight(1f))
                    SummaryCard("Unknown", unknownCount, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, value: Int, modifier: Modifier = Modifier) {
    ElevatedCard(modifier) {
        Column(Modifier.padding(10.dp)) {
            Text(
                value.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(title, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun AppRow(app: InstalledAppInfo, onClick: () -> Unit) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(packageName = app.packageName, label = app.label)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    app.label,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "Versi ${app.versionName ?: "TIDAK TERSEDIA"}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            AssistChip(onClick = onClick, label = { Text(app.category.label) })
        }
    }
}

@Composable
private fun AppDetailDialog(app: InstalledAppInfo, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(packageName = app.packageName, label = app.label, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Text(app.label, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DetailLine("Kategori sumber", app.category.label)
                DetailLine("Dasar kategori", basisDescription(app))
                DetailLine(
                    "Status sumber instalasi",
                    if (app.sourceKnown) "Diketahui (metadata tercatat)" else "Tidak diketahui (UNKNOWN)",
                )
                DetailLine("Jenis aplikasi", app.appTypeLabel)
                DetailLine("Package name", app.packageName)
                DetailLine(
                    "Versi",
                    "${app.versionName ?: "TIDAK TERSEDIA"} (versionCode ${app.versionCode})",
                )
                DetailLine("Installer (installing)", installerText(app.installingLabel, app.installingPackage))
                DetailLine(
                    "Initiating installer",
                    installerText(app.initiatingLabel, app.initiatingPackage),
                )
                DetailLine(
                    "Originating installer",
                    installerText(app.originatingLabel, app.originatingPackage),
                )
                DetailLine("Tanggal instalasi", formatTime(app.firstInstallTime))
                DetailLine("Terakhir diperbarui", formatTime(app.lastUpdateTime))
                Text(
                    "Catatan: metadata installer adalah catatan Android tentang jalur " +
                        "instalasi, bukan bukti keamanan aplikasi. Installer selain " +
                        "Google Play tidak otomatis berbahaya, dan UNKNOWN hanya " +
                        "berarti metadata tidak tersedia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
    )
}

@Composable
private fun DeviceInfoDialog(scanner: AppScanner, onDismiss: () -> Unit) {
    val info = remember { scanner.deviceInfo() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Info Perangkat", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailLine("Merek (manufacturer)", info.manufacturer.ifBlank { "TIDAK TERSEDIA" })
                DetailLine("Brand", info.brand.ifBlank { "TIDAK TERSEDIA" })
                DetailLine("Model", info.model.ifBlank { "TIDAK TERSEDIA" })
                DetailLine("Device", info.device.ifBlank { "TIDAK TERSEDIA" })
                DetailLine(
                    "Versi Android",
                    "${info.androidRelease.ifBlank { "TIDAK TERSEDIA" }} (API ${info.sdkInt})",
                )
                Text(
                    "Pemindaian memakai PackageManager API standar Android, " +
                        "tanpa fitur khusus merek, dan semua data diproses lokal.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Tutup") } },
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun installerText(label: String?, packageName: String?): String = when {
    packageName.isNullOrBlank() -> "UNKNOWN / TIDAK TERSEDIA"
    label.isNullOrBlank() || label == packageName -> packageName
    else -> "$label\n$packageName"
}

private fun basisDescription(app: InstalledAppInfo): String = when (app.categoryBasis) {
    CategoryBasis.INSTALLING -> "installingPackageName yang tercatat di Android"
    CategoryBasis.INITIATING ->
        "initiatingPackageName yang tercatat (installing installer generik/tidak " +
            "tersedia, jadi ini jalur pemicu proses, bukan kepastian sumber unduhan)"
    CategoryBasis.ORIGINATING ->
        "originatingPackageName yang tercatat (installing/initiating tidak " +
            "menjelaskan, jadi ini bukan kepastian sumber unduhan)"
    CategoryBasis.SYSTEM_FLAG -> "flag aplikasi sistem dari Android"
    CategoryBasis.NONE -> "tidak ada metadata installer yang tercatat (UNKNOWN)"
}

private fun formatTime(epochMillis: Long): String =
    if (epochMillis <= 0L) {
        "TIDAK TERSEDIA"
    } else {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(epochMillis))
    }
