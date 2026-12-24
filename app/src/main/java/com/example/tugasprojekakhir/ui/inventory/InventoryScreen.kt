package com.tokoberas.app.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.tokoberas.app.data.Repository
import com.tokoberas.app.data.RiceItem
import com.tokoberas.app.data.Role
import com.tokoberas.app.ui.AppTopBar
import com.tokoberas.app.ui.BaseVm
import com.tokoberas.app.ui.CollectMessages
import com.tokoberas.app.ui.ConfirmDialog
import com.tokoberas.app.ui.DateButton
import com.tokoberas.app.ui.EmptyState
import com.tokoberas.app.ui.LogoutButton
import com.tokoberas.app.ui.SimpleDropdown
import com.tokoberas.app.ui.appViewModel
import com.tokoberas.app.util.Fmt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

enum class SortBy(val label: String) { NAME("Nama"), PRICE("Harga"), STOCK("Stok") }

class InventoryVm(private val repo: Repository, val isOwner: Boolean) : BaseVm() {
    val items = repo.observeItems().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var query by mutableStateOf("")
    var type by mutableStateOf<String?>(null)
    var quality by mutableStateOf<String?>(null)
    var sort by mutableStateOf(SortBy.NAME)
    var showArchived by mutableStateOf(false)
    val adjustReasons get() = repo.adjustReasons

    fun filtered(all: List<RiceItem>): List<RiceItem> =
        all.filter {
            (showArchived || it.active) &&
                (type == null || it.type == type) && (quality == null || it.quality == quality) &&
                (query.isBlank() || it.name.contains(query, true) || it.code.contains(query, true))
        }.let { l ->
            when (sort) {
                SortBy.NAME -> l.sortedBy { it.name.lowercase() }
                SortBy.PRICE -> l.sortedBy { it.sellPrice }
                SortBy.STOCK -> l.sortedBy { it.stock }
            }
        }

    fun remove(id: Long) = launchSafe {
        val archived = repo.removeItem(id)
        messages.tryEmit(if (archived) "Beras memiliki riwayat transaksi, sehingga diarsipkan (nonaktif)" else "Beras dihapus")
    }

    fun setActive(id: Long, active: Boolean) = launchSafe("Status beras diperbarui") { repo.setItemActive(id, active) }

    fun addStock(id: Long, qty: Double, buy: Long?, supplier: String, note: String, date: LocalDate, onDone: () -> Unit) =
        launchSafe("Stok masuk dicatat", onDone) { repo.addStock(id, qty, buy, supplier, note, date) }

    fun adjust(id: Long, physical: Double, reason: String, onDone: () -> Unit) =
        launchSafe("Penyesuaian stok dicatat", onDone) { repo.adjustStock(id, physical, reason) }
}

