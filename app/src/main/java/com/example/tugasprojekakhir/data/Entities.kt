package com.tokoberas.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object Role {
    const val OWNER = "OWNER"
    const val CASHIER = "CASHIER"
}

object MoveKind {
    const val AWAL = "AWAL"       // stok awal saat beras dibuat
    const val MASUK = "MASUK"     // stok masuk (restock)
    const val JUAL = "JUAL"       // penjualan
    const val BATAL = "BATAL"     // pembatalan transaksi (stok kembali)
    const val SESUAI = "SESUAI"   // penyesuaian / stok opname
}

object PayMethod {
    const val TUNAI = "Tunai"
    const val TRANSFER = "Transfer"
    const val QRIS = "QRIS"
    val all = listOf(TUNAI, TRANSFER, QRIS)
}

object TxStatus {
    const val SELESAI = "SELESAI"
    const val BATAL = "BATAL"
}

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val pinHash: String,
    val salt: String,
    val active: Boolean = true,
)

@Entity(tableName = "store_profile")
data class StoreProfile(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val address: String = "",
    val phone: String = "",
)

@Entity(tableName = "rice_types", indices = [Index(value = ["name"], unique = true)])
data class RiceType(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(tableName = "rice_qualities", indices = [Index(value = ["name"], unique = true)])
data class RiceQuality(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(
    tableName = "rice_items",
    indices = [Index(value = ["code"], unique = true)],
)
data class RiceItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String,
    val type: String,
    val quality: String,
    val sellPrice: Long,
    val buyPrice: Long? = null,
    val stock: Double = 0.0,
    val minStock: Double = 0.0,
    val note: String = "",
    val active: Boolean = true,
)

@Entity(
    tableName = "stock_movements",
    foreignKeys = [ForeignKey(
        entity = RiceItem::class,
        parentColumns = ["id"],
        childColumns = ["itemId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("itemId"), Index("time")],
)
data class StockMovement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val itemId: Long,
    val kind: String,
    /** Perubahan stok bertanda: + masuk, - keluar. */
    val qty: Double,
    val before: Double,
    val after: Double,
    val reason: String = "",
    val userId: Long,
    val refId: Long? = null,
)

@Entity(
    tableName = "sales_transactions",
    indices = [Index(value = ["number"], unique = true), Index("time")],
)
data class SalesTransaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val number: String,
    val time: Long,
    val userId: Long,
    val cashierName: String,
    val subtotal: Long,
    val discount: Long,
    val total: Long,
    val method: String,
    val paid: Long,
    val change: Long,
    val status: String = TxStatus.SELESAI,
    val voidReason: String? = null,
    val voidTime: Long? = null,
)

@Entity(
    tableName = "transaction_items",
    foreignKeys = [ForeignKey(
        entity = SalesTransaction::class,
        parentColumns = ["id"],
        childColumns = ["transactionId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("transactionId"), Index("itemId")],
)
data class TransactionItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val transactionId: Long,
    val itemId: Long,
    val name: String,
    val type: String,
    val quality: String,
    val sellPrice: Long,
    val buyPrice: Long?,
    val qty: Double,
    val subtotal: Long,
)

@Entity(tableName = "audit_log")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long,
    val userId: Long,
    val action: String,
    val detail: String,
)
