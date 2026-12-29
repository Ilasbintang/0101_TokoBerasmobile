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
fun RiwayatScreen(
    navigateBack: () -> Unit,
    viewModel: RiwayatViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    var alasan by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { viewModel.muat() }

    Halaman(DestinasiRiwayat.title, viewModel, navigateBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(Ukuran.kecil)) {
            if (viewModel.listTransaksi.isEmpty()) item { Text("Belum ada transaksi") }
            items(viewModel.listTransaksi, key = { it.id }) { trx ->
                Card(onClick = { alasan = ""; viewModel.buka(trx.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(Ukuran.sedang)) {
                        Text(trx.nomor, style = MaterialTheme.typography.titleMedium)
                        Text("${rupiah(trx.total)} • ${trx.metode} • ${trx.status}")
                    }
                }
            }
        }
    }
    viewModel.dipilih?.let { trx ->
        val bisaBatal = Sesi.pemilik && trx.status == "SELESAI"
        AlertDialog(
            onDismissRequest = { viewModel.dipilih = null },
            title = { Text("${trx.nomor} (${trx.status})") },
            text = {
                Column {
                    Text("Kasir: ${trx.kasir?.nama.orEmpty()}")
                    Box(Modifier.weight(1f, fill = false)) { IsiStruk(trx) }
                    if (bisaBatal) Isian("Alasan pembatalan", alasan, { alasan = it })
                }
            },
            confirmButton = { TextButton(onClick = { viewModel.dipilih = null }) { Text("Tutup") } },
            dismissButton = {
                if (bisaBatal) TextButton(
                    onClick = { viewModel.batalkan(trx.id, alasan) },
                    enabled = alasan.isNotBlank()
                ) { Text("Batalkan transaksi") }
            }
        )
    }
}
