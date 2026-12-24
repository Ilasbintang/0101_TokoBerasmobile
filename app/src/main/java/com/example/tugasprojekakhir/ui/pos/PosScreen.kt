package com.tokoberas.app.ui.pos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import com.tokoberas.app.Prefs
import com.tokoberas.app.data.CartLine
import com.tokoberas.app.data.PayMethod
import com.tokoberas.app.data.Repository
import com.tokoberas.app.data.RiceItem
import com.tokoberas.app.data.Role
import com.tokoberas.app.data.TxWithItems
import com.tokoberas.app.ui.AppTopBar
import com.tokoberas.app.ui.BaseVm
import com.tokoberas.app.ui.CollectMessages
import com.tokoberas.app.ui.ConfirmDialog
import com.tokoberas.app.ui.EmptyState
import com.tokoberas.app.ui.LocalContainer
import com.tokoberas.app.ui.LogoutButton
import com.tokoberas.app.ui.appViewModel
import com.tokoberas.app.util.Fmt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class PosVm(private val repo: Repository, private val prefs: Prefs, val isOwner: Boolean) : BaseVm() {
    val items = repo.observeItems()
        .map { l -> l.filter { it.active } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    var query by mutableStateOf("")
    var typeFilter by mutableStateOf<String?>(null)
    var cart by mutableStateOf<List<CartLine>>(emptyList())
        private set
    var discountText by mutableStateOf("")

    val subtotal: Long get() = cart.sumOf { it.subtotal }
    val discount: Long get() = if (isOwner) (Fmt.parseRp(discountText) ?: 0L) else 0L
    val total: Long get() = (subtotal - discount).coerceAtLeast(0)

    init {
        // POS-11: pulihkan draf keranjang
        launchSafe {
            val pairs = prefs.cartDraft.split(";").mapNotNull {
                val p = it.split(":")
                if (p.size == 2) (p[0].toLongOrNull() ?: return@mapNotNull null) to (p[1].toDoubleOrNull() ?: return@mapNotNull null) else null
            }
            val found = repo.getItems(pairs.map { it.first }).filter { it.active }.associateBy { it.id }
            cart = pairs.mapNotNull { (id, q) -> found[id]?.takeIf { q <= it.stock }?.let { CartLine(it, q) } }
        }
    }

    private fun persist() {
        prefs.cartDraft = cart.joinToString(";") { "${it.item.id}:${it.qty}" }
    }

    fun inCart(id: Long): Double = cart.firstOrNull { it.item.id == id }?.qty ?: 0.0

    private fun latest(item: RiceItem) = items.value.firstOrNull { it.id == item.id } ?: item

    /** POS-02/04/05. @return pesan kesalahan, atau null jika berhasil. */
    fun addToCart(item: RiceItem, qty: Double): String? {
        val it = latest(item)
        if (qty < 0.05) return "Berat minimal 0,05 kg"
        val available = it.stock - inCart(it.id)
        if (qty > available + 1e-9) return "Stok tidak cukup (tersedia ${Fmt.kg(available.coerceAtLeast(0.0))})"
        val existing = cart.firstOrNull { l -> l.item.id == it.id }
        cart = if (existing != null) cart.map { l -> if (l.item.id == it.id) CartLine(it, Fmt.round2(l.qty + qty)) else l }
        else cart + CartLine(it, qty)
        persist()
        return null
    }

    fun setQty(item: RiceItem, qty: Double): String? {
        val it = latest(item)
        if (qty < 0.05) return "Berat minimal 0,05 kg"
        if (qty > it.stock + 1e-9) return "Stok tidak cukup (tersedia ${Fmt.kg(it.stock)})"
        cart = cart.map { l -> if (l.item.id == it.id) CartLine(it, qty) else l }
        persist()
        return null
    }

    fun remove(id: Long) { cart = cart.filter { it.item.id != id }; persist() }

    fun clear() { cart = emptyList(); discountText = ""; persist() }

    fun checkout(method: String, paid: Long, onDone: (TxWithItems) -> Unit) {
        var result: TxWithItems? = null
        launchSafe(onDone = { result?.let(onDone) }) {
            result = repo.checkout(cart, discount, method, paid)
            clear()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen() {
    val c = LocalContainer.current
    val vm = appViewModel { PosVm(it.repo, it.prefs, it.session.user.value?.role == Role.OWNER) }
    val items by vm.items.collectAsState()
    val host = remember { SnackbarHostState() }
    CollectMessages(vm, host)

    var addTarget by remember { mutableStateOf<RiceItem?>(null) }
    var editTarget by remember { mutableStateOf<RiceItem?>(null) }
    var showCart by remember { mutableStateOf(false) }
    var showPay by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var receipt by remember { mutableStateOf<TxWithItems?>(null) }

    val types = items.map { it.type }.distinct().sorted()
    val shown = items.filter {
        (vm.typeFilter == null || it.type == vm.typeFilter) &&
            (vm.query.isBlank() || it.name.contains(vm.query, true) || it.code.contains(vm.query, true) || it.quality.contains(vm.query, true))
    }

    Scaffold(
        topBar = { AppTopBar("Kasir", actions = { LogoutButton() }) },
        snackbarHost = { SnackbarHost(host) },
        bottomBar = {
            if (vm.cart.isNotEmpty()) {
                Surface(tonalElevation = 6.dp) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Keranjang (${vm.cart.size} item)", style = MaterialTheme.typography.bodySmall)
                            Text(Fmt.rp(vm.total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        Button(onClick = { showCart = true }) { Text("Lihat Keranjang") }
                    }
                }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).padding(horizontal = 12.dp)) {
            OutlinedTextField(
                vm.query, { vm.query = it }, singleLine = true, label = { Text("Cari beras") },
                leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                item { FilterChip(vm.typeFilter == null, { vm.typeFilter = null }, label = { Text("Semua") }) }
                items(types) { t -> FilterChip(vm.typeFilter == t, { vm.typeFilter = if (vm.typeFilter == t) null else t }, label = { Text(t) }) }
            }
            if (shown.isEmpty()) EmptyState("Belum ada beras. Tambahkan di menu Inventaris.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown, key = { it.id }) { item ->
                    val available = item.stock - vm.inCart(item.id)
                    val empty = available <= 0.0
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !empty) { addTarget = item },
                        colors = CardDefaults.cardColors(containerColor = if (empty) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(1.dp),
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Bold)
                                Text("${item.type} • ${item.quality}", style = MaterialTheme.typography.bodySmall)
                                Text(Fmt.rp(item.sellPrice) + " / kg", color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                if (item.stock <= 0) "Habis" else "Stok ${Fmt.kg(available.coerceAtLeast(0.0))}",
                                color = if (empty) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }

    addTarget?.let { item ->
        QtyDialog(item, "", available = item.stock - vm.inCart(item.id), title = "Tambah ke keranjang", validate = { vm.addToCart(item, it) }, onDismiss = { addTarget = null })
    }
    editTarget?.let { item ->
        QtyDialog(item, Fmt.num(vm.inCart(item.id)), available = item.stock, title = "Ubah berat", validate = { vm.setQty(item, it) }, onDismiss = { editTarget = null })
    }

    if (showCart) {
        ModalBottomSheet(onDismissRequest = { showCart = false }) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Keranjang", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (vm.cart.isEmpty()) Text("Keranjang kosong.")
                vm.cart.forEach { l ->
                    Row(Modifier.fillMaxWidth().clickable { editTarget = l.item }, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${l.item.name} (${l.item.quality})", fontWeight = FontWeight.Medium)
                            Text("${Fmt.kg(l.qty)} × ${Fmt.rp(l.item.sellPrice)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(Fmt.rp(l.subtotal), fontWeight = FontWeight.Bold)
                        IconButton(onClick = { vm.remove(l.item.id) }) { Icon(Icons.Default.Delete, "Hapus") }
                    }
                }
                if (vm.cart.isNotEmpty()) {
                    if (vm.isOwner) {
                        OutlinedTextField(
                            vm.discountText, { vm.discountText = it.filter(Char::isDigit) }, singleLine = true, label = { Text("Diskon (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Subtotal"); Text(Fmt.rp(vm.subtotal)) }
                    if (vm.discount > 0) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Diskon"); Text("-" + Fmt.rp(vm.discount)) }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(Fmt.rp(vm.total), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirmClear = true }, modifier = Modifier.weight(1f)) { Text("Kosongkan") }
                        Button(onClick = { showPay = true }, enabled = vm.discount <= vm.subtotal, modifier = Modifier.weight(1f)) { Text("Bayar") }
                    }
                }
            }
        }
    }

    if (confirmClear) ConfirmDialog("Kosongkan keranjang?", "Seluruh item di keranjang akan dihapus.", "Kosongkan",
        onConfirm = { vm.clear(); confirmClear = false; showCart = false }, onDismiss = { confirmClear = false })

    if (showPay) PaymentDialog(
        total = vm.total,
        onDismiss = { showPay = false },
        onConfirm = { method, paid ->
            vm.checkout(method, paid) { receipt = it; showPay = false; showCart = false }
        },
    )

    receipt?.let { ReceiptDialog(it, onDismiss = { receipt = null }) }
}

/** Input berat (kg) dengan tombol cepat. [validate] mengembalikan pesan kesalahan atau null bila sukses. */
@Composable
private fun QtyDialog(item: RiceItem, initial: String, available: Double, title: String, validate: (Double) -> String?, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    val qty = Fmt.parseKg(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${item.name} (${item.quality}) • ${Fmt.rp(item.sellPrice)}/kg • tersedia ${Fmt.kg(available.coerceAtLeast(0.0))}")
                OutlinedTextField(
                    text, { text = it.filter { ch -> ch.isDigit() || ch == ',' || ch == '.' }; error = null }, singleLine = true,
                    label = { Text("Berat (kg)") }, isError = error != null, supportingText = { error?.let { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth(),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(1.0, 2.0, 5.0, 10.0, 25.0)) { q ->
                        OutlinedButton(onClick = { text = Fmt.num(q); error = null }) { Text("${Fmt.num(q)}") }
                    }
                }
                if (qty != null && qty > 0) Text("Subtotal: " + Fmt.rp(Math.round(item.sellPrice * qty)), fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val q = Fmt.parseKg(text)
                if (q == null) error = "Masukkan berat yang valid"
                else validate(q)?.let { error = it } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun PaymentDialog(total: Long, onDismiss: () -> Unit, onConfirm: (String, Long) -> Unit) {
    var method by remember { mutableStateOf(PayMethod.TUNAI) }
    var paidText by remember { mutableStateOf("") }
    val paid = Fmt.parseRp(paidText) ?: 0L
    val cash = method == PayMethod.TUNAI
    val enough = !cash || paid >= total
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pembayaran") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Total: " + Fmt.rp(total), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PayMethod.all.forEach { m -> FilterChip(method == m, { method = m }, label = { Text(m) }) }
                }
                if (cash) {
                    OutlinedTextField(
                        paidText, { paidText = it.filter(Char::isDigit) }, singleLine = true, label = { Text("Uang diterima (Rp)") },
                        isError = paidText.isNotEmpty() && !enough, supportingText = { if (paidText.isNotEmpty() && !enough) Text("Uang diterima kurang dari total") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(onClick = { paidText = total.toString() }) { Text("Uang pas") }
                    if (enough && paidText.isNotEmpty()) Text("Kembalian: " + Fmt.rp(paid - total), fontWeight = FontWeight.Bold)
                } else {
                    Text("Pembayaran $method hanya dicatat; pastikan dana sudah diterima.", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = { TextButton(enabled = enough && total > 0, onClick = { onConfirm(method, paid) }) { Text("Konfirmasi") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
