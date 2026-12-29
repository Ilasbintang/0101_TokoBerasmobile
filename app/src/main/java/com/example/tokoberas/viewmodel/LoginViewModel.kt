package com.example.tokoberas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.tokoberas.modeldata.*
import com.example.tokoberas.repositori.RepositoryDataBeras

class LoginViewModel(private val repo: RepositoryDataBeras) : BaseViewModel() {
    fun login(nama: String, pin: String) = jalankan { repo.login(nama.trim(), pin) }
}
