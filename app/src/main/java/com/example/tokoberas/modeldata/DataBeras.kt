package com.example.tokoberas.modeldata

import kotlinx.serialization.Serializable

@Serializable
data class Respons<T>(val success: Boolean = false, val message: String = "", val data: T? = null)

@Serializable
data class DataMaster(val id: Int, val nama: String)

@Serializable
data class DataBeras(
    val id: Int,
    val kode: String,
    val nama: String,
    val type_id: Int,
    val quality_id: Int,
    val harga_jual: Int,
    val harga_beli: Int? = null,
    val stok: Double,
    val stok_minimum: Double,
    val catatan: String? = null,
    val status_stok: String = "",
    val jenis: DataMaster? = null,
    val kualitas: DataMaster? = null
)

@Serializable
data class BerasRequest(
    val nama: String,
    val type_id: Int,
    val quality_id: Int,
    val harga_jual: Int,
    val harga_beli: Int? = null,
    val stok_awal: Double? = null,
    val stok_minimum: Double,
    val catatan: String? = null,
    val konfirmasi_harga: Boolean? = null
)

data class DetailBeras(
    val nama: String = "",
    val typeId: Int = 0,
    val qualityId: Int = 0,
    val hargaJual: String = "",
    val hargaBeli: String = "",
    val stokAwal: String = "",
    val stokMinimum: String = "0",
    val catatan: String = ""
)

data class UIStateBeras(
    val detailBeras: DetailBeras = DetailBeras(),
    val isEntryValid: Boolean = false
)

// Menerima "2,5" maupun "2.5"
fun String.keAngka(): Double? = trim().replace(',', '.').toDoubleOrNull()

fun DetailBeras.valid(): Boolean =
    nama.isNotBlank() && nama.length <= 60 && typeId > 0 && qualityId > 0 &&
        (hargaJual.toIntOrNull() ?: 0) > 0 &&
        (hargaBeli.isBlank() || (hargaBeli.toIntOrNull() ?: 0) > 0) &&
        (stokAwal.isBlank() || (stokAwal.keAngka() ?: -1.0) >= 0) &&
        (stokMinimum.keAngka() ?: -1.0) >= 0

fun DetailBeras.toRequest(konfirmasi: Boolean = false) = BerasRequest(
    nama = nama.trim(),
    type_id = typeId,
    quality_id = qualityId,
    harga_jual = hargaJual.toInt(),
    harga_beli = hargaBeli.toIntOrNull(),
    stok_awal = stokAwal.keAngka(),
    stok_minimum = stokMinimum.keAngka() ?: 0.0,
    catatan = catatan.ifBlank { null },
    konfirmasi_harga = if (konfirmasi) true else null
)

fun DataBeras.toDetailBeras() = DetailBeras(
    nama = nama,
    typeId = type_id,
    qualityId = quality_id,
    hargaJual = harga_jual.toString(),
    hargaBeli = harga_beli?.toString() ?: "",
    stokMinimum = stok_minimum.toString(),
    catatan = catatan ?: ""
)
