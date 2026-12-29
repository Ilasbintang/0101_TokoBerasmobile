package com.example.tokoberas.repositori

import com.example.tokoberas.apiservice.ServiceApiBeras
import com.example.tokoberas.modeldata.*
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException

interface RepositoryDataBeras {
    suspend fun login(nama: String, pin: String)
    suspend fun logout()
    suspend fun getJenis(): List<DataMaster>
    suspend fun getKualitas(): List<DataMaster>
    suspend fun getBeras(): List<DataBeras>
    suspend fun getSatuBeras(id: Int): DataBeras
    suspend fun postBeras(data: BerasRequest): String
    suspend fun editBeras(id: Int, data: BerasRequest): String
    suspend fun hapusBeras(id: Int): String
    suspend fun stokMasuk(data: StokMasukRequest): String
    suspend fun sesuaikanStok(data: PenyesuaianRequest): String
    suspend fun postTransaksi(data: TransaksiRequest): DataTransaksi
    suspend fun getTransaksi(): List<DataTransaksi>
    suspend fun getSatuTransaksi(id: Int): DataTransaksi
    suspend fun batalTransaksi(id: Int, alasan: String): String
    suspend fun laporanTransaksi(dari: String, sampai: String): LaporanTransaksi
    suspend fun laporanStok(tanggal: String): LaporanStok
}

class JaringanRepositoryDataBeras(private val api: ServiceApiBeras) : RepositoryDataBeras {

    // Ubah galat jaringan menjadi pesan yang bisa ditampilkan
    private suspend fun <T> panggil(blok: suspend () -> Respons<T>): Respons<T> = try {
        blok()
    } catch (e: HttpException) {
        val pesan = runCatching {
            Json.parseToJsonElement(e.response()!!.errorBody()!!.string())
                .jsonObject["message"]!!.jsonPrimitive.content
        }.getOrDefault("Kesalahan server (${e.code()})")
        throw Exception(pesan)
    } catch (e: IOException) {
        throw Exception("Tidak bisa terhubung ke server")
    }

    private suspend fun <T> ambil(blok: suspend () -> Respons<T>): T =
        panggil(blok).data ?: throw Exception("Data kosong")

    override suspend fun login(nama: String, pin: String) {
        val data = ambil { api.login(LoginRequest(nama, pin)) }
        Sesi.masuk(data)
    }

    override suspend fun logout() {
        val token = Sesi.refreshToken
        Sesi.keluar()
        if (token != null) panggil { api.logout(TokenRequest(token)) }
    }

    override suspend fun getJenis() = ambil { api.getJenis() }
    override suspend fun getKualitas() = ambil { api.getKualitas() }
    override suspend fun getBeras() = ambil { api.getBeras() }
    override suspend fun getSatuBeras(id: Int) = ambil { api.getSatuBeras(id) }
    override suspend fun postBeras(data: BerasRequest) = panggil { api.postBeras(data) }.message
    override suspend fun editBeras(id: Int, data: BerasRequest) = panggil { api.editBeras(id, data) }.message
    override suspend fun hapusBeras(id: Int) = panggil { api.hapusBeras(id) }.message
    override suspend fun stokMasuk(data: StokMasukRequest) = panggil { api.stokMasuk(data) }.message
    override suspend fun sesuaikanStok(data: PenyesuaianRequest) = panggil { api.sesuaikanStok(data) }.message
    override suspend fun postTransaksi(data: TransaksiRequest) = ambil { api.postTransaksi(data) }
    override suspend fun getTransaksi() = ambil { api.getTransaksi() }
    override suspend fun getSatuTransaksi(id: Int) = ambil { api.getSatuTransaksi(id) }
    override suspend fun batalTransaksi(id: Int, alasan: String) =
        panggil { api.batalTransaksi(id, BatalRequest(alasan)) }.message
    override suspend fun laporanTransaksi(dari: String, sampai: String) =
        ambil { api.laporanTransaksi(dari, sampai) }
    override suspend fun laporanStok(tanggal: String) = ambil { api.laporanStok(tanggal) }
}
