package com.tokoberas.app.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Format tampilan sesuai UI-04: "Rp 1.250.000", "12,5 kg", "25 Nov 2026". */
object Fmt {
    val ID: Locale = Locale("id", "ID")
    private val symbols = DecimalFormatSymbols(ID)
    private val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", ID)
    private val dateTimeFmt = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", ID)

    fun rp(v: Long): String =
        (if (v < 0) "-Rp " else "Rp ") + DecimalFormat("#,##0", symbols).format(kotlin.math.abs(v))

    fun num(v: Double): String = DecimalFormat("#,##0.##", symbols).format(v)

    fun kg(v: Double): String = num(v) + " kg"

    fun date(d: LocalDate): String = dateFmt.format(d)

    fun date(ms: Long): String = dateFmt.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

    fun dateTime(ms: Long): String = dateTimeFmt.format(Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()))

    fun round2(v: Double): Double = Math.round(v * 100.0) / 100.0

    /** Menerima "1,5" maupun "1.5". Hasil dibulatkan 2 desimal. */
    fun parseKg(s: String): Double? =
        s.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }?.let { round2(it) }

    fun parseRp(s: String): Long? = s.filter { it.isDigit() }.toLongOrNull()
}

fun LocalDate.startMillis(): Long = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun LocalDate.endMillis(): Long = plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
