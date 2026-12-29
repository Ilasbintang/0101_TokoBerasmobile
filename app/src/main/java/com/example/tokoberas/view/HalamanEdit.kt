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
fun EditBerasScreen(
    navigateBack: () -> Unit,
    viewModel: EditViewModel = viewModel(factory = PenyediaViewModel.Factory)
) {
    LaunchedEffect(Unit) { viewModel.muat() }
    Halaman(DestinasiEdit.title, viewModel, navigateBack) {
        EntryBerasBody(viewModel, baru = false, onSaveClick = { viewModel.editBeras(selesai = navigateBack) })
    }
    if (viewModel.mintaKonfirmasi) {
        AlertDialog(
            onDismissRequest = { viewModel.mintaKonfirmasi = false },
            title = { Text("Konfirmasi harga") },
            text = { Text("Harga jual berubah lebih dari 50%. Tetap simpan?") },
            confirmButton = {
                TextButton(onClick = { viewModel.editBeras(true, navigateBack) }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.mintaKonfirmasi = false }) { Text("Batal") }
            }
        )
    }
}
