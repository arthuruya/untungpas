package com.example.hpp.domain

import java.math.BigDecimal
import java.math.RoundingMode

/** Totals across Lengkap batches. A Draft has no HPP and is never passed in. */
data class Rekapitulasi(
    val totalDiproduksi: Long,
    val totalReject: Long,
    val totalUnitLayakJual: Long,
    val totalBbb: BigDecimal,
    val totalBtkl: BigDecimal,
    val totalBop: BigDecimal,
    val totalHpp: BigDecimal,
    /** Weighted: total HPP / total unit layak jual. Null when there is no batch. */
    val rataRataHppPerUnit: BigDecimal?,
) {
    companion object {
        fun susun(hasil: List<HasilHpp>): Rekapitulasi {
            fun jumlah(kolom: (HasilHpp) -> BigDecimal) =
                hasil.fold(BigDecimal("0.00")) { total, satu -> total + kolom(satu) }

            val layakJual = hasil.sumOf { it.unitLayakJual }
            val totalHpp = jumlah { it.totalHpp }

            return Rekapitulasi(
                totalDiproduksi = hasil.sumOf { it.jumlahDiproduksi },
                totalReject = hasil.sumOf { it.jumlahReject },
                totalUnitLayakJual = layakJual,
                totalBbb = jumlah { it.bbb },
                totalBtkl = jumlah { it.btkl },
                totalBop = jumlah { it.bop },
                totalHpp = totalHpp,
                rataRataHppPerUnit = if (layakJual > 0) {
                    totalHpp.divide(BigDecimal.valueOf(layakJual), 2, RoundingMode.HALF_UP)
                } else {
                    null
                },
            )
        }
    }
}
