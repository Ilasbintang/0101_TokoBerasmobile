package com.example.tokoberas.modeldata

import kotlinx.serialization.Serializable

@Serializable
data class DataUser(val id: Int, val nama: String, val role: String = "")

@Serializable
data class LoginRequest(val nama: String, val pin: String)

@Serializable
data class DataLogin(val accessToken: String, val refreshToken: String, val user: DataUser)

@Serializable
data class TokenRequest(val refreshToken: String)

@Serializable
data class DataToken(val accessToken: String)

@Serializable
data class StokMasukRequest(val rice_id: Int, val jumlah: Double)

@Serializable
data class PenyesuaianRequest(val rice_id: Int, val stok_fisik: Double, val alasan: String)

@Serializable
data class ItemRequest(val rice_id: Int, val berat: Double)

@Serializable
data class TransaksiRequest(
    val items: List<ItemRequest>,
    val metode: String,
    val uang_diterima: Int? = null,
    val diskon: Int = 0
)

@Serializable
data class BatalRequest(val alasan: String)

@Serializable
data class ItemTransaksi(val nama: String, val harga_jual: Int, val berat: Double, val subtotal: Int)

@Serializable
data class DataTransaksi(
    val id: Int,
    val nomor: String,
    val total: Int,
    val diskon: Int = 0,
    val metode: String,
    val uang_diterima: Int,
    val kembalian: Int,
    val status: String,
    val createdAt: String = "",
    val kasir: DataUser? = null,
    val items: List<ItemTransaksi> = emptyList()
)

@Serializable
data class LaporanTransaksi(
    val jumlah_transaksi: Int,
    val jumlah_dibatalkan: Int,
    val total_penjualan: Long,
    val total_berat_kg: Double,
    val rata_rata_transaksi: Long,
    val estimasi_laba_kotor: Long
)

@Serializable
data class BarisStok(
    val nama: String,
    val stok_awal: Double,
    val masuk: Double,
    val terjual: Double,
    val penyesuaian: Double,
    val stok_akhir: Double,
    val menipis: Boolean
)

@Serializable
data class LaporanStok(val total_stok_kg: Double, val nilai_persediaan: Long, val beras: List<BarisStok>)
