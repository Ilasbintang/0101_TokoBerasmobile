package com.example.tokoberas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.RepositoryDataBeras
import kotlin.math.roundToLong

class KasirViewModel(private val repo: RepositoryDataBeras) : BaseViewModel() {
    var listBeras by mutableStateOf<List<DataBeras>>(emptyList())
        private set
    var keranjang by mutableStateOf<Map<Int, String>>(emptyMap())   // id beras -> berat (kg)
        private set
    var struk by mutableStateOf<DataTransaksi?>(null)
        private set

    // Perkiraan untuk layar; total resmi dihitung server
    val total: Long
        get() = listBeras.sumOf { ((keranjang[it.id]?.keAngka() ?: 0.0) * it.harga_jual).roundToLong() }

    fun muat() = jalankan { listBeras = repo.getBeras() }

    fun isiBerat(id: Int, berat: String) {
        keranjang = keranjang + (id to berat)
    }

    fun bayar(metode: String, uang: Int?) = jalankan {
        val items = keranjang.filterValues { it.isNotBlank() }.map { (id, teks) ->
            ItemRequest(id, teks.keAngka() ?: throw Exception("Berat tidak valid"))
        }
        if (items.isEmpty()) throw Exception("Keranjang kosong")
        struk = repo.postTransaksi(TransaksiRequest(items, metode, uang))
        keranjang = emptyMap()
        listBeras = repo.getBeras()
    }

    fun tutupStruk() {
        struk = null
    }
}
