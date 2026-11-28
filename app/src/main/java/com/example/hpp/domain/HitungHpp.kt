package com.example.hpp.domain

import java.math.BigDecimal
import java.math.RoundingMode

data class BiayaBahan(val qty: BigDecimal, val hargaSatuan: BigDecimal)

data class BiayaTenagaKerja(val jam: BigDecimal, val tarifPerJam: BigDecimal)

data class DataHitung(
    val bahan: List<BiayaBahan>,
    val tenagaKerja: List<BiayaTenagaKerja>,
    val modeBop: ModeBop?,
    val bopPersentase: BigDecimal?,
    val bopItem: List<BigDecimal>,
    val jumlahDiproduksi: Long,
    val jumlahReject: Long,
    val markupPersen: BigDecimal,
    /** Whole rupiah. */
    val kelipatanPembulatan: BigDecimal,
)

data class HasilHpp(
    val bbb: BigDecimal,
    val btkl: BigDecimal,
    val bop: BigDecimal,
    val totalHpp: BigDecimal,
    val jumlahDiproduksi: Long,
    val jumlahReject: Long,
    val unitLayakJual: Long,
    val hppPerUnit: BigDecimal,
    val markupPersen: BigDecimal,
    val kelipatanPembulatan: BigDecimal,
    val hargaJual: BigDecimal,
    val labaPerUnit: BigDecimal,
)

/** Full costing for one Batch produksi. Results are computed, never stored. */
object HitungHpp {
    fun hitung(data: DataHitung): HasilHpp {
        periksaJumlah(data.jumlahDiproduksi, data.jumlahReject)
        if (data.kelipatanPembulatan < BigDecimal.ONE) {
            throw AturanDilanggar("kelipatan_pembulatan", "Kelipatan pembulatan paling sedikit Rp1.")
        }

        val bbb = data.bahan.sumOf { it.qty * it.hargaSatuan }.keSen()
        val btkl = data.tenagaKerja.sumOf { it.jam * it.tarifPerJam }.keSen()
        val bop = when (data.modeBop) {
            ModeBop.LANGSUNG -> data.bopItem.sumOf { it }
            ModeBop.PERSENTASE_BTKL -> {
                val persen = data.bopPersentase
                    ?: throw AturanDilanggar("bop_persentase", "Isi persentase BOP.")
                btkl * persen.movePointLeft(2)
            }
            null -> BigDecimal.ZERO
        }.keSen()

        val total = bbb + btkl + bop
        val layakJual = data.jumlahDiproduksi - data.jumlahReject
        val hppPerUnit = total.divide(BigDecimal.valueOf(layakJual), 2, RoundingMode.HALF_UP)

        // Round UP to the next multiple; a price already on a multiple stays.
        val sebelumDibulatkan = hppPerUnit * (BigDecimal.ONE + data.markupPersen.movePointLeft(2))
        val hargaJual = sebelumDibulatkan
            .divide(data.kelipatanPembulatan, 0, RoundingMode.CEILING)
            .multiply(data.kelipatanPembulatan)
            .keSen()

        return HasilHpp(
            bbb = bbb,
            btkl = btkl,
            bop = bop,
            totalHpp = total,
            jumlahDiproduksi = data.jumlahDiproduksi,
            jumlahReject = data.jumlahReject,
            unitLayakJual = layakJual,
            hppPerUnit = hppPerUnit,
            markupPersen = data.markupPersen,
            kelipatanPembulatan = data.kelipatanPembulatan,
            hargaJual = hargaJual,
            labaPerUnit = hargaJual - hppPerUnit,
        )
    }

    /** 0 <= reject < diproduksi. */
    fun periksaJumlah(diproduksi: Long, reject: Long) {
        if (diproduksi < 1) throw AturanDilanggar("jumlah_diproduksi", "Jumlah diproduksi paling sedikit 1.")
        if (reject < 0 || reject >= diproduksi) {
            throw AturanDilanggar("jumlah_reject", "Reject harus 0 atau lebih dan kurang dari jumlah diproduksi.")
        }
    }

    private fun BigDecimal.keSen(): BigDecimal = setScale(2, RoundingMode.HALF_UP)
}
