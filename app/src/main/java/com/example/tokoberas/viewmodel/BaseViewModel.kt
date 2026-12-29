package com.example.tokoberas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.RepositoryDataBeras
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

abstract class BaseViewModel : ViewModel() {
    var pesan by mutableStateOf<String?>(null)
    var sibuk by mutableStateOf(false)
        private set

    // Satu proses dalam satu waktu (mencegah simpan ganda)
    protected fun jalankan(blok: suspend () -> Unit) {
        if (sibuk) return
        sibuk = true
        viewModelScope.launch {
            try {
                pesan = null
                blok()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                pesan = e.message ?: "Terjadi kesalahan"
            } finally {
                sibuk = false
            }
        }
    }
}
