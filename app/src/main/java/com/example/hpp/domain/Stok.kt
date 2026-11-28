package com.example.hpp.domain

import java.math.BigDecimal

/** Stok may go below zero (belanja is often recorded late); it never affects price. */
object Stok {
    /**
     * What to ADD to each bahan's stok when a batch's rows change from [lama] to [baru].
     * A new batch has no [lama]; a deleted one has no [baru]. Unchanged bahan are left out.
     */
    fun perubahan(lama: List<BarisBahan>, baru: List<BarisBahan>): Map<Long, BigDecimal> {
        val selisih = mutableMapOf<Long, BigDecimal>()
        lama.forEach { selisih.merge(it.bahanBakuId, it.qty, BigDecimal::add) }
        baru.forEach { selisih.merge(it.bahanBakuId, it.qty.negate(), BigDecimal::add) }
        return selisih.filterValues { it.signum() != 0 }
    }

    /** "Menipis": at or below the stok minimum. */
    fun menipis(stok: BigDecimal, minimum: BigDecimal): Boolean = stok <= minimum

    fun tambah(pelaku: Pelaku, stok: BigDecimal, jumlah: BigDecimal): BigDecimal {
        Izin.wajib(pelaku, Aksi.TAMBAH_STOK)
        Angka.QTY.periksa(jumlah, "jumlah", harusLebihDariNol = true)
        return stok + jumlah
    }
}
