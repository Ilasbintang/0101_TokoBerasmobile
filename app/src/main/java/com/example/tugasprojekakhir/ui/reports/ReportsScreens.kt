package com.tokoberas.app.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.tokoberas.app.data.Repository
import com.tokoberas.app.data.SalesReport
import com.tokoberas.app.data.StockReport
import com.tokoberas.app.ui.BaseVm
import com.tokoberas.app.ui.CollectMessages
import com.tokoberas.app.ui.DateButton
import com.tokoberas.app.ui.DateRangeRow
import com.tokoberas.app.ui.EmptyState
import com.tokoberas.app.ui.appViewModel
import com.tokoberas.app.util.Documents
import com.tokoberas.app.util.Exporter
import com.tokoberas.app.util.Fmt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import java.io.File
import java.time.LocalDate

class SalesReportVm(private val repo: Repository) : BaseVm() {
    var from by mutableStateOf(LocalDate.now())
    var to by mutableStateOf(LocalDate.now())
    var report by mutableStateOf<SalesReport?>(null)
    val store = repo.store.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun setFrom(d: LocalDate) { from = d; if (to.isBefore(d)) to = d }
    fun setTo(d: LocalDate) { to = minOf(d, LocalDate.now()); if (from.isAfter(to)) from = to }
    fun load() = launchSafe { report = repo.salesReport(from, to) }
}

class StockReportVm(private val repo: Repository) : BaseVm() {
    var day by mutableStateOf(LocalDate.now())
    var report by mutableStateOf<StockReport?>(null)
    val store = repo.store.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun load() = launchSafe { report = repo.stockReport(day) }
}

@Composable
private fun ExportRow(onPdf: () -> Unit, onCsv: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onPdf) { Text("Ekspor PDF") }
        OutlinedButton(onClick = onCsv) { Text("Ekspor CSV") }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** REQ-LTR-01..07 */
@Composable
fun SalesReportTab() {
    val vm = appViewModel { SalesReportVm(it.repo) }
    val ctx = LocalContext.current
    val store by vm.store.collectAsState()
    val host = remember { SnackbarHostState() }
    CollectMessages(vm, host)
    LaunchedEffect(vm.from, vm.to) { vm.load() }
    val r = vm.report

    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DateRangeRow(vm.from, vm.to, vm::setFrom, vm::setTo)
        SnackbarHost(host)
        if (r == null) return@Column
        if (r.count == 0 && r.voidCount == 0) { EmptyState("Belum ada transaksi pada periode ini."); return@Column }
        ExportRow(
            onPdf = {
                val f = File(Exporter.dir(ctx), "laporan_transaksi_${vm.from}_${vm.to}.pdf")
                Exporter.writePdf(f, Documents.salesLines(store, vm.from, vm.to, r, true), receipt = false)
                Exporter.share(ctx, f, "application/pdf")
            },
            onCsv = {
                val f = File(Exporter.dir(ctx), "laporan_transaksi_${vm.from}_${vm.to}.csv")
                Exporter.writeCsv(f, Documents.salesCsv(vm.from, vm.to, r))
                Exporter.share(ctx, f, "text/csv")
            },
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("Total penjualan", Fmt.rp(r.total), Modifier.weight(1f))
                        StatCard("Transaksi", r.count.toString(), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("Berat terjual", Fmt.kg(r.kg), Modifier.weight(1f))
                        StatCard("Rata-rata", Fmt.rp(r.avg), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("Estimasi laba kotor", Fmt.rp(r.profit), Modifier.weight(1f))
                        StatCard("Dibatalkan", r.voidCount.toString(), Modifier.weight(1f))
                    }
                    if (r.costMissing) Text("* Beras tanpa harga beli tidak dihitung pada laba.", style = MaterialTheme.typography.bodySmall)
                    Text("Per beras", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                }
            }
            items(r.rows) {
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text(it.name, fontWeight = FontWeight.Medium)
                        Text("${it.type} • ${it.quality}", style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                        Text(Fmt.rp(it.amount), fontWeight = FontWeight.Bold)
                        Text(Fmt.kg(it.qty), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item { Text("Per metode pembayaran", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
            items(r.byMethod.entries.toList()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(it.key); Text(Fmt.rp(it.value), fontWeight = FontWeight.Bold) }
            }
        }
    }
}

/** REQ-LST-01..07 */
@Composable
fun StockReportTab() {
    val vm = appViewModel { StockReportVm(it.repo) }
    val ctx = LocalContext.current
    val store by vm.store.collectAsState()
    val host = remember { SnackbarHostState() }
    CollectMessages(vm, host)
    LaunchedEffect(vm.day) { vm.load() }
    val r = vm.report

    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DateButton("Tanggal", vm.day, { vm.day = minOf(it, LocalDate.now()) })
        SnackbarHost(host)
        if (r == null) return@Column
        if (r.rows.isEmpty()) { EmptyState("Belum ada data stok."); return@Column }
        ExportRow(
            onPdf = {
                val f = File(Exporter.dir(ctx), "laporan_stok_${vm.day}.pdf")
                Exporter.writePdf(f, Documents.stockLines(store, vm.day, r, true), receipt = false)
                Exporter.share(ctx, f, "application/pdf")
            },
            onCsv = {
                val f = File(Exporter.dir(ctx), "laporan_stok_${vm.day}.csv")
                Exporter.writeCsv(f, Documents.stockCsv(vm.day, r))
                Exporter.share(ctx, f, "text/csv")
            },
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard("Total stok akhir", Fmt.kg(r.totalClose), Modifier.weight(1f))
                        StatCard("Nilai persediaan", Fmt.rp(r.inventoryValue), Modifier.weight(1f))
                    }
                    if (r.low.isNotEmpty()) {
                        Text("Stok menipis / habis (saat ini)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        r.low.forEach { Text("• ${it.name} (${it.quality}): ${Fmt.kg(it.stock)} / min ${Fmt.kg(it.minStock)}", style = MaterialTheme.typography.bodySmall) }
                    }
                    r.byType.forEach { (t, v) -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(t); Text(Fmt.kg(v)) } }
                    Text("Rincian per beras (kg)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                }
            }
            items(r.rows) {
                Card(Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("${it.name} (${it.quality})", fontWeight = FontWeight.Bold)
                        Text(
                            "Awal ${Fmt.num(it.open)} + Masuk ${Fmt.num(it.inQty)} − Terjual ${Fmt.num(it.sold)} ± Sesuai ${Fmt.num(it.adj)} = Akhir ${Fmt.num(it.close)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}
