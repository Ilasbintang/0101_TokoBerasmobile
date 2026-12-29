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

@Composable
fun KasirScreen(
    navigateBack: () -> Unit,
    viewModel: KasirViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    var metode by remember { mutableStateOf("TUNAI") }
    var uang by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.muat() }

    Halaman(DestinasiKasir.title, viewModel, navigateBack) {
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Ukuran.kecil)) {
            items(viewModel.listBeras, key = { it.id }) { beras ->
                Column {
                    Text("${beras.nama} • ${rupiah(beras.harga_jual)}/kg • stok ${beras.stok} kg")
                    Isian("Berat (kg)", viewModel.keranjang[beras.id].orEmpty(),
                        { viewModel.isiBerat(beras.id, it) }, KeyboardType.Decimal)
                }
            }
        }
        Text("Total: ${rupiah(viewModel.total)}", style = MaterialTheme.typography.titleLarge)
        Pilihan(listOf("TUNAI", "TRANSFER", "QRIS").map { it to it }, metode) { metode = it }
        if (metode == "TUNAI") Isian("Uang diterima", uang, { uang = it }, KeyboardType.Number)
        Button(
            onClick = { viewModel.bayar(metode, if (metode == "TUNAI") uang.toIntOrNull() else null) },
            enabled = viewModel.total > 0 && !viewModel.sibuk &&
                (metode != "TUNAI" || (uang.toLongOrNull() ?: 0L) >= viewModel.total),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Simpan transaksi") }
    }
    viewModel.struk?.let { trx ->
        AlertDialog(
            onDismissRequest = { viewModel.tutupStruk(); uang = "" },
            title = { Text(trx.nomor) },
            text = { IsiStruk(trx) },
            confirmButton = { TextButton(onClick = { viewModel.tutupStruk(); uang = "" }) { Text("Selesai") } }
        )
    }
}

@Composable
fun IsiStruk(trx: DataTransaksi) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        trx.items.forEach { Text("${it.nama}: ${it.berat} kg = ${rupiah(it.subtotal)}") }
        HorizontalDivider()
        if (trx.diskon > 0) Text("Diskon: ${rupiah(trx.diskon)}")
        Text("Total: ${rupiah(trx.total)}")
        Text("${trx.metode}: ${rupiah(trx.uang_diterima)}")
        Text("Kembalian: ${rupiah(trx.kembalian)}")
    }
}
