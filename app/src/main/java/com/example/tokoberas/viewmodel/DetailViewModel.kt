package com.example.tokoberas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.RepositoryDataBeras
import androidx.lifecycle.SavedStateHandle
import com.example.tokoberas.uicontroller.route.DestinasiDetail

class DetailViewModel(savedStateHandle: SavedStateHandle, private val repo: RepositoryDataBeras) : BaseViewModel() {
    private val idBeras: Int = checkNotNull(savedStateHandle[DestinasiDetail.itemIdArg])
    var beras by mutableStateOf<DataBeras?>(null)
        private set

    fun getSatuBeras() = jalankan { beras = repo.getSatuBeras(idBeras) }

    fun stokMasuk(jumlah: Double) = jalankan {
        val hasil = repo.stokMasuk(StokMasukRequest(idBeras, jumlah))
        beras = repo.getSatuBeras(idBeras)
        pesan = hasil
    }

    fun sesuaikan(stokFisik: Double, alasan: String) = jalankan {
        val hasil = repo.sesuaikanStok(PenyesuaianRequest(idBeras, stokFisik, alasan))
        beras = repo.getSatuBeras(idBeras)
        pesan = hasil
    }

    fun hapusBeras(selesai: () -> Unit) = jalankan {
        repo.hapusBeras(idBeras)
        selesai()
    }
}
