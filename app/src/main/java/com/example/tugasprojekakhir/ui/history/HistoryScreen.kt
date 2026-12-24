package com.tokoberas.app.ui.history

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.tokoberas.app.data.Repository
import com.tokoberas.app.data.Role
import com.tokoberas.app.data.SalesTransaction
import com.tokoberas.app.data.TxStatus
import com.tokoberas.app.data.TxWithItems
import com.tokoberas.app.ui.BaseVm
import com.tokoberas.app.ui.DateRangeRow
import com.tokoberas.app.ui.EmptyState
import com.tokoberas.app.ui.appViewModel
import com.tokoberas.app.ui.pos.ReceiptDialog
import com.tokoberas.app.util.Fmt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryVm(private val repo: Repository, val isOwner: Boolean) : BaseVm() {
    var from by mutableStateOf(LocalDate.now())
    var to by mutableStateOf(LocalDate.now())
    var query by mutableStateOf("")
    var detail by mutableStateOf<TxWithItems?>(null)

    val list = snapshotFlow { Pair(from, to) }
        .flatMapLatest { (f, t) -> repo.observeTransactions(f, t) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList<SalesTransaction>())

    fun setFrom(d: LocalDate) { from = d; if (to.isBefore(d)) to = d }
    fun setTo(d: LocalDate) { to = minOf(d, LocalDate.now()); if (from.isAfter(to)) from = to }

    fun open(id: Long) = launchSafe { detail = repo.getTransaction(id) }
    fun close() { detail = null }
    fun void(id: Long, reason: String) = launchSafe("Transaksi dibatalkan") { repo.voidTransaction(id, reason) }
}

/** REQ-TRX-01/02: daftar dan detail transaksi. */
@Composable
fun HistoryTab() {
    val vm = appViewModel { HistoryVm(it.repo, it.session.user.value?.role == Role.OWNER) }
    val all by vm.list.collectAsState()
    val shown = all.filter { vm.query.isBlank() || it.number.contains(vm.query, true) }

    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        DateRangeRow(vm.from, vm.to, vm::setFrom, vm::setTo)
        OutlinedTextField(vm.query, { vm.query = it }, singleLine = true, label = { Text("Cari nomor transaksi") }, modifier = Modifier.fillMaxWidth())
        if (shown.isEmpty()) EmptyState("Belum ada transaksi pada periode ini.")
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(shown, key = { it.id }) { t ->
                val voided = t.status == TxStatus.BATAL
                Card(Modifier.fillMaxWidth().clickable { vm.open(t.id) }, elevation = CardDefaults.cardElevation(1.dp)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.number, fontWeight = FontWeight.Bold)
                            Text("${Fmt.dateTime(t.time)} • ${t.cashierName}", style = MaterialTheme.typography.bodySmall)
                            Text(t.method + if (voided) " • DIBATALKAN" else "", style = MaterialTheme.typography.bodySmall,
                                color = if (voided) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(Fmt.rp(t.total), fontWeight = FontWeight.Bold, textDecoration = if (voided) TextDecoration.LineThrough else null)
                    }
                }
            }
        }
    }
    vm.detail?.let { d ->
        ReceiptDialog(d, onDismiss = { vm.close() }, onVoid = if (vm.isOwner) ({ reason: String -> vm.void(d.tx.id, reason) }) else null)
    }
}
