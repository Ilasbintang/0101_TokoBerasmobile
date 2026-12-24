package com.tokoberas.app.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.tokoberas.app.data.Repository
import com.tokoberas.app.data.Role
import com.tokoberas.app.data.User
import com.tokoberas.app.ui.BaseVm
import com.tokoberas.app.ui.CollectMessages
import com.tokoberas.app.ui.appViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AuthVm(private val repo: Repository) : BaseVm() {
    var users by mutableStateOf<List<User>>(emptyList())
    var selectedId by mutableLongStateOf(0L)
    var storeName by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var lockedUntil by mutableLongStateOf(0L)
    private var attempts = 0

    fun refresh() {
        viewModelScope.launch {
            runCatching {
                val active = repo.activeUsers()
                val store = repo.storeNow()
                users = active
                selectedId = active.firstOrNull { it.role == Role.OWNER }?.id
                    ?: active.firstOrNull()?.id
                            ?: 0L
                storeName = store?.name.orEmpty()
            }.onFailure { e ->
                error = e.message ?: "Gagal memuat data toko."
            }
        }
    }

    fun login(pin: String) {
        val now = System.currentTimeMillis()
        if (now < lockedUntil) return

        viewModelScope.launch {
            runCatching {
                repo.login(selectedId, pin)
            }.onSuccess { loggedInUser ->
                if (loggedInUser == null) {
                    attempts++
                    // REQ-AUT-03: 5 kali salah berturut-turut -> kunci 30 detik
                    if (attempts >= 5) {
                        attempts = 0
                        lockedUntil = System.currentTimeMillis() + 30_000L
                        error = "Terlalu banyak percobaan. Coba lagi dalam 30 detik."
                    } else {
                        error = "PIN salah (sisa percobaan: ${5 - attempts})"
                    }
                } else {
                    attempts = 0
                    lockedUntil = 0L
                    error = null
                }
            }.onFailure { e ->
                error = e.message ?: "Terjadi kesalahan saat login."
            }
        }
    }

    fun clearError() {
        error = null
    }
}

@Composable
fun LoginScreen() {
    val vm = appViewModel { AuthVm(it.repo) }
    LaunchedEffect(Unit) { vm.refresh() }

    var pin by remember { mutableStateOf("") }
    var remaining by remember { mutableLongStateOf(0L) }
    val host = remember { SnackbarHostState() }
    CollectMessages(vm, host)

    LaunchedEffect(vm.lockedUntil) {
        while (true) {
            val diff = vm.lockedUntil - System.currentTimeMillis()
            if (diff <= 0L) {
                remaining = 0L
                break
            }
            remaining = (diff / 1000L) + 1L
            delay(500L)
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(host) }) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Toko Beras",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            if (vm.storeName.isNotBlank()) {
                Text(text = vm.storeName, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(24.dp))

            if (vm.users.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    vm.users.forEach { u ->
                        FilterChip(
                            selected = vm.selectedId == u.id,
                            onClick = {
                                vm.selectedId = u.id
                                pin = ""
                                vm.clearError()
                            },
                            label = { Text(u.name) },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            OutlinedTextField(
                value = pin,
                onValueChange = { v ->
                    val d = v.filter(Char::isDigit).take(6)
                    pin = d
                    if (d.length == 6 && remaining == 0L) {
                        vm.login(d)
                        pin = ""
                    }
                },
                label = { Text("PIN (6 digit)") },
                singleLine = true,
                enabled = remaining == 0L,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = vm.error != null,
                supportingText = {
                    vm.error?.let {
                        Text(if (remaining > 0L) "Terkunci, tunggu $remaining detik" else it)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

class SetupVm(private val repo: Repository) : BaseVm() {
    var error by mutableStateOf<String?>(null)

    fun save(
        name: String,
        address: String,
        phone: String,
        pin: String,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            runCatching {
                repo.setup(name, address, phone, pin)
            }.onSuccess {
                error = null
                onDone()
            }.onFailure { e ->
                error = e.message ?: "Gagal menyimpan pengaturan toko."
            }
        }
    }
}

/** REQ-AUT-01: pengaturan awal toko dan PIN Pemilik. */
@Composable
fun SetupScreen(onDone: () -> Unit) {
    val vm = appViewModel { SetupVm(it.repo) }
    val host = remember { SnackbarHostState() }
    CollectMessages(vm, host)

    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    val mismatch = pin2.isNotEmpty() && pin != pin2

    Scaffold(snackbarHost = { SnackbarHost(host) }) { pad ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(pad)
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Selamat datang",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "Lengkapi data toko dan buat PIN untuk akun Pemilik.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama toko *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Alamat") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Telepon") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = pin,
                onValueChange = { pin = it.filter(Char::isDigit).take(6) },
                label = { Text("PIN 6 digit *") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = pin2,
                onValueChange = { pin2 = it.filter(Char::isDigit).take(6) },
                label = { Text("Ulangi PIN *") },
                singleLine = true,
                isError = mismatch,
                supportingText = { if (mismatch) Text("PIN tidak sama") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth(),
            )
            vm.error?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = { vm.save(name, address, phone, pin, onDone) },
                enabled = name.isNotBlank() && pin.length == 6 && pin == pin2,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Mulai")
            }
        }
    }
}