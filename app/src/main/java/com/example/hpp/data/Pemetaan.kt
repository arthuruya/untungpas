package com.example.hpp.data

import com.example.hpp.domain.Angka
import com.example.hpp.domain.BarisBahan
import com.example.hpp.domain.BarisBop
import com.example.hpp.domain.BarisKerja
import com.example.hpp.domain.Batch
import com.example.hpp.domain.MasterBahan
import com.example.hpp.domain.MasterProduk
import java.math.BigDecimal

/* Between scaled integers in the database and BigDecimal in the rules. */

fun Long.uang(): BigDecimal = Angka.UANG.dariSimpanan(this)

fun Long.qty(): BigDecimal = Angka.QTY.dariSimpanan(this)

fun Long.jam(): BigDecimal = Angka.JAM.dariSimpanan(this)

fun Long.persen(): BigDecimal = Angka.PERSEN.dariSimpanan(this)

fun BigDecimal.keUang(): Long = Angka.UANG.keSimpanan(this)

fun BigDecimal.keQty(): Long = Angka.QTY.keSimpanan(this)

fun BigDecimal.keJam(): Long = Angka.JAM.keSimpanan(this)

fun BigDecimal.kePersen(): Long = Angka.PERSEN.keSimpanan(this)

fun Produk.keMaster() = MasterProduk(id, markupDefault.persen(), kelipatanPembulatan.uang(), aktif)

fun BahanBaku.keMaster() = MasterBahan(id, nama, hargaSatuan.uang(), aktif)

fun BatchDenganBaris.keDomain() = Batch(
    id = batch.id,
    produkId = batch.produkId,
    resepId = batch.resepId,
    tanggal = batch.tanggal,
    jumlahDiproduksi = batch.jumlahDiproduksi,
    jumlahReject = batch.jumlahReject,
    status = batch.status,
    modeBop = batch.modeBop,
    bopPersentase = batch.bopPersentase?.persen(),
    markupPersen = batch.markupPersen?.persen(),
    dibuatOleh = batch.dibuatOleh,
    diubahOleh = batch.diubahOleh,
    bahan = bahan.sortedBy { it.id }.map { BarisBahan(it.bahanBakuId, it.qty.qty(), it.hargaSatuan.uang()) },
    tenagaKerja = tenagaKerja.sortedBy { it.id }.map { BarisKerja(it.keterangan, it.jam.jam(), it.tarifPerJam.uang()) },
    bopItem = bopItem.sortedBy { it.id }.map { BarisBop(it.keterangan, it.nominal.uang()) },
)
