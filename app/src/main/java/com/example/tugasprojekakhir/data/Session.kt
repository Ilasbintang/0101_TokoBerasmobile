package com.tokoberas.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pengguna yang sedang login. null = belum login / terkunci. */
class Session {
    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user.asStateFlow()

    fun login(u: User) { _user.value = u }
    fun logout() { _user.value = null }
}
