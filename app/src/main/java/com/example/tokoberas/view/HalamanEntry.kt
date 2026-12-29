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
fun EntryBerasScreen(
    navigateBack: () -> Unit,
    viewModel: EntryViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    LaunchedEffect(Unit) { viewModel.muat() }
    Halaman(DestinasiEntry.title, viewModel, navigateBack) {
        EntryBerasBody(viewModel, baru = true, onSaveClick = { viewModel.addBeras(navigateBack) })
    }
}

@Composable
fun EntryBerasBody(viewModel: EntryViewModel, baru: Boolean, onSaveClick: () -> Unit) {
    val state = viewModel.uiStateBeras
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Ukuran.kecil)
    ) {
        FormBeras(state.detailBeras, viewModel.listJenis, viewModel.listKualitas, baru, viewModel::updateUiState)
        Button(
            onClick = onSaveClick,
            enabled = state.isEntryValid && !viewModel.sibuk,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Simpan") }
    }
}

@Composable
fun FormBeras(
    detail: DetailBeras,
    listJenis: List<DataMaster>,
    listKualitas: List<DataMaster>,
    baru: Boolean,
    onValueChange: (DetailBeras) -> Unit
) {
    Isian("Nama beras*", detail.nama, { onValueChange(detail.copy(nama = it)) })
    Text("Jenis*")
    Pilihan(listJenis.map { "${it.id}" to it.nama }, "${detail.typeId}") {
        onValueChange(detail.copy(typeId = it.toInt()))
    }
    Text("Kualitas*")
    Pilihan(listKualitas.map { "${it.id}" to it.nama }, "${detail.qualityId}") {
        onValueChange(detail.copy(qualityId = it.toInt()))
    }
    Isian("Harga jual per kg*", detail.hargaJual, { onValueChange(detail.copy(hargaJual = it)) }, KeyboardType.Number)
    Isian("Harga beli per kg", detail.hargaBeli, { onValueChange(detail.copy(hargaBeli = it)) }, KeyboardType.Number)
    if (baru) {
        Isian("Stok awal (kg)", detail.stokAwal, { onValueChange(detail.copy(stokAwal = it)) }, KeyboardType.Decimal)
    }
    Isian("Stok minimum (kg)", detail.stokMinimum, { onValueChange(detail.copy(stokMinimum = it)) }, KeyboardType.Decimal)
    Isian("Catatan", detail.catatan, { onValueChange(detail.copy(catatan = it)) })
}
