package com.example.tokoberas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.RepositoryDataBeras

class RiwayatViewModel(private val repo: RepositoryDataBeras) : BaseViewModel() {
    var listTransaksi by mutableStateOf<List<DataTransaksi>>(emptyList())
        private set
    var dipilih by mutableStateOf<DataTransaksi?>(null)

    fun muat() = jalankan { listTransaksi = repo.getTransaksi() }
    fun buka(id: Int) = jalankan { dipilih = repo.getSatuTransaksi(id) }

    fun batalkan(id: Int, alasan: String) = jalankan {
        val hasil = repo.batalTransaksi(id, alasan)
        dipilih = null
        listTransaksi = repo.getTransaksi()
        pesan = hasil
    }
}
