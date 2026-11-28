package com.example.hpp.domain

import java.math.BigDecimal

/** Limits and decimal places of the numbers a user types (see docs/adr/0001). */
enum class Angka(val desimal: Int, val maksimum: BigDecimal) {
    UANG(2, BigDecimal("9999999999999.99")),
    QTY(3, BigDecimal("999999999.999")),
    JAM(2, BigDecimal("999999.99")),
    PERSEN(2, BigDecimal("9999.99"));

    /** Rejects negative values, zero when [harusLebihDariNol], and extra decimals. */
    fun periksa(nilai: BigDecimal, kolom: String, harusLebihDariNol: Boolean = false) {
        if (harusLebihDariNol && nilai.signum() <= 0) throw AturanDilanggar(kolom, "Isi angka lebih dari 0.")
        if (nilai.signum() < 0) throw AturanDilanggar(kolom, "Angka tidak boleh kurang dari 0.")
        if (nilai.stripTrailingZeros().scale() > desimal) {
            throw AturanDilanggar(kolom, "Paling banyak $desimal angka di belakang koma.")
        }
        if (nilai > maksimum) throw AturanDilanggar(kolom, "Angka terlalu besar.")
    }

    /** The scaled integer stored in the database. */
    fun keSimpanan(nilai: BigDecimal): Long = nilai.movePointRight(desimal).longValueExact()

    fun dariSimpanan(simpanan: Long): BigDecimal = BigDecimal.valueOf(simpanan, desimal)
}
