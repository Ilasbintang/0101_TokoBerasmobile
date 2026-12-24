package com.tokoberas.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.withTransaction
import com.tokoberas.app.Prefs
import com.tokoberas.app.util.Fmt
import com.tokoberas.app.util.Notifier
import com.tokoberas.app.util.PinHasher
import com.tokoberas.app.util.endMillis
import com.tokoberas.app.util.startMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/**
 * Lapisan domain + data. Seluruh aturan bisnis dan hak akses berbasis peran
 * ditegakkan di sini (SEC-03), bukan hanya dengan menyembunyikan menu.
 */
class Repository(
    private val ctx: Context,
    private val db: AppDatabase,
    private val session: Session,
    private val prefs: Prefs,
    private val notifier: Notifier,
) {
    private fun now() = System.currentTimeMillis()

    private fun actor(): User = session.user.value ?: throw AppException("Sesi berakhir, silakan login kembali")

    private fun owner(): User {
        val u = actor()
        if (u.role != Role.OWNER) throw AppException("Hanya Pemilik yang dapat melakukan tindakan ini")
        return u
    }

    private suspend fun audit(userId: Long, action: String, detail: String) =
        db.auditDao().insert(AuditLog(time = now(), userId = userId, action = action, detail = detail))

    // ------------------------------------------------------------------ Autentikasi & toko (3.1)

    val store: Flow<StoreProfile?> = db.storeDao().observe()
    suspend fun storeNow(): StoreProfile? = db.storeDao().get()
    val users: Flow<List<User>> = db.userDao().observeAll()

    suspend fun isSetupDone(): Boolean = db.userDao().count() > 0

    private fun validatePin(pin: String) {
        if (!Regex("\\d{6}").matches(pin)) throw AppException("PIN harus 6 digit angka")
    }

    /** REQ-AUT-01 */
    suspend fun setup(name: String, address: String, phone: String, pin: String) {
        if (name.isBlank()) throw AppException("Nama toko wajib diisi")
        validatePin(pin)
        val (hash, salt) = withContext(Dispatchers.Default) { PinHasher.hash(pin) }
        db.withTransaction {
            if (db.userDao().count() > 0) throw AppException("Aplikasi sudah disiapkan")
            db.storeDao().save(StoreProfile(1, name.trim(), address.trim(), phone.trim()))
            db.userDao().insert(User(name = "Pemilik", role = Role.OWNER, pinHash = hash, salt = salt))
        }
    }

    suspend fun activeUsers(): List<User> = db.userDao().activeUsers()

    /** @return pengguna jika PIN benar, null jika salah. */
    suspend fun login(userId: Long, pin: String): User? {
        val u = db.userDao().get(userId)?.takeIf { it.active } ?: return null
        val ok = withContext(Dispatchers.Default) { PinHasher.verify(pin, u.salt, u.pinHash) }
        if (!ok) return null
        session.login(u)
        return u
    }

    suspend fun updateStore(name: String, address: String, phone: String) {
        owner()
        if (name.isBlank()) throw AppException("Nama toko wajib diisi")
        db.storeDao().save(StoreProfile(1, name.trim(), address.trim(), phone.trim()))
    }

    /** REQ-AUT-06 */
    suspend fun changeOwnPin(oldPin: String, newPin: String) {
        val u = owner()
        validatePin(newPin)
        val ok = withContext(Dispatchers.Default) { PinHasher.verify(oldPin, u.salt, u.pinHash) }
        if (!ok) throw AppException("PIN lama salah")
        val (hash, salt) = withContext(Dispatchers.Default) { PinHasher.hash(newPin) }
        val updated = u.copy(pinHash = hash, salt = salt)
        db.userDao().update(updated)
        session.login(updated)
        audit(u.id, "UBAH_PIN", "Pemilik mengubah PIN")
    }

    /** REQ-AUT-05 */
    suspend fun addCashier(name: String, pin: String) {
        val u = owner()
        if (name.isBlank()) throw AppException("Nama kasir wajib diisi")
        validatePin(pin)
        val (hash, salt) = withContext(Dispatchers.Default) { PinHasher.hash(pin) }
        db.userDao().insert(User(name = name.trim(), role = Role.CASHIER, pinHash = hash, salt = salt))
        audit(u.id, "TAMBAH_KASIR", name.trim())
    }

    suspend fun setUserActive(userId: Long, active: Boolean) {
        val u = owner()
        val target = db.userDao().get(userId) ?: return
        if (target.role == Role.OWNER) throw AppException("Akun Pemilik tidak dapat dinonaktifkan")
        db.userDao().update(target.copy(active = active))
        audit(u.id, if (active) "AKTIFKAN_KASIR" else "NONAKTIFKAN_KASIR", target.name)
    }

    suspend fun resetCashierPin(userId: Long, newPin: String) {
        val u = owner()
        validatePin(newPin)
        val target = db.userDao().get(userId) ?: return
        val (hash, salt) = withContext(Dispatchers.Default) { PinHasher.hash(newPin) }
        db.userDao().update(target.copy(pinHash = hash, salt = salt))
        audit(u.id, "RESET_PIN", target.name)
    }

    // ------------------------------------------------------------------ Master & inventaris (3.2)

    val riceTypes: Flow<List<RiceType>> = db.masterDao().observeTypes()
    val riceQualities: Flow<List<RiceQuality>> = db.masterDao().observeQualities()

    suspend fun addType(name: String) {
        owner()
        if (name.isBlank()) throw AppException("Nama jenis tidak boleh kosong")
        db.masterDao().insertType(RiceType(name = name.trim()))
    }

    suspend fun addQuality(name: String) {
        owner()
        if (name.isBlank()) throw AppException("Nama kualitas tidak boleh kosong")
        db.masterDao().insertQuality(RiceQuality(name = name.trim()))
    }

    fun observeItems(): Flow<List<RiceItem>> = db.itemDao().observeAll()
    suspend fun getItem(id: Long): RiceItem? = db.itemDao().get(id)
    suspend fun getItems(ids: List<Long>): List<RiceItem> = if (ids.isEmpty()) emptyList() else db.itemDao().getMany(ids)

    /** REQ-INV-01..04, 07 */
    suspend fun saveItem(f: ItemForm) {
        val u = owner()
        val name = f.name.trim()
        if (name.isEmpty()) throw AppException("Nama beras wajib diisi")
        if (name.length > 60) throw AppException("Nama beras maksimal 60 karakter")
        if (f.type.isBlank()) throw AppException("Jenis beras wajib dipilih")
        if (f.quality.isBlank()) throw AppException("Kualitas beras wajib dipilih")
        if (f.sellPrice <= 0) throw AppException("Harga jual harus lebih dari 0")
        if (f.buyPrice != null && f.buyPrice < 0) throw AppException("Harga beli tidak boleh negatif")
        if (f.stock < 0 || f.minStock < 0) throw AppException("Stok tidak boleh negatif")

        db.withTransaction {
            if (db.itemDao().duplicateCount(name, f.type, f.quality, f.id) > 0)
                throw AppException("Beras dengan nama, jenis, dan kualitas yang sama sudah ada")

            if (f.id == 0L) {
                val code = f.code.trim().ifEmpty { "BR-%03d".format(db.itemDao().maxId() + 1) }
                if (db.itemDao().codeCount(code, 0) > 0) throw AppException("Kode $code sudah dipakai")
                val stock = Fmt.round2(f.stock)
                val id = db.itemDao().insert(
                    RiceItem(
                        code = code, name = name, type = f.type, quality = f.quality,
                        sellPrice = f.sellPrice, buyPrice = f.buyPrice, stock = stock,
                        minStock = Fmt.round2(f.minStock), note = f.note.trim(),
                    )
                )
                if (stock > 0) {
                    db.movementDao().insert(
                        StockMovement(time = now(), itemId = id, kind = MoveKind.AWAL, qty = stock, before = 0.0, after = stock, reason = "Stok awal", userId = u.id)
                    )
                }
                audit(u.id, "TAMBAH_BERAS", "$code $name")
            } else {
                val old = db.itemDao().get(f.id) ?: throw AppException("Data beras tidak ditemukan")
                val code = f.code.trim().ifEmpty { old.code }
                if (db.itemDao().codeCount(code, f.id) > 0) throw AppException("Kode $code sudah dipakai")
                // Stok TIDAK diubah di sini; hanya lewat Stok Masuk / Penyesuaian / Penjualan (STK-04)
                db.itemDao().update(
                    old.copy(
                        code = code, name = name, type = f.type, quality = f.quality,
                        sellPrice = f.sellPrice, buyPrice = f.buyPrice,
                        minStock = Fmt.round2(f.minStock), note = f.note.trim(),
                    )
                )
                if (old.sellPrice != f.sellPrice || old.buyPrice != f.buyPrice) {
                    audit(u.id, "UBAH_HARGA", "$name: jual ${old.sellPrice}->${f.sellPrice}, beli ${old.buyPrice}->${f.buyPrice}")
                }
            }
            Unit
        }
    }

    /** REQ-INV-08. @return true jika diarsipkan (sudah punya riwayat transaksi), false jika dihapus. */
    suspend fun removeItem(id: Long): Boolean {
        val u = owner()
        return db.withTransaction {
            val item = db.itemDao().get(id) ?: return@withTransaction false
            if (db.itemDao().usageCount(id) > 0) {
                db.itemDao().update(item.copy(active = false))
                audit(u.id, "ARSIP_BERAS", item.name)
                true
            } else {
                db.itemDao().delete(item)
                audit(u.id, "HAPUS_BERAS", item.name)
                false
            }
        }
    }

    suspend fun setItemActive(id: Long, active: Boolean) {
        owner()
        val item = db.itemDao().get(id) ?: return
        db.itemDao().update(item.copy(active = active))
    }

    // ------------------------------------------------------------------ Stok (3.3)

    /** Satu-satunya jalur perubahan stok; menjamin stok tidak negatif dan mutasi tercatat (STK-04/05). */
    private suspend fun applyMovement(
        item: RiceItem, delta: Double, kind: String, reason: String, userId: Long, refId: Long? = null, time: Long = now(),
    ): RiceItem {
        val before = item.stock
        val after = Fmt.round2(before + delta)
        if (after < 0) throw AppException("Stok ${item.name} tidak boleh negatif (tersedia ${Fmt.kg(before)})")
        val updated = item.copy(stock = after)
        db.itemDao().update(updated)
        db.movementDao().insert(
            StockMovement(time = time, itemId = item.id, kind = kind, qty = Fmt.round2(delta), before = before, after = after, reason = reason, userId = userId, refId = refId)
        )
        return updated
    }

    /** REQ-STK-01/02/08 */
    suspend fun addStock(itemId: Long, qty: Double, buyPrice: Long?, supplier: String, note: String, date: LocalDate) {
        val u = owner()
        if (qty <= 0) throw AppException("Jumlah stok masuk harus lebih dari 0")
        if (date.isAfter(LocalDate.now())) throw AppException("Tanggal tidak boleh melebihi hari ini")
        val time = if (date == LocalDate.now()) now() else date.atStartOfDay().plusHours(12).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val reason = buildString {
            append("Stok masuk")
            if (supplier.isNotBlank()) append("; pemasok: ${supplier.trim()}")
            if (buyPrice != null) append("; harga beli: ${Fmt.rp(buyPrice)}/kg")
            if (note.isNotBlank()) append("; ${note.trim()}")
        }
        db.withTransaction {
            val item = db.itemDao().get(itemId) ?: throw AppException("Beras tidak ditemukan")
            val updated = applyMovement(item, Fmt.round2(qty), MoveKind.MASUK, reason, u.id, time = time)
            if (buyPrice != null && buyPrice > 0 && buyPrice != item.buyPrice) db.itemDao().update(updated.copy(buyPrice = buyPrice))
            Unit
        }
    }

    val adjustReasons = listOf("Rusak", "Susut", "Hilang", "Koreksi")

    /** REQ-STK-03 (stok opname) */
    suspend fun adjustStock(itemId: Long, physical: Double, reason: String) {
        val u = owner()
        if (physical < 0) throw AppException("Stok fisik tidak boleh negatif")
        if (reason !in adjustReasons) throw AppException("Alasan penyesuaian wajib dipilih")
        val updated = db.withTransaction {
            val item = db.itemDao().get(itemId) ?: throw AppException("Beras tidak ditemukan")
            val delta = Fmt.round2(physical) - item.stock
            if (kotlin.math.abs(delta) < 0.005) throw AppException("Stok fisik sama dengan stok sistem, tidak ada selisih")
            val r = applyMovement(item, delta, MoveKind.SESUAI, "Penyesuaian: $reason", u.id)
            audit(u.id, "PENYESUAIAN_STOK", "${item.name}: ${item.stock} -> ${r.stock} ($reason)")
            r
        }
        if (updated.stock <= updated.minStock) notifier.lowStock(listOf(updated))
    }

    fun observeMovements(from: LocalDate, to: LocalDate, itemId: Long?, kind: String?): Flow<List<StockMovement>> {
        owner()
        return db.movementDao().observe(from.startMillis(), to.endMillis(), itemId, kind)
    }

    // ------------------------------------------------------------------ Penjualan (3.4)

    /** REQ-POS-03..10. Seluruh langkah berjalan dalam satu transaksi database (atomik). */
    suspend fun checkout(lines: List<CartLine>, discount: Long, method: String, paid: Long): TxWithItems {
        val u = actor()
        if (lines.isEmpty()) throw AppException("Keranjang masih kosong")
        if (discount > 0 && u.role != Role.OWNER) throw AppException("Hanya Pemilik yang dapat memberi diskon")
        if (method !in PayMethod.all) throw AppException("Metode pembayaran tidak valid")
        if (lines.map { it.item.id }.toSet().size != lines.size) throw AppException("Beras yang sama harus digabung dalam satu baris")

        val result = db.withTransaction {
            val fresh = lines.map { l ->
                val item = db.itemDao().get(l.item.id) ?: throw AppException("Beras tidak ditemukan")
                if (!item.active) throw AppException("${item.name} sudah tidak dijual")
                if (l.qty < 0.05) throw AppException("Berat minimal 0,05 kg")
                if (l.qty > item.stock + 1e-9) throw AppException("Stok ${item.name} tidak cukup (tersedia ${Fmt.kg(item.stock)})")
                item to l.qty
            }
            val subtotal = fresh.sumOf { (item, qty) -> Math.round(item.sellPrice * qty) }
            if (discount < 0 || discount > subtotal) throw AppException("Diskon tidak valid")
            val total = subtotal - discount
            val change: Long
            val paidFinal: Long
            if (method == PayMethod.TUNAI) {
                if (paid < total) throw AppException("Uang diterima kurang dari total")
                paidFinal = paid
                change = paid - total
            } else {
                paidFinal = total
                change = 0
            }

            val t = now()
            val today = LocalDate.now()
            val seq = db.transactionDao().countBetween(today.startMillis(), today.endMillis()) + 1
            val number = "TRX-%s-%04d".format(today.format(DateTimeFormatter.BASIC_ISO_DATE), seq)

            val tx = SalesTransaction(
                number = number, time = t, userId = u.id, cashierName = u.name, subtotal = subtotal,
                discount = discount, total = total, method = method, paid = paidFinal, change = change,
            )
            val txId = db.transactionDao().insert(tx)
            val items = mutableListOf<TransactionItem>()
            val updated = mutableListOf<RiceItem>()
            fresh.forEach { (item, qty) ->
                val ti = TransactionItem(
                    transactionId = txId, itemId = item.id, name = item.name, type = item.type, quality = item.quality,
                    sellPrice = item.sellPrice, buyPrice = item.buyPrice, qty = qty, subtotal = Math.round(item.sellPrice * qty),
                )
                items += ti.copy(id = db.transactionDao().insertItem(ti))
                updated += applyMovement(item, -qty, MoveKind.JUAL, "Penjualan $number", u.id, refId = txId, time = t)
            }
            TxWithItems(tx.copy(id = txId), items) to updated
        }
        notifier.lowStock(result.second.filter { it.stock <= it.minStock })
        return result.first
    }

    // ------------------------------------------------------------------ Riwayat transaksi (3.5)

    /** Kasir hanya melihat transaksinya sendiri (REQ-AUT-04). */
    fun observeTransactions(from: LocalDate, to: LocalDate): Flow<List<SalesTransaction>> {
        val u = actor()
        val uid = if (u.role == Role.CASHIER) u.id else null
        return db.transactionDao().observeBetween(from.startMillis(), to.endMillis(), uid)
    }

    suspend fun getTransaction(id: Long): TxWithItems? {
        val u = actor()
        val tx = db.transactionDao().get(id) ?: return null
        if (u.role == Role.CASHIER && tx.userId != u.id) return null
        return TxWithItems(tx, db.transactionDao().itemsOf(id))
    }

    /** REQ-TRX-06 */
    suspend fun voidTransaction(id: Long, reason: String) {
        val u = owner()
        if (reason.isBlank()) throw AppException("Alasan pembatalan wajib diisi")
        db.withTransaction {
            val tx = db.transactionDao().get(id) ?: throw AppException("Transaksi tidak ditemukan")
            if (tx.status == TxStatus.BATAL) throw AppException("Transaksi sudah dibatalkan")
            db.transactionDao().itemsOf(id).forEach { ti ->
                val item = db.itemDao().get(ti.itemId) ?: return@forEach
                applyMovement(item, ti.qty, MoveKind.BATAL, "Pembatalan ${tx.number}: ${reason.trim()}", u.id, refId = id)
            }
            db.transactionDao().update(tx.copy(status = TxStatus.BATAL, voidReason = reason.trim(), voidTime = now()))
            audit(u.id, "BATAL_TRANSAKSI", "${tx.number}: ${reason.trim()}")
        }
    }

    // ------------------------------------------------------------------ Laporan (3.6, 3.7)

    /** REQ-LTR-01..06 */
    suspend fun salesReport(from: LocalDate, to: LocalDate): SalesReport {
        owner()
        if (to.isBefore(from)) throw AppException("Tanggal akhir tidak boleh sebelum tanggal awal")
        if (ChronoUnit.DAYS.between(from, to) >= 366) throw AppException("Rentang tanggal maksimal 366 hari")
        val txs = db.transactionDao().between(from.startMillis(), to.endMillis())
        val ok = txs.filter { it.status == TxStatus.SELESAI }
        val sold = db.transactionDao().soldItemsBetween(from.startMillis(), to.endMillis())
        val total = ok.sumOf { it.total }
        val rows = sold.groupBy { it.itemId }.map { (_, l) ->
            SoldRow(l.first().name, l.first().type, l.first().quality, Fmt.round2(l.sumOf { it.qty }), l.sumOf { it.subtotal })
        }.sortedByDescending { it.amount }
        val withCost = sold.filter { it.buyPrice != null }
        val profit = withCost.sumOf { Math.round((it.sellPrice - it.buyPrice!!) * it.qty) }
        return SalesReport(
            count = ok.size,
            total = total,
            kg = Fmt.round2(sold.sumOf { it.qty }),
            avg = if (ok.isEmpty()) 0 else total / ok.size,
            voidCount = txs.size - ok.size,
            rows = rows,
            byMethod = ok.groupBy { it.method }.mapValues { (_, v) -> v.sumOf { it.total } },
            profit = profit,
            costMissing = withCost.size != sold.size,
        )
    }

    /**
     * REQ-LST-01..07. Stok awal dihitung mundur dari stok saat ini sehingga
     * stok akhir hari ini selalu sama dengan stok awal hari berikutnya.
     */
    suspend fun stockReport(day: LocalDate): StockReport {
        owner()
        if (day.isAfter(LocalDate.now())) throw AppException("Tanggal tidak boleh melebihi hari ini")
        val dayStart = day.startMillis()
        val dayEnd = day.endMillis()
        val items = db.itemDao().all()
        val moves = db.movementDao().since(dayStart).groupBy { it.itemId }
        val rows = items.mapNotNull { item ->
            val mv = moves[item.id].orEmpty()
            if (!item.active && mv.isEmpty()) return@mapNotNull null
            val open = Fmt.round2(item.stock - mv.sumOf { it.qty })
            val inDay = mv.filter { it.time <= dayEnd }
            val masuk = inDay.filter { it.kind == MoveKind.AWAL || it.kind == MoveKind.MASUK }.sumOf { it.qty }
            val sold = -inDay.filter { it.kind == MoveKind.JUAL || it.kind == MoveKind.BATAL }.sumOf { it.qty }
            val adj = inDay.filter { it.kind == MoveKind.SESUAI }.sumOf { it.qty }
            StockRow(item.name, item.type, item.quality, open, Fmt.round2(masuk), Fmt.round2(sold), Fmt.round2(adj), Fmt.round2(open + inDay.sumOf { it.qty })) to item
        }
        val data = rows.map { it.first }
        val value = rows.sumOf { (r, item) -> if (item.buyPrice != null) Math.round(r.close * item.buyPrice) else 0L }
        return StockReport(
            rows = data,
            totalClose = Fmt.round2(data.sumOf { it.close }),
            byType = data.groupBy { it.type }.mapValues { (_, v) -> Fmt.round2(v.sumOf { it.close }) },
            low = items.filter { it.active && it.stock <= it.minStock },
            inventoryValue = value,
        )
    }

    // ------------------------------------------------------------------ Cadangan (3.8)

    val lastBackup: Long get() = prefs.lastBackup

    /** REQ-BAK-01 */
    suspend fun backupTo(uri: Uri) {
        owner()
        withContext(Dispatchers.IO) {
            db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { it.moveToFirst() }
            val src = ctx.getDatabasePath(AppDatabase.NAME)
            val out = ctx.contentResolver.openOutputStream(uri) ?: throw AppException("Tidak dapat menulis ke lokasi yang dipilih")
            out.use { o -> src.inputStream().use { it.copyTo(o) } }
        }
        prefs.lastBackup = now()
    }

    /** REQ-BAK-02/03. Setelah berhasil, aplikasi harus dimulai ulang. */
    suspend fun restoreFrom(uri: Uri) {
        owner()
        withContext(Dispatchers.IO) {
            val tmp = File(ctx.cacheDir, "restore.db")
            try {
                val input = ctx.contentResolver.openInputStream(uri) ?: throw AppException("File tidak dapat dibaca")
                input.use { i -> tmp.outputStream().use { i.copyTo(it) } }
                try {
                    SQLiteDatabase.openDatabase(tmp.path, null, SQLiteDatabase.OPEN_READONLY).use { s ->
                        val tables = s.rawQuery(
                            "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name IN ('users','rice_items','sales_transactions')", null
                        ).use { c -> c.moveToFirst(); c.getInt(0) }
                        if (tables != 3) throw AppException("File bukan cadangan Toko Beras yang valid")
                        if (s.version != AppDatabase.VERSION) throw AppException("Versi cadangan (${s.version}) tidak cocok dengan aplikasi (${AppDatabase.VERSION})")
                    }
                } catch (e: AppException) {
                    throw e
                } catch (e: Exception) {
                    throw AppException("File cadangan tidak valid atau rusak")
                }
                db.close()
                val target = ctx.getDatabasePath(AppDatabase.NAME)
                File(target.path + "-wal").delete()
                File(target.path + "-shm").delete()
                tmp.copyTo(target, overwrite = true)
            } finally {
                tmp.delete()
            }
        }
    }
}
