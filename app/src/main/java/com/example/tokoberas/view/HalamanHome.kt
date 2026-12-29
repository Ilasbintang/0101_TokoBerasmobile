package com.example.tokoberas.view

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.Sesi
import com.example.tokoberas.ui.theme.Ukuran
import com.example.tokoberas.uicontroller.route.*
import com.example.tokoberas.viewmodel.*
import com.example.tokoberas.viewmodel.provider.PenyediaViewModel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    navigateToItemEntry: () -> Unit,
    navigateToItemUpdate: (Int) -> Unit,
    navigateTo: (String) -> Unit,
    viewModel: HomeViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    var cari by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.loadBeras() }

    Halaman(
        title = DestinasiHome.title,
        vm = viewModel,
        fab = {
            if (Sesi.pemilik) FloatingActionButton(onClick = navigateToItemEntry) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Beras")
            }
        }
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Ukuran.kecil)) {
            Button(onClick = { navigateTo(DestinasiKasir.route) }) { Text("Kasir") }
            OutlinedButton(onClick = { navigateTo(DestinasiRiwayat.route) }) { Text("Riwayat") }
            if (Sesi.pemilik) {
                OutlinedButton(onClick = { navigateTo(DestinasiLaporan.route) }) { Text("Laporan") }
            }
            TextButton(onClick = viewModel::logout) { Text("Keluar") }
        }
        Isian("Cari nama beras", cari, { cari = it })
        TextButton(onClick = viewModel::loadBeras) { Text("Muat ulang") }
        DaftarBeras(
            itemBeras = viewModel.listBeras.filter { it.nama.contains(cari, ignoreCase = true) },
            onBerasClick = navigateToItemUpdate,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DaftarBeras(itemBeras: List<DataBeras>, onBerasClick: (Int) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Ukuran.kecil)) {
        if (itemBeras.isEmpty()) item { Text("Belum ada data beras") }
        items(itemBeras, key = { it.id }) { ItemBeras(it, onClick = { onBerasClick(it.id) }) }
    }
}

@Composable
fun ItemBeras(beras: DataBeras, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Ukuran.sedang)) {
            Text(beras.nama, style = MaterialTheme.typography.titleLarge)
            Text("${beras.jenis?.nama.orEmpty()} • ${beras.kualitas?.nama.orEmpty()}")
            Text("${rupiah(beras.harga_jual)}/kg")
            Text(
                "Stok ${beras.stok} kg (${beras.status_stok})",
                color = if (beras.status_stok == "Aman") MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.error
            )
        }
    }
}
