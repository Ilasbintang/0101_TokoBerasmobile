package com.example.tokoberas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.RepositoryDataBeras

open class EntryViewModel(protected val repo: RepositoryDataBeras) : BaseViewModel() {
    var uiStateBeras by mutableStateOf(UIStateBeras())
        protected set
    var listJenis by mutableStateOf<List<DataMaster>>(emptyList())
        private set
    var listKualitas by mutableStateOf<List<DataMaster>>(emptyList())
        private set

    fun updateUiState(detail: DetailBeras) {
        uiStateBeras = UIStateBeras(detail, detail.valid())
    }

    protected suspend fun muatMaster() {
        listJenis = repo.getJenis()
        listKualitas = repo.getKualitas()
    }

    open fun muat() = jalankan { muatMaster() }

    fun addBeras(selesai: () -> Unit) = jalankan {
        if (uiStateBeras.detailBeras.valid()) {
            repo.postBeras(uiStateBeras.detailBeras.toRequest())
            selesai()
        }
    }
}
