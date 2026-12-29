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
import java.text.NumberFormat
import java.util.Locale

fun rupiah(nilai: Number): String =
    "Rp" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID")).format(nilai)

// Kerangka halaman: judul, tombol kembali, indikator proses, dan pesan
@Composable
fun Halaman(
    title: String,
    vm: BaseViewModel,
    navigateBack: (() -> Unit)? = null,
    fab: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(
        topBar = { BerasTopAppBar(title, navigateBack != null, navigateUp = navigateBack ?: {}) },
        floatingActionButton = fab
    ) { innerPadding ->
        Column(
            modifier = Modifier.padding(innerPadding).imePadding().fillMaxSize().padding(horizontal = Ukuran.sedang),
            verticalArrangement = Arrangement.spacedBy(Ukuran.kecil)
        ) {
            if (vm.sibuk) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.pesan?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            content()
        }
    }
}

@Composable
fun Isian(
    label: String,
    nilai: String,
    ubah: (String) -> Unit,
    keyboard: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = nilai,
        onValueChange = ubah,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Pilihan(daftar: List<Pair<String, String>>, terpilih: String, pilih: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Ukuran.kecil)) {
        daftar.forEach { (nilai, label) ->
            FilterChip(selected = nilai == terpilih, onClick = { pilih(nilai) }, label = { Text(label) })
        }
    }
}
