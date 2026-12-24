package com.tokoberas.app.util

import com.tokoberas.app.data.SalesReport
import com.tokoberas.app.data.StockReport
import com.tokoberas.app.data.StoreProfile
import com.tokoberas.app.data.TxStatus
import com.tokoberas.app.data.TxWithItems
import java.time.LocalDate

/** Penyusun isi struk dan laporan (TRX-03, LTR-*, LST-*). */
object Documents {
    private const val W = 40

    private fun center(s: String, w: Int = W) = if (s.length >= w) s else " ".repeat((w - s.length) / 2) + s
    private fun kv(k: String, v: String, w: Int = W) = k + " ".repeat((w - k.length - v.length).coerceAtLeast(1)) + v
    private fun rule(w: Int = W, c: Char = '-') = c.toString().repeat(w)

    fun receipt(store: StoreProfile?, t: TxWithItems): List<String> {
        val tx = t.tx
        val l = mutableListOf<String>()
        l += center(store?.name.orEmpty())
        store?.address?.takeIf { it.isNotBlank() }?.let { l += center(it) }
        store?.phone?.takeIf { it.isNotBlank() }?.let { l += center("Telp: $it") }
        l += rule()
        l += "No   : ${tx.number}"
        l += "Tgl  : ${Fmt.dateTime(tx.time)}"
        l += "Kasir: ${tx.cashierName}"
        l += rule()
        t.items.forEach {
            l += "${it.name} (${it.type}/${it.quality})".take(W)
            l += kv("  ${Fmt.kg(it.qty)} x ${Fmt.rp(it.sellPrice)}", Fmt.rp(it.subtotal))
        }
        l += rule()
        l += kv("Subtotal", Fmt.rp(tx.subtotal))
        if (tx.discount > 0) l += kv("Diskon", "-" + Fmt.rp(tx.discount))
        l += kv("TOTAL", Fmt.rp(tx.total))
        l += kv("Bayar (${tx.method})", Fmt.rp(tx.paid))
        l += kv("Kembalian", Fmt.rp(tx.change))
        l += rule()
        if (tx.status == TxStatus.BATAL) {
            l += center("*** TRANSAKSI DIBATALKAN ***")
            tx.voidReason?.let { l += "Alasan: $it" }
        }
        l += center("Terima kasih")
        return l
    }

    private fun period(from: LocalDate, to: LocalDate) =
        if (from == to) Fmt.date(from) else "${Fmt.date(from)} - ${Fmt.date(to)}"

    fun salesLines(store: StoreProfile?, from: LocalDate, to: LocalDate, r: SalesReport, showProfit: Boolean): List<String> {
        val w = 90
        val l = mutableListOf<String>()
        l += store?.name.orEmpty()
        l += "LAPORAN TRANSAKSI  ${period(from, to)}"
        l += rule(w, '=')
        l += kv("Jumlah transaksi", r.count.toString(), 40)
        l += kv("Total penjualan", Fmt.rp(r.total), 40)
        l += kv("Total berat terjual", Fmt.kg(r.kg), 40)
        l += kv("Rata-rata transaksi", Fmt.rp(r.avg), 40)
        l += kv("Transaksi dibatalkan", r.voidCount.toString(), 40)
        if (showProfit) {
            l += kv("Estimasi laba kotor", Fmt.rp(r.profit), 40)
            if (r.costMissing) l += "* Sebagian beras tanpa harga beli tidak dihitung."
        }
        l += ""
        l += "RINCIAN PER BERAS"
        l += "Nama".padEnd(34) + "Jenis/Kualitas".padEnd(24) + "Berat".padStart(12) + "Nilai".padStart(18)
        l += rule(w)
        r.rows.forEach {
            l += it.name.take(33).padEnd(34) + "${it.type}/${it.quality}".take(23).padEnd(24) +
                Fmt.kg(it.qty).padStart(12) + Fmt.rp(it.amount).padStart(18)
        }
        l += ""
        l += "PER METODE PEMBAYARAN"
        r.byMethod.forEach { (m, v) -> l += kv(m, Fmt.rp(v), 40) }
        return l
    }

    fun salesCsv(from: LocalDate, to: LocalDate, r: SalesReport): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        rows += listOf("Laporan Transaksi", period(from, to))
        rows += listOf("Jumlah transaksi", r.count.toString())
        rows += listOf("Total penjualan (Rp)", r.total.toString())
        rows += listOf("Total berat terjual (kg)", r.kg.toString())
        rows += listOf("Transaksi dibatalkan", r.voidCount.toString())
        rows += listOf("Estimasi laba kotor (Rp)", r.profit.toString())
        rows.add(emptyList())
        rows += listOf("Nama", "Jenis", "Kualitas", "Berat (kg)", "Nilai (Rp)")
        r.rows.forEach { rows += listOf(it.name, it.type, it.quality, it.qty.toString(), it.amount.toString()) }
        rows.add(emptyList())
        rows += listOf("Metode", "Total (Rp)")
        r.byMethod.forEach { (m, v) -> rows += listOf(m, v.toString()) }
        return rows
    }

    fun stockLines(store: StoreProfile?, day: LocalDate, r: StockReport, showValue: Boolean): List<String> {
        val w = 90
        val l = mutableListOf<String>()
        l += store?.name.orEmpty()
        l += "LAPORAN STOK  ${Fmt.date(day)}"
        l += rule(w, '=')
        l += "Nama".padEnd(30) + "Awal".padStart(10) + "Masuk".padStart(10) + "Terjual".padStart(10) + "Sesuai".padStart(10) + "Akhir".padStart(10)
        l += rule(w)
        r.rows.forEach {
            l += "${it.name} (${it.quality})".take(29).padEnd(30) + Fmt.num(it.open).padStart(10) + Fmt.num(it.inQty).padStart(10) +
                Fmt.num(it.sold).padStart(10) + Fmt.num(it.adj).padStart(10) + Fmt.num(it.close).padStart(10)
        }
        l += rule(w)
        l += kv("Total stok akhir", Fmt.kg(r.totalClose), 40)
        r.byType.forEach { (t, v) -> l += kv("  $t", Fmt.kg(v), 40) }
        if (showValue) l += kv("Nilai persediaan", Fmt.rp(r.inventoryValue), 40)
        if (r.low.isNotEmpty()) {
            l += ""
            l += "STOK MENIPIS / HABIS (saat ini)"
            r.low.forEach { l += "  ${it.name} (${it.quality}): ${Fmt.kg(it.stock)} / min ${Fmt.kg(it.minStock)}" }
        }
        return l
    }

    fun stockCsv(day: LocalDate, r: StockReport): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        rows += listOf("Laporan Stok", Fmt.date(day))
        rows += listOf("Nama", "Jenis", "Kualitas", "Stok awal (kg)", "Masuk (kg)", "Terjual (kg)", "Penyesuaian (kg)", "Stok akhir (kg)")
        r.rows.forEach { rows += listOf(it.name, it.type, it.quality, it.open.toString(), it.inQty.toString(), it.sold.toString(), it.adj.toString(), it.close.toString()) }
        rows += listOf("Total stok akhir (kg)", r.totalClose.toString())
        return rows
    }
}
