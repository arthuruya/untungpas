package com.example.hpp.domain

import java.math.BigDecimal
import java.security.SecureRandom
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** id-ID display and parsing: dot for thousands, comma for decimals. */
object Format {
    private val lokal = Locale.forLanguageTag("id-ID")
    private val simbol = DecimalFormatSymbols(lokal).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val tanggalPendek = DateTimeFormatter.ofPattern("d MMM yyyy", lokal)
    private val ribuan = Regex("-?[1-9]\\d{0,2}(\\.\\d{3})+")
    private val polos = Regex("-?\\d+(\\.\\d+)?")

    private fun tulis(pola: String, nilai: BigDecimal) = DecimalFormat(pola, simbol).format(nilai)

    /** "Rp3.400", or "Rp2.577,32" when there are sen. */
    fun rupiah(nilai: BigDecimal): String {
        val mutlak = nilai.abs()
        val bulat = mutlak.stripTrailingZeros().scale() <= 0
        val tanda = if (nilai.signum() < 0) "-" else ""
        return tanda + "Rp" + tulis(if (bulat) "#,##0" else "#,##0.00", mutlak)
    }

    /** A quantity or percentage, e.g. "1,5" or "12.000". */
    fun angka(nilai: BigDecimal): String = tulis("#,##0.###", nilai)

    /** The text put back into an input field. */
    fun isian(nilai: BigDecimal): String = nilai.stripTrailingZeros().toPlainString().replace('.', ',')

    fun tanggal(iso: String): String = LocalDate.parse(iso).format(tanggalPendek)

    private val simpananWaktu = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val tampilanWaktu = DateTimeFormatter.ofPattern("d MMM yyyy, HH.mm", lokal)

    fun waktu(iso: String): String = LocalDateTime.parse(iso, simpananWaktu).format(tampilanWaktu)

    /** Reads what a user typed; null when it is not a number. */
    fun baca(teks: String): BigDecimal? {
        val bersih = teks.trim()
        val baku = when {
            ',' in bersih -> bersih.replace(".", "").replace(',', '.')
            ribuan.matches(bersih) -> bersih.replace(".", "")
            else -> bersih
        }
        return if (polos.matches(baku)) BigDecimal(baku) else null
    }
}

/** The Pemilik's secret for setting a new password; shown once. */
object KodePemulihan {
    // No 0/O or 1/I/L, so a handwritten code is read back correctly.
    private const val HURUF = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"

    fun buat(): String {
        val acak = SecureRandom()
        return List(4) { String(CharArray(4) { HURUF[acak.nextInt(HURUF.length)] }) }.joinToString("-")
    }

    /** What is hashed: letters and digits only, upper case. */
    fun rapikan(kode: String): String = kode.filter { it.isLetterOrDigit() }.uppercase()
}
