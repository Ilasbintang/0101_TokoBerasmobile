package com.example.tokoberas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.RepositoryDataBeras
import androidx.lifecycle.SavedStateHandle
import com.example.tokoberas.uicontroller.route.DestinasiEdit

class EditViewModel(savedStateHandle: SavedStateHandle, repo: RepositoryDataBeras) : EntryViewModel(repo) {
    private val idBeras: Int = checkNotNull(savedStateHandle[DestinasiEdit.itemIdArg])
    var mintaKonfirmasi by mutableStateOf(false)

    override fun muat() = jalankan {
        muatMaster()
        updateUiState(repo.getSatuBeras(idBeras).toDetailBeras())
    }

    fun editBeras(konfirmasi: Boolean = false, selesai: () -> Unit) = jalankan {
        mintaKonfirmasi = false
        try {
            repo.editBeras(idBeras, uiStateBeras.detailBeras.toRequest(konfirmasi))
            selesai()
        } catch (e: Exception) {
            // REQ keamanan data: harga berubah lebih dari 50% perlu konfirmasi
            if (e.message?.contains("konfirmasi_harga") == true) mintaKonfirmasi = true else throw e
        }
    }
}
