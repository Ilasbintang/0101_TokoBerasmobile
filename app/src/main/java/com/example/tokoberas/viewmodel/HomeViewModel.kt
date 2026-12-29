package com.example.tokoberas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.RepositoryDataBeras

class HomeViewModel(private val repo: RepositoryDataBeras) : BaseViewModel() {
    var listBeras by mutableStateOf<List<DataBeras>>(emptyList())
        private set

    fun loadBeras() = jalankan { listBeras = repo.getBeras() }
    fun logout() = jalankan { repo.logout() }
}
