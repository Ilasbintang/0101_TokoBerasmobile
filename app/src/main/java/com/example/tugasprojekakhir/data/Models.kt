package com.tokoberas.app.data

/** Kesalahan yang pesannya aman ditampilkan langsung ke pengguna. */
class AppException(message: String) : Exception(message)

data class ItemForm(
    val id: Long = 0,
    val code: String = "",
    val name: String = "",
    val type: String = "",
    val quality: String = "",
    val sellPrice: Long = 0,
    val buyPrice: Long? = null,
    val stock: Double = 0.0,
    val minStock: Double = 0.0,
    val note: String = "",
)

data class CartLine(val item: RiceItem, val qty: Double) {
    val subtotal: Long get() = Math.round(item.sellPrice * qty)
}

data class TxWithItems(val tx: SalesTransaction, val items: List<TransactionItem>)

data class SoldRow(
    val name: String,
    val type: String,
    val quality: String,
    val qty: Double,
    val amount: Long,
)

data class SalesReport(
    val count: Int,
    val total: Long,
    val kg: Double,
    val avg: Long,
    val voidCount: Int,
    val rows: List<SoldRow>,
    val byMethod: Map<String, Long>,
    val profit: Long,
    val costMissing: Boolean,
)

data class StockRow(
    val name: String,
    val type: String,
    val quality: String,
    val open: Double,
    val inQty: Double,
    val sold: Double,
    val adj: Double,
    val close: Double,
)

data class StockReport(
    val rows: List<StockRow>,
    val totalClose: Double,
    val byType: Map<String, Double>,
    val low: List<RiceItem>,
    val inventoryValue: Long,
)
