package com.tokoberas.app.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.tokoberas.app.data.MoveKind
import com.tokoberas.app.data.Repository
import com.tokoberas.app.data.StockMovement
import com.tokoberas.app.ui.AppTopBar
import com.tokoberas.app.ui.BaseVm
import com.tokoberas.app.ui.CollectMessages
import com.tokoberas.app.ui.DateRangeRow
import com.tokoberas.app.ui.EmptyState
import com.tokoberas.app.ui.appViewModel
import com.tokoberas.app.util.Fmt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class MoveFilter(val from: LocalDate, val to: LocalDate, val kind: String?)

@OptIn(ExperimentalCoroutinesApi::class)
class MovementsVm(private val repo: Repository, private val itemId: Long?) : BaseVm() {
    private val filter = MutableStateFlow(MoveFilter(LocalDate.now().minusDays(6), LocalDate.now(), null))
    val filterState: kotlinx.coroutines.flow.StateFlow<MoveFilter> = filter

    val movements = filter.flatMapLatest { f -> repo.observeMovements(f.from, f.to, itemId, f.kind) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList<StockMovement>())
    val names = repo.observeItems().map { l -> l.associate { it.id to it.name } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun setFrom(d: LocalDate) { filter.value = filter.value.copy(from = d, to = maxOf(d, filter.value.to)) }
    fun setTo(d: LocalDate) { filter.value = filter.value.copy(to = minOf(d, LocalDate.now()), from = minOf(filter.value.from, d)) }
    fun setKind(k: String?) { filter.value = filter.value.copy(kind = k) }
}

/** REQ-STK-06: riwayat mutasi dengan filter rentang tanggal, beras, dan jenis mutasi. */
@Composable
fun MovementsScreen(itemId: Long, onBack: () -> Unit) {
    val id = itemId.takeIf { it > 0 }
    val vm = appViewModel(key = "mv$itemId") { MovementsVm(it.repo, id) }
    val list by vm.movements.collectAsState()
    val names by vm.names.collectAsState()
    val host = remember { SnackbarHostState() }
    CollectMessages(vm, host)
    val f by vm.filterState.collectAsState()

    Scaffold(
        topBar = { AppTopBar(if (id == null) "Riwayat Mutasi Stok" else "Riwayat Mutasi: ${names[id].orEmpty()}", onBack = onBack) },
        snackbarHost = { SnackbarHost(host) },
    ) { pad ->
        Column(Modifier.padding(pad).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DateRangeRow(f.from, f.to, { vm.setFrom(it) }, { vm.setTo(it) })
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(f.kind == null, { vm.setKind(null) }, label = { Text("Semua") }) }
                items(listOf(MoveKind.AWAL, MoveKind.MASUK, MoveKind.JUAL, MoveKind.BATAL, MoveKind.SESUAI)) { k ->
                    FilterChip(f.kind == k, { vm.setKind(if (f.kind == k) null else k) }, label = { Text(kindLabel(k)) })
                }
            }
            if (list.isEmpty()) EmptyState("Belum ada mutasi pada periode ini.")
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(list, key = { it.id }) { m ->
                    Card(modifier = Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(1.dp)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${names[m.itemId].orEmpty()} • ${kindLabel(m.kind)}", fontWeight = FontWeight.Medium)
                                Text(Fmt.dateTime(m.time), style = MaterialTheme.typography.bodySmall)
                                if (m.reason.isNotBlank()) Text(m.reason, style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text((if (m.qty > 0) "+" else "") + Fmt.kg(m.qty), fontWeight = FontWeight.Bold,
                                    color = if (m.qty >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                Text("${Fmt.num(m.before)} → ${Fmt.num(m.after)}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

fun kindLabel(k: String) = when (k) {
    MoveKind.AWAL -> "Stok awal"
    MoveKind.MASUK -> "Masuk"
    MoveKind.JUAL -> "Penjualan"
    MoveKind.BATAL -> "Pembatalan"
    MoveKind.SESUAI -> "Penyesuaian"
    else -> k
}
