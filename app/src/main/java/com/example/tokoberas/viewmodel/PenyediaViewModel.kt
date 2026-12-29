package com.example.tokoberas.viewmodel.provider

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.tokoberas.repositori.AplikasiTokoBeras
import com.example.tokoberas.viewmodel.*

private fun CreationExtras.repo() =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AplikasiTokoBeras)
        .container.repositoryDataBeras

object PenyediaViewModel {
    val Factory = viewModelFactory {
        initializer { LoginViewModel(repo()) }
        initializer { HomeViewModel(repo()) }
        initializer { EntryViewModel(repo()) }
        initializer { DetailViewModel(createSavedStateHandle(), repo()) }
        initializer { EditViewModel(createSavedStateHandle(), repo()) }
        initializer { KasirViewModel(repo()) }
        initializer { RiwayatViewModel(repo()) }
        initializer { LaporanViewModel(repo()) }
    }
}
