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
fun DetailBerasScreen(
    navigateToEditItem: (Int) -> Unit,
    navigateBack: () -> Unit,
    viewModel: DetailViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    var jumlah by remember { mutableStateOf("") }
    var alasan by remember { mutableStateOf("koreksi") }
    var konfirmasiHapus by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.getSatuBeras() }

    Halaman(DestinasiDetail.title, viewModel, navigateBack) {
        val beras = viewModel.beras ?: return@Halaman
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Ukuran.kecil)
        ) {
            ItemBeras(beras, onClick = {})
            Text("Kode: ${beras.kode}")
            Text("Stok minimum: ${beras.stok_minimum} kg")
            beras.catatan?.let { Text("Catatan: $it") }
            if (Sesi.pemilik) {
                beras.harga_beli?.let { Text("Harga beli: ${rupiah(it)}") }
                Button(onClick = { navigateToEditItem(beras.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Ubah data")
                }
                HorizontalDivider()
                Isian("Jumlah (kg)", jumlah, { jumlah = it }, KeyboardType.Decimal)
                Button(
                    onClick = { jumlah.keAngka()?.let { viewModel.stokMasuk(it); jumlah = "" } },
                    enabled = (jumlah.keAngka() ?: 0.0) > 0
                ) { Text("Catat stok masuk") }
                Text("Penyesuaian: isi jumlah dengan stok fisik, lalu pilih alasan")
                Pilihan(listOf("rusak", "susut", "hilang", "koreksi").map { it to it }, alasan) { alasan = it }
                OutlinedButton(
                    onClick = { jumlah.keAngka()?.let { viewModel.sesuaikan(it, alasan); jumlah = "" } },
                    enabled = (jumlah.keAngka() ?: -1.0) >= 0
                ) { Text("Sesuaikan stok") }
                HorizontalDivider()
                TextButton(onClick = { konfirmasiHapus = true }) {
                    Text("Hapus / arsipkan", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (konfirmasiHapus) {
        AlertDialog(
            onDismissRequest = { konfirmasiHapus = false },
            title = { Text("Hapus beras?") },
            text = { Text("Beras yang sudah punya riwayat akan diarsipkan.") },
            confirmButton = {
                TextButton(onClick = { konfirmasiHapus = false; viewModel.hapusBeras(navigateBack) }) { Text("Ya") }
            },
            dismissButton = { TextButton(onClick = { konfirmasiHapus = false }) { Text("Batal") } }
        )
    }
}
