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
import java.time.LocalDate

@Composable
fun LaporanScreen(
    navigateBack: () -> Unit,
    viewModel: LaporanViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    var tanggal by remember { mutableStateOf(LocalDate.now().toString()) }
    LaunchedEffect(Unit) { viewModel.muat(tanggal) }

    Halaman(DestinasiLaporan.title, viewModel, navigateBack) {
        Isian("Tanggal (YYYY-MM-DD)", tanggal, { tanggal = it })
        Button(onClick = { viewModel.muat(tanggal) }) { Text("Tampilkan") }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(Ukuran.kecil)) {
            viewModel.transaksi?.let { t ->
                item {
                    Column {
                        Text("Penjualan", style = MaterialTheme.typography.titleLarge)
                        Text("Transaksi: ${t.jumlah_transaksi} (batal ${t.jumlah_dibatalkan})")
                        Text("Total: ${rupiah(t.total_penjualan)}")
                        Text("Berat terjual: ${t.total_berat_kg} kg")
                        Text("Rata-rata: ${rupiah(t.rata_rata_transaksi)}")
                        Text("Estimasi laba kotor: ${rupiah(t.estimasi_laba_kotor)}")
                    }
                }
            }
            viewModel.stok?.let { s ->
                item {
                    Column {
                        Text("Stok", style = MaterialTheme.typography.titleLarge)
                        Text("Total: ${s.total_stok_kg} kg")
                        Text("Nilai persediaan: ${rupiah(s.nilai_persediaan)}")
                    }
                }
                items(s.beras) { b ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(Ukuran.sedang)) {
                            Text(b.nama + if (b.menipis) " (menipis)" else "")
                            Text("Awal ${b.stok_awal} + masuk ${b.masuk} - terjual ${b.terjual}")
                            Text("Penyesuaian ${b.penyesuaian}, akhir ${b.stok_akhir} kg")
                        }
                    }
                }
            }
        }
    }
}
