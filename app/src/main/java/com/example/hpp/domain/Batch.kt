package com.example.hpp.domain

import java.math.BigDecimal

data class BarisBahan(val bahanBakuId: Long, val qty: BigDecimal, val hargaSatuan: BigDecimal)

data class BarisKerja(val keterangan: String, val jam: BigDecimal, val tarifPerJam: BigDecimal)

data class BarisBop(val keterangan: String, val nominal: BigDecimal)

/** One Batch produksi with all its rows. [id] is 0 until it is stored. */
data class Batch(
    val id: Long = 0,
    val produkId: Long,
    val resepId: Long? = null,
    val tanggal: String,
    val jumlahDiproduksi: Long,
    val jumlahReject: Long,
    val status: StatusBatch,
    val modeBop: ModeBop?,
    val bopPersentase: BigDecimal?,
    val markupPersen: BigDecimal?,
    val dibuatOleh: Long,
    val diubahOleh: Long? = null,
    val bahan: List<BarisBahan>,
    val tenagaKerja: List<BarisKerja>,
    val bopItem: List<BarisBop>,
) {
    /** The batch's own markup once set, else the Produk's markup default. */
    fun hitung(produk: MasterProduk): HasilHpp = HitungHpp.hitung(
        DataHitung(
            bahan = bahan.map { BiayaBahan(it.qty, it.hargaSatuan) },
            tenagaKerja = tenagaKerja.map { BiayaTenagaKerja(it.jam, it.tarifPerJam) },
            modeBop = modeBop,
            bopPersentase = bopPersentase,
            bopItem = bopItem.map { it.nominal },
            jumlahDiproduksi = jumlahDiproduksi,
            jumlahReject = jumlahReject,
            markupPersen = markupPersen ?: produk.markupDefault,
            kelipatanPembulatan = produk.kelipatanPembulatan,
        ),
    )
}

data class MasterProduk(
    val id: Long,
    val markupDefault: BigDecimal,
    val kelipatanPembulatan: BigDecimal,
    val aktif: Boolean,
)

data class MasterBahan(val id: Long, val nama: String, val hargaSatuan: BigDecimal, val aktif: Boolean)
