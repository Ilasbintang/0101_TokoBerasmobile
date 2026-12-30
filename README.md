# Toko Beras Mobile

Aplikasi Android untuk mengelola stok dan penjualan toko beras, dibuat dengan Kotlin dan Jetpack Compose. Data diambil dari server REST API.

## Fitur

- **Login** dengan nama dan PIN 6 digit, dengan pembaruan token otomatis.
- **Data beras:** daftar, pencarian, detail, tambah, ubah, dan hapus/arsip.
- **Stok:** pencatatan stok masuk dan penyesuaian (rusak, susut, hilang, koreksi).
- **Kasir:** transaksi per kilogram dengan metode TUNAI, TRANSFER, atau QRIS, serta struk di layar.
- **Riwayat:** daftar dan detail transaksi, serta pembatalan dengan alasan.
- **Laporan harian:** penjualan, estimasi laba kotor, dan pergerakan stok.
- **Hak akses:** kelola data, stok, laporan, dan pembatalan hanya tampil untuk peran PEMILIK.

## Teknologi

Kotlin, Jetpack Compose (Material 3), Navigation Compose, ViewModel, Retrofit, OkHttp, dan kotlinx.serialization. Minimal Android 8.0 (API 26), target API 36.

## Struktur Proyek

```
app/src/main/java/com/example/tokoberas/
├── apiservice/     # Definisi endpoint API
├── modeldata/      # Model data beras dan transaksi
├── repositori/     # Repository, sesi login, dan container aplikasi
├── viewmodel/      # Logika tiap halaman
├── view/           # Halaman Compose
├── uicontroller/   # Peta navigasi dan destinasi
└── ui/theme/       # Warna, tipografi, ukuran, tema
```

## Cara Menjalankan

1. Buka proyek di Android Studio, lalu tunggu Gradle Sync selesai.
2. Jalankan server API di port 3000 (kode server tidak ada di repositori ini).
3. Untuk emulator, alamat bawaan `http://10.0.2.2:3000/api/` sudah sesuai. Untuk ponsel asli, ganti `baseUrl` di `repositori/ContainerApp.kt` dengan IP laptop.
4. Jalankan aplikasi.

## Progres Mingguan

Disusun dari riwayat komit branch `master`.

### Minggu 1 (23–29 November 2026): Inisialisasi

| Tanggal | Pekerjaan | Komit |
|---|---|---|
| 26 Nov | Membuat repositori (initial commit) | `449e22d` |

### Minggu 2–4 (30 November – 20 Desember 2026)

Belum ada komit pada periode ini.

### Minggu 5 (21–27 Desember 2026): Fondasi proyek

| Tanggal | Pekerjaan | Komit |
|---|---|---|
| 24 Des | Membuat awal proyek | `3cf6129` |
| 24 Des | DAO, document, entities, dan exporter | `b64efd7` |
| 24 Des | Format, Gradle, dan history | `8bdce44` |
| 24 Des | Form barang, libs, MainActivity, dan misc | `60f8121` |
| 24 Des | Session, setting, tema, dan Toko Beras | `c8cc447` |
| 24 Des | Repository, host, screen, dan security | `14afdc0` |
| 24 Des | Receipt, POS screen, dan notifier | `a6ad9cb` |
| 24 Des | Home screen | `85e2c36` |

### Minggu 6 (28 Desember 2026 – 3 Januari 2027): Pengembangan fitur

Data sampai 30 Desember.

**Konfigurasi dan resource**

| Tanggal | Pekerjaan | Komit |
|---|---|---|
| 29 Des | Toko Beras App dan type | `a5eda88` |
| 29 Des | `build.gradle.kts` app | `692df79` |
| 29 Des | AndroidManifest | `308012e` |
| 29 Des | Color | `7b310d7` |
| 29 Des | Gradle Wrapper dan `libs.versions.toml` | `ea2a819` |
| 29 Des | String, themes, dan misc | `8358d99` |
| 29 Des | `settings.gradle` | `ae34bdc` |

**Data, tampilan, dan pengujian**

| Tanggal | Pekerjaan | Komit |
|---|---|---|
| 29 Des | AppDatabase dan AuthScreens | `3b1a271` |
| 29 Des | DAO, document, dan entities | `000a42e` |
| 29 Des | Contoh instrumented test dan unit test | `627ee5a` |
| 29 Des | Exporter dan format | `7ed4a42` |
| 29 Des | Session, setting screen, dan themes | `f772d23` |
| 29 Des | Repository, host, dan screen | `efc612b` |
| 29 Des | MainActivity, history screen, dan home screen | `1f696df` |
| 29 Des | Inventory screen, form barang, dan models | `1f58ff3` |
| 29 Des | Movements screen, notifier, POS screen, receipt, dan security | `40c8d54` |

**Arsitektur ViewModel dan navigasi**

| Tanggal | Pekerjaan | Komit |
|---|---|---|
| 29 Des | File destinasi | `0179bc9` |
| 29 Des | File halaman | `4097b10` |
| 29 Des | BaseViewModel dan DetailViewModel | `edd3c36` |
| 29 Des | HomeViewModel, login, MainActivity, kasir, dan laporan | `a1a6c7a` |
| 29 Des | ViewModel edit dan entry | `7654789` |
| 29 Des | Peta navigasi, repository, riwayat ViewModel, dan service API | `c320767` |
| 29 Des | PenyediaViewModel, themes, dan type | `c837b3d` |
| 29 Des | Penyelesaian bagian akhir | `bced59b` |
| 30 Des | Penyelesaian bagian akhir (lanjutan) | `0288368` |

## Rencana Berikutnya

- [ ] Menambahkan unit test untuk validasi data dan ViewModel.
- [ ] Menambahkan tangkapan layar aplikasi.
