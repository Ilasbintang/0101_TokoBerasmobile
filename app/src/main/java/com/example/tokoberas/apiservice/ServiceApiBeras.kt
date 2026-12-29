package com.example.tokoberas.apiservice

import com.example.tokoberas.modeldata.*
import kotlinx.serialization.json.JsonElement
import retrofit2.http.*

interface ServiceApiBeras {
    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Respons<DataLogin>

    @POST("auth/refresh")
    suspend fun refresh(@Body body: TokenRequest): Respons<DataToken>

    @POST("auth/logout")
    suspend fun logout(@Body body: TokenRequest): Respons<JsonElement>

    @GET("rice-types")
    suspend fun getJenis(): Respons<List<DataMaster>>

    @GET("rice-qualities")
    suspend fun getKualitas(): Respons<List<DataMaster>>

    @GET("rice")
    suspend fun getBeras(): Respons<List<DataBeras>>

    @GET("rice/{id}")
    suspend fun getSatuBeras(@Path("id") id: Int): Respons<DataBeras>

    @POST("rice")
    suspend fun postBeras(@Body body: BerasRequest): Respons<JsonElement>

    @PUT("rice/{id}")
    suspend fun editBeras(@Path("id") id: Int, @Body body: BerasRequest): Respons<JsonElement>

    @DELETE("rice/{id}")
    suspend fun hapusBeras(@Path("id") id: Int): Respons<JsonElement>

    @POST("stock/in")
    suspend fun stokMasuk(@Body body: StokMasukRequest): Respons<JsonElement>

    @POST("stock/adjustment")
    suspend fun sesuaikanStok(@Body body: PenyesuaianRequest): Respons<JsonElement>

    @POST("transactions")
    suspend fun postTransaksi(@Body body: TransaksiRequest): Respons<DataTransaksi>

    @GET("transactions")
    suspend fun getTransaksi(): Respons<List<DataTransaksi>>

    @GET("transactions/{id}")
    suspend fun getSatuTransaksi(@Path("id") id: Int): Respons<DataTransaksi>

    @PATCH("transactions/{id}/cancel")
    suspend fun batalTransaksi(@Path("id") id: Int, @Body body: BatalRequest): Respons<JsonElement>

    @GET("reports/transactions")
    suspend fun laporanTransaksi(@Query("dari") dari: String, @Query("sampai") sampai: String): Respons<LaporanTransaksi>

    @GET("reports/stock")
    suspend fun laporanStok(@Query("tanggal") tanggal: String): Respons<LaporanStok>
}
