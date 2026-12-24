package com.tokoberas.app.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.tokoberas.app.data.ItemForm
import com.tokoberas.app.data.Repository
import com.tokoberas.app.ui.AppTopBar
import com.tokoberas.app.ui.BaseVm
import com.tokoberas.app.ui.CollectMessages
import com.tokoberas.app.ui.ConfirmDialog
import com.tokoberas.app.ui.SimpleDropdown
import com.tokoberas.app.ui.appViewModel
import com.tokoberas.app.util.Fmt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ItemFormVm(private val repo: Repository) : BaseVm() {
    val types = repo.riceTypes.map { l -> l.map { it.name } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val qualities = repo.riceQualities.map { l -> l.map { it.name } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var oldSellPrice by mutableStateOf(0L)
    var loaded by mutableStateOf<ItemForm?>(null)

    fun load(id: Long) = launchSafe {
        loaded = if (id == 0L) ItemForm() else repo.getItem(id)?.let {
            oldSellPrice = it.sellPrice
            ItemForm(it.id, it.code, it.name, it.type, it.quality, it.sellPrice, it.buyPrice, it.stock, it.minStock, it.note)
        }
    }

    fun save(f: ItemForm, onDone: () -> Unit) = launchSafe("Data beras disimpan", onDone) { repo.saveItem(f) }
    fun addType(n: String) = launchSafe { repo.addType(n) }
    fun addQuality(n: String) = launchSafe { repo.addQuality(n) }
}

/** REQ-INV-01..04. Mode ubah tidak mengubah stok (stok hanya lewat fitur Stok). */
@Composable
fun ItemFormScreen(itemId: Long, onBack: () -> Unit) {
    val vm = appViewModel { ItemFormVm(it.repo) }
    val host = remember { SnackbarHostState() }
    CollectMessages(vm, host)
    LaunchedEffect(itemId) { vm.load(itemId) }
    val types by vm.types.collectAsState()
    val qualities by vm.qualities.collectAsState()
    val seed = vm.loaded
    val editing = itemId != 0L

    Scaffold(
        topBar = { AppTopBar(if (editing) "Ubah Beras" else "Tambah Beras", onBack = onBack) },
        snackbarHost = { SnackbarHost(host) },
    ) { pad ->
        if (seed == null) return@Scaffold
        var code by remember(seed) { mutableStateOf(seed.code) }
        var name by remember(seed) { mutableStateOf(seed.name) }
        var type by remember(seed) { mutableStateOf(seed.type) }
        var quality by remember(seed) { mutableStateOf(seed.quality) }
        var sell by remember(seed) { mutableStateOf(if (seed.sellPrice > 0) seed.sellPrice.toString() else "") }
        var buy by remember(seed) { mutableStateOf(seed.buyPrice?.toString() ?: "") }
        var stock by remember(seed) { mutableStateOf(if (seed.stock > 0) Fmt.num(seed.stock) else "") }
        var minStock by remember(seed) { mutableStateOf(if (seed.minStock > 0) Fmt.num(seed.minStock) else "") }
        var note by remember(seed) { mutableStateOf(seed.note) }
        var addMaster by remember { mutableStateOf<String?>(null) } // "type" | "quality"
        var confirmPrice by remember { mutableStateOf(false) }

        fun form() = ItemForm(
            id = itemId, code = code, name = name, type = type, quality = quality,
            sellPrice = Fmt.parseRp(sell) ?: 0L, buyPrice = Fmt.parseRp(buy),
            stock = Fmt.parseKg(stock) ?: 0.0, minStock = Fmt.parseKg(minStock) ?: 0.0, note = note,
        )

        fun submit() = vm.save(form(), onBack)

        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(name, { name = it.take(60) }, label = { Text("Nama beras *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(code, { code = it }, label = { Text(if (editing) "Kode" else "Kode (kosongkan untuk otomatis)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            SimpleDropdown("Jenis *", type, types, { type = it })
            TextButton(onClick = { addMaster = "type" }) { Text("+ Tambah jenis baru") }
            SimpleDropdown("Kualitas *", quality, qualities, { quality = it })
            TextButton(onClick = { addMaster = "quality" }) { Text("+ Tambah kualitas baru") }
            OutlinedTextField(sell, { sell = it.filter(Char::isDigit) }, label = { Text("Harga jual per kg (Rp) *") }, singleLine = true,
                prefix = { Text("Rp ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(buy, { buy = it.filter(Char::isDigit) }, label = { Text("Harga beli per kg (Rp)") }, singleLine = true,
                prefix = { Text("Rp ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
            if (!editing) {
                OutlinedTextField(stock, { stock = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text("Stok awal (kg)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            } else Text("Stok saat ini ${Fmt.kg(seed.stock)}. Ubah stok melalui menu Tambah Stok / Penyesuaian di Inventaris.")
            OutlinedTextField(minStock, { minStock = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text("Stok minimum (kg)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(note, { note = it }, label = { Text("Catatan") }, modifier = Modifier.fillMaxWidth())

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text("Batal") }
                Button(onClick = {
                    val newSell = Fmt.parseRp(sell) ?: 0L
                    // SAF-04: konfirmasi bila harga jual berubah lebih dari 50%
                    if (editing && vm.oldSellPrice > 0 && newSell > 0 &&
                        kotlin.math.abs(newSell - vm.oldSellPrice) * 2 > vm.oldSellPrice
                    ) confirmPrice = true else submit()
                }, modifier = Modifier.weight(1f)) { Text("Simpan") }
            }
        }

        if (confirmPrice) ConfirmDialog(
            "Harga berubah drastis", "Harga jual berubah dari ${Fmt.rp(vm.oldSellPrice)} menjadi ${Fmt.rp(Fmt.parseRp(sell) ?: 0)} (lebih dari 50%). Lanjutkan?", "Lanjutkan",
            onConfirm = { confirmPrice = false; submit() }, onDismiss = { confirmPrice = false },
        )

        addMaster?.let { kind ->
            var text by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { addMaster = null },
                title = { Text(if (kind == "type") "Jenis baru" else "Kualitas baru") },
                text = { OutlinedTextField(text, { text = it }, singleLine = true, label = { Text("Nama") }) },
                confirmButton = {
                    TextButton(enabled = text.isNotBlank(), onClick = {
                        if (kind == "type") { vm.addType(text); type = text.trim() } else { vm.addQuality(text); quality = text.trim() }
                        addMaster = null
                    }) { Text("Tambah") }
                },
                dismissButton = { TextButton(onClick = { addMaster = null }) { Text("Batal") } },
            )
        }
    }
}