@Composable
fun InventoryScreen(onAdd: () -> Unit, onEdit: (Long) -> Unit, onHistory: (Long) -> Unit) {
    val vm = appViewModel { InventoryVm(it.repo, it.session.user.value?.role == Role.OWNER) }
    val all by vm.items.collectAsState()
    val host = remember { SnackbarHostState() }
    CollectMessages(vm, host)

    var menuFor by remember { mutableStateOf<Long?>(null) }
    var stockIn by remember { mutableStateOf<RiceItem?>(null) }
    var adjust by remember { mutableStateOf<RiceItem?>(null) }
    var delete by remember { mutableStateOf<RiceItem?>(null) }
    var sortMenu by remember { mutableStateOf(false) }

    val shown = vm.filtered(all)
    val types = all.map { it.type }.distinct().sorted()
    val qualities = all.map { it.quality }.distinct().sorted()

    Scaffold(
        topBar = {
            AppTopBar("Inventaris", actions = {
                if (vm.isOwner) TextButton(onClick = { onHistory(-1L) }) { Text("Riwayat Mutasi") }
                LogoutButton()
            })
        },
        snackbarHost = { SnackbarHost(host) },
        floatingActionButton = { if (vm.isOwner) FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, "Tambah Beras") } },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 12.dp)) {
            OutlinedTextField(
                vm.query, { vm.query = it }, singleLine = true, label = { Text("Cari nama / kode") },
                leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                item { FilterChip(vm.type == null, { vm.type = null }, label = { Text("Semua jenis") }) }
                items(types) { t -> FilterChip(vm.type == t, { vm.type = if (vm.type == t) null else t }, label = { Text(t) }) }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                item { FilterChip(vm.quality == null, { vm.quality = null }, label = { Text("Semua kualitas") }) }
                items(qualities) { q -> FilterChip(vm.quality == q, { vm.quality = if (vm.quality == q) null else q }, label = { Text(q) }) }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column {
                    AssistChip(onClick = { sortMenu = true }, label = { Text("Urut: ${vm.sort.label}") })
                    DropdownMenu(sortMenu, { sortMenu = false }) {
                        SortBy.values().forEach { s -> DropdownMenuItem(text = { Text(s.label) }, onClick = { vm.sort = s; sortMenu = false }) }
                    }
                }
                if (vm.isOwner) FilterChip(vm.showArchived, { vm.showArchived = !vm.showArchived }, label = { Text("Tampilkan arsip") })
            }

            if (shown.isEmpty()) EmptyState(if (all.isEmpty()) "Belum ada data beras." else "Tidak ada beras yang cocok.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                items(shown, key = { it.id }) { item ->
                    val low = item.stock <= item.minStock
                    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
                        Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.name + if (!item.active) " (arsip)" else "", fontWeight = FontWeight.Bold)
                                Text("${item.code} • ${item.type} • ${item.quality}", style = MaterialTheme.typography.bodySmall)
                                Text("Jual ${Fmt.rp(item.sellPrice)}/kg" + (item.buyPrice?.takeIf { vm.isOwner }?.let { " • Beli ${Fmt.rp(it)}/kg" } ?: ""), style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(Fmt.kg(item.stock), fontWeight = FontWeight.Bold)
                                if (item.stock <= 0) Text("Habis", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelMedium)
                                else if (low) Text("Stok Menipis", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelMedium)
                            }
                            if (vm.isOwner) {
                                Column {
                                    IconButton(onClick = { menuFor = item.id }) { Icon(Icons.Default.MoreVert, "Menu") }
                                    DropdownMenu(menuFor == item.id, { menuFor = null }) {
                                        DropdownMenuItem(text = { Text("Ubah") }, onClick = { menuFor = null; onEdit(item.id) })
                                        DropdownMenuItem(text = { Text("Tambah Stok") }, onClick = { menuFor = null; stockIn = item })
                                        DropdownMenuItem(text = { Text("Penyesuaian Stok") }, onClick = { menuFor = null; adjust = item })
                                        DropdownMenuItem(text = { Text("Riwayat Mutasi") }, onClick = { menuFor = null; onHistory(item.id) })
                                        if (!item.active) DropdownMenuItem(text = { Text("Aktifkan") }, onClick = { menuFor = null; vm.setActive(item.id, true) })
                                        else DropdownMenuItem(text = { Text("Hapus / Arsipkan") }, onClick = { menuFor = null; delete = item })
                                    }
                                }
                            } else Row(Modifier.padding(end = 12.dp)) {}
                        }
                    }
                }
            }
        }
    }

    delete?.let {
        ConfirmDialog("Hapus ${it.name}?", "Jika sudah memiliki riwayat transaksi, beras hanya diarsipkan. Tindakan ini tidak dapat diurungkan.", "Hapus",
            onConfirm = { vm.remove(it.id); delete = null }, onDismiss = { delete = null })
    }
    stockIn?.let { item -> StockInDialog(item, onDismiss = { stockIn = null }, onSave = { q, b, s, n, d -> vm.addStock(item.id, q, b, s, n, d) { stockIn = null } }) }
    adjust?.let { item -> AdjustDialog(item, vm.adjustReasons, onDismiss = { adjust = null }, onSave = { p, r -> vm.adjust(item.id, p, r) { adjust = null } }) }
}

/** REQ-STK-01: formulir stok masuk. */
@Composable
private fun StockInDialog(item: RiceItem, onDismiss: () -> Unit, onSave: (Double, Long?, String, String, LocalDate) -> Unit) {
    var qty by remember { mutableStateOf("") }
    var buy by remember { mutableStateOf(item.buyPrice?.toString() ?: "") }
    var supplier by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    val q = Fmt.parseKg(qty)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tambah Stok: ${item.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stok saat ini ${Fmt.kg(item.stock)}")
                OutlinedTextField(qty, { qty = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text("Jumlah (kg) *") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(buy, { buy = it.filter(Char::isDigit) }, label = { Text("Harga beli per kg (Rp)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(supplier, { supplier = it }, label = { Text("Pemasok") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Catatan") }, modifier = Modifier.fillMaxWidth())
                DateButton("Tanggal", date, { date = it })
            }
        },
        confirmButton = { TextButton(enabled = q != null && q > 0, onClick = { onSave(q!!, Fmt.parseRp(buy), supplier, note, date) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

/** REQ-STK-03: penyesuaian stok (stok opname). */
@Composable
private fun AdjustDialog(item: RiceItem, reasons: List<String>, onDismiss: () -> Unit, onSave: (Double, String) -> Unit) {
    var physical by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    val p = Fmt.parseKg(physical)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Penyesuaian: ${item.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Stok sistem ${Fmt.kg(item.stock)}")
                OutlinedTextField(physical, { physical = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text("Stok fisik (kg) *") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                if (p != null) Text("Selisih: ${Fmt.num(Fmt.round2(p - item.stock))} kg")
                SimpleDropdown("Alasan *", reason, reasons, { reason = it })
            }
        },
        confirmButton = { TextButton(enabled = p != null && reason.isNotBlank(), onClick = { onSave(p!!, reason) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
