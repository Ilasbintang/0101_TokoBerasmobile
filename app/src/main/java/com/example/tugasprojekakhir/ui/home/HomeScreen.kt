package com.tokoberas.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.tokoberas.app.data.Repository
import com.tokoberas.app.data.Role
import com.tokoberas.app.data.TxStatus
import com.tokoberas.app.ui.AppTopBar
import com.tokoberas.app.ui.BaseVm
import com.tokoberas.app.ui.LocalContainer
import com.tokoberas.app.ui.LogoutButton
import com.tokoberas.app.ui.appViewModel
import com.tokoberas.app.util.Fmt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

class HomeVm(repo: Repository) : BaseVm() {
    private val today = LocalDate.now()
    val todaySales = repo.observeTransactions(today, today)
        .map { list -> list.filter { it.status == TxStatus.SELESAI } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val lowStock = repo.observeItems()
        .map { l -> l.filter { it.active && it.stock <= it.minStock } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val store = repo.store.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

}

@Composable
fun HomeScreen(onOpenPos: () -> Unit, onOpenInventory: () -> Unit) {
    val c = LocalContainer.current
    val vm = appViewModel { HomeVm(it.repo) }
    val sales by vm.todaySales.collectAsState()
    val low by vm.lowStock.collectAsState()
    val store by vm.store.collectAsState()
    val user = c.session.user.collectAsState().value
    val isOwner = user?.role == Role.OWNER
    val week = 7L * 24 * 3600 * 1000
    val backupStale = isOwner && System.currentTimeMillis() - c.repo.lastBackup > week

    Scaffold(topBar = { AppTopBar(store?.name ?: "Beranda", actions = { LogoutButton() }) }) { pad ->
        LazyColumn(Modifier.padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Halo, ${user?.name.orEmpty()}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(Fmt.date(LocalDate.now()), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(if (isOwner) "Penjualan hari ini" else "Penjualan Anda hari ini")
                        Text(Fmt.rp(sales.sumOf { it.total }), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("${sales.size} transaksi")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenPos, modifier = Modifier.weight(1f)) { Text("Buka Kasir") }
                    OutlinedButton(onClick = onOpenInventory, modifier = Modifier.weight(1f)) { Text("Inventaris") }
                }
            }
            if (backupStale) item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Cadangan data terakhir lebih dari 7 hari yang lalu (atau belum pernah). Buat cadangan di menu Pengaturan.",
                        modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            item { Text("Stok menipis / habis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (low.isEmpty()) item { Text("Semua stok aman.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(low, key = { it.id }) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.tertiary)
                        Column(Modifier.weight(1f)) {
                            Text("${it.name} (${it.quality})", fontWeight = FontWeight.Medium)
                            Text("${it.type} • minimum ${Fmt.kg(it.minStock)}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(if (it.stock <= 0) "Habis" else Fmt.kg(it.stock), color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
