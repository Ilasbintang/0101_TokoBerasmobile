package com.example.tokoberas.repositori

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.apiservice.ServiceApiBeras
import com.example.tokoberas.modeldata.DataLogin
import com.example.tokoberas.modeldata.DataUser
import com.example.tokoberas.modeldata.TokenRequest
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

// Sesi hanya disimpan di memori: aplikasi ditutup = login ulang
object Sesi {
    var user by mutableStateOf<DataUser?>(null)
        private set
    var accessToken: String? = null
    var refreshToken: String? = null
        private set
    val pemilik: Boolean get() = user?.role == "PEMILIK"

    fun masuk(data: DataLogin) {
        accessToken = data.accessToken
        refreshToken = data.refreshToken
        user = data.user
    }

    fun keluar() {
        accessToken = null
        refreshToken = null
        user = null
    }
}

interface ContainerApp {
    val repositoryDataBeras: RepositoryDataBeras
}

class DefaultContainerApp : ContainerApp {
    // 10.0.2.2 = localhost laptop dari emulator. Ponsel asli: ganti dengan IP laptop
    private val baseUrl = "http://10.0.2.2:3000/api/"

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun buat(klien: OkHttpClient): ServiceApiBeras = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(klien)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(ServiceApiBeras::class.java)

    private val apiPolos by lazy { buat(OkHttpClient()) }

    private val klien = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val permintaan = chain.request().newBuilder()
            Sesi.accessToken?.let { permintaan.header("Authorization", "Bearer $it") }
            chain.proceed(permintaan.build())
        }
        // Token 15 menit habis: minta yang baru, gagal = kembali ke login
        .authenticator { _, response ->
            val refresh = Sesi.refreshToken
            if (refresh == null || response.request.url.encodedPath.contains("/auth/")) {
                null
            } else {
                val baru = if (response.priorResponse != null) null else runCatching {
                    runBlocking { apiPolos.refresh(TokenRequest(refresh)).data?.accessToken }
                }.getOrNull()
                if (baru == null) {
                    Sesi.keluar()
                    null
                } else {
                    Sesi.accessToken = baru
                    response.request.newBuilder().header("Authorization", "Bearer $baru").build()
                }
            }
        }
        .build()

    override val repositoryDataBeras: RepositoryDataBeras by lazy {
        JaringanRepositoryDataBeras(buat(klien))
    }
}

class AplikasiTokoBeras : Application() {
    lateinit var container: ContainerApp
    override fun onCreate() {
        super.onCreate()
        container = DefaultContainerApp()
    }
}
