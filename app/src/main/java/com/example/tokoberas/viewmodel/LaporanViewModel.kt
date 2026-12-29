package com.example.tokoberas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.RepositoryDataBeras

class LaporanViewModel(private val repo: RepositoryDataBeras) : BaseViewModel() {
    var transaksi by mutableStateOf<LaporanTransaksi?>(null)
        private set
    var stok by mutableStateOf<LaporanStok?>(null)
        private set

    fun muat(tanggal: String) = jalankan {
        transaksi = null
        stok = null
        transaksi = repo.laporanTransaksi(tanggal, tanggal)
        stok = repo.laporanStok(tanggal)
    }
}
