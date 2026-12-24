package com.tokoberas.app.ui.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.tokoberas.app.data.Repository
import com.tokoberas.app.data.Role
import com.tokoberas.app.restartApp
import com.tokoberas.app.ui.AppTopBar
import com.tokoberas.app.ui.BaseVm
import com.tokoberas.app.ui.CollectMessages
import com.tokoberas.app.ui.ConfirmDialog
import com.tokoberas.app.ui.LocalContainer
import com.tokoberas.app.ui.LogoutButton
import com.tokoberas.app.ui.appViewModel
import com.tokoberas.app.util.Fmt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class SettingsVm(private val repo: Repository) : BaseVm() {
    val store = repo.store.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val users = repo.users.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    var lastBackup by mutableLongStateOf(repo.lastBackup)

    fun saveStore(n: String, a: String, p: String) = launchSafe("Profil toko disimpan") { repo.updateStore(n, a, p) }
    fun changePin(old: String, new: String, onDone: () -> Unit) = launchSafe("PIN diubah", onDone) { repo.changeOwnPin(old, new) }
    fun addCashier(n: String, pin: String, onDone: () -> Unit) = launchSafe("Kasir ditambahkan", onDone) { repo.addCashier(n, pin) }
    fun setActive(id: Long, a: Boolean) = launchSafe { repo.setUserActive(id, a) }
    fun resetPin(id: Long, pin: String, onDone: () -> Unit) = launchSafe("PIN kasir diatur ulang", onDone) { repo.resetCashierPin(id, pin) }
    fun backup(uri: Uri) = launchSafe("Cadangan berhasil dibuat") { repo.backupTo(uri); lastBackup = repo.lastBackup }
    fun restore(uri: Uri, onDone: () -> Unit) = launchSafe("Data dipulihkan. Aplikasi akan dimulai ulang.", onDone) { repo.restoreFrom(uri) }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val c = LocalContainer.current
    val vm = appViewModel { SettingsVm(it.repo) }
    val store by vm.store.collectAsState()
    val users by vm.users.collectAsState()
    val host = remember { SnackbarHostState() }
    CollectMessages(vm, host)

    var showAddCashier by remember { mutableStateOf(false) }
    var resetFor by remember { mutableStateOf<Long?>(null) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri -> uri?.let(vm::backup) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingRestore = uri }

    Scaffold(topBar = { AppTopBar("Pengaturan", actions = { LogoutButton() }) }, snackbarHost = { SnackbarHost(host) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {

            // --- Profil toko
            Section("Profil Toko") {
                var name by remember(store) { mutableStateOf(store?.name.orEmpty()) }
                var address by remember(store) { mutableStateOf(store?.address.orEmpty()) }
                var phone by remember(store) { mutableStateOf(store?.phone.orEmpty()) }
                OutlinedTextField(name, { name = it }, label = { Text("Nama toko") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(address, { address = it }, label = { Text("Alamat") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text("Telepon") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                Button(onClick = { vm.saveStore(name, address, phone) }) { Text("Simpan Profil") }
            }

            // --- Ubah PIN
            Section("Ubah PIN Pemilik") {
                var old by remember { mutableStateOf("") }
                var new by remember { mutableStateOf("") }
                OutlinedTextField(old, { old = it.filter(Char::isDigit).take(6) }, label = { Text("PIN lama") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(new, { new = it.filter(Char::isDigit).take(6) }, label = { Text("PIN baru (6 digit)") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth())
                Button(enabled = old.length == 6 && new.length == 6, onClick = { vm.changePin(old, new) { old = ""; new = "" } }) { Text("Ubah PIN") }
            }

            // --- Kasir
            Section("Akun Kasir") {
                users.filter { it.role == Role.CASHIER }.forEach { u ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(u.name, fontWeight = FontWeight.Medium)
                            Text(if (u.active) "Aktif" else "Nonaktif", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { resetFor = u.id }) { Text("Reset PIN") }
                        Switch(checked = u.active, onCheckedChange = { vm.setActive(u.id, it) })
                    }
                    HorizontalDivider()
                }
                if (users.none { it.role == Role.CASHIER }) Text("Belum ada akun Kasir.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = { showAddCashier = true }) { Text("+ Tambah Kasir") }
            }

            // --- Cadangan
            Section("Cadangan Data") {
                Text(
                    if (vm.lastBackup == 0L) "Belum pernah membuat cadangan." else "Cadangan terakhir: ${Fmt.dateTime(vm.lastBackup)}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { backupLauncher.launch("tokoberas_${LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)}.db") }) { Text("Buat Cadangan") }
                    OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("*/*")) }) { Text("Pulihkan Data") }
                }
            }

            // --- Bantuan
            Section("Bantuan") {
                Text(
                    "Kasir: pilih beras, isi berat (kg), lalu Bayar.\n" +
                        "Inventaris: tambah beras per jenis dan kualitas; tambah stok atau penyesuaian lewat menu titik tiga.\n" +
                        "Laporan: lihat riwayat, rekap transaksi, dan rekap stok harian; ekspor ke PDF/CSV.\n" +
                        "Buat cadangan secara berkala agar data aman jika ponsel hilang atau rusak.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text("Versi 1.0.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Button(onClick = { c.session.logout() }, modifier = Modifier.fillMaxWidth()) { Text("Keluar") }
        }
    }

    if (showAddCashier) {
        var name by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddCashier = false },
            title = { Text("Tambah Kasir") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nama") }, singleLine = true)
                    OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(6) }, label = { Text("PIN 6 digit") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                }
            },
            confirmButton = { TextButton(enabled = name.isNotBlank() && pin.length == 6, onClick = { vm.addCashier(name, pin) { showAddCashier = false } }) { Text("Tambah") } },
            dismissButton = { TextButton(onClick = { showAddCashier = false }) { Text("Batal") } },
        )
    }

    resetFor?.let { id ->
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resetFor = null },
            title = { Text("Reset PIN Kasir") },
            text = {
                OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(6) }, label = { Text("PIN baru (6 digit)") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
            },
            confirmButton = { TextButton(enabled = pin.length == 6, onClick = { vm.resetPin(id, pin) { resetFor = null } }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { resetFor = null }) { Text("Batal") } },
        )
    }

    pendingRestore?.let { uri ->
        ConfirmDialog(
            "Pulihkan data?", "Seluruh data saat ini akan DIGANTI dengan isi file cadangan dan aplikasi akan dimulai ulang. Tindakan ini tidak dapat diurungkan.", "Pulihkan",
            onConfirm = { pendingRestore = null; vm.restore(uri) { restartApp(ctx) } },
            onDismiss = { pendingRestore = null },
        )
    }
}
