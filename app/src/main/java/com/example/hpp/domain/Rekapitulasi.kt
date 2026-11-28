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

/** Null means "no limit". Dates are ISO text, so they compare as text. */
data class FilterRekap(val dari: String? = null, val sampai: String? = null, val produkId: Long? = null) {
    fun periksa() {
        if (dari != null && sampai != null && sampai < dari) {
            throw AturanDilanggar("sampai", "Tanggal akhir tidak boleh sebelum tanggal awal.")
        }
    }

    /** Only Lengkap batches have an HPP to add up. */
    fun cocok(batch: Batch): Boolean = batch.status == StatusBatch.LENGKAP &&
        (dari == null || batch.tanggal >= dari) &&
        (sampai == null || batch.tanggal <= sampai) &&
        (produkId == null || batch.produkId == produkId)
}

data class BarisRekap(val batch: Batch, val namaProduk: String, val hasil: HasilHpp)

/** The Rekapitulasi as CSV: comma separated, plain decimals with a dot. */
object CsvRekap {
    private val KEPALA = listOf(
        "Batch", "Tanggal", "Produk", "Diproduksi", "Reject", "Unit layak jual", "BBB", "BTKL", "BOP",
        "Total HPP", "HPP per unit", "Markup (%)", "Harga jual", "Laba per unit",
    )

    fun namaBerkas(filter: FilterRekap) =
        "rekapitulasi-hpp-${filter.dari ?: "awal"}-sd-${filter.sampai ?: "akhir"}.csv"

    fun tulis(baris: List<BarisRekap>): String {
        val rekap = Rekapitulasi.susun(baris.map { it.hasil })
        val isi = baris.map { (batch, nama, hasil) ->
            listOf(
                batch.id.toString(), batch.tanggal, teks(nama),
                hasil.jumlahDiproduksi.toString(), hasil.jumlahReject.toString(), hasil.unitLayakJual.toString(),
                hasil.bbb.toPlainString(), hasil.btkl.toPlainString(), hasil.bop.toPlainString(),
                hasil.totalHpp.toPlainString(), hasil.hppPerUnit.toPlainString(),
                hasil.markupPersen.toPlainString(), hasil.hargaJual.toPlainString(), hasil.labaPerUnit.toPlainString(),
            )
        }
        val total = listOf(
            "Total", "", "",
            rekap.totalDiproduksi.toString(), rekap.totalReject.toString(), rekap.totalUnitLayakJual.toString(),
            rekap.totalBbb.toPlainString(), rekap.totalBtkl.toPlainString(), rekap.totalBop.toPlainString(),
            rekap.totalHpp.toPlainString(), rekap.rataRataHppPerUnit?.toPlainString().orEmpty(), "", "", "",
        )
        return (listOf(KEPALA) + isi + listOf(total)).joinToString("") { it.joinToString(",") + "\n" }
    }

    /** Text typed by a user: never run as a spreadsheet formula, quoted when needed. */
    private fun teks(nilai: String): String {
        val aman = if (nilai.firstOrNull() in listOf('=', '+', '-', '@', '\t', '\r')) "'$nilai" else nilai
        return if (aman.any { it in ",\"\n\r" }) "\"${aman.replace("\"", "\"\"")}\"" else aman
    }
}
