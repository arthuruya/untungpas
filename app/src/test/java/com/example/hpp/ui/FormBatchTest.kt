package com.example.hpp.ui

import com.example.hpp.domain.MasterProduk
import com.example.hpp.domain.ModeBop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormBatchTest {
    private val roti = MasterProduk(1, "30".toBigDecimal(), "100".toBigDecimal(), true)

    private val contoh = FormBatch(
        produkId = 1,
        tanggal = "2026-11-28",
        diproduksi = "100",
        reject = "3",
        bahan = listOf(BarisBahanForm(bahanId = 1, qty = "10"), BarisBahanForm()),
        kerja = listOf(BarisKerjaForm("Adonan", "4", "15.000")),
        modeBop = ModeBop.LANGSUNG,
        bop = listOf(BarisBopForm("Gas", "40000"), BarisBopForm()),
    )

    private val harga = { _: Long -> "15000".toBigDecimal() }

    @Test
    fun barisKosongDibuang() {
        val (isian, galat) = contoh.periksa()

        assertEquals(emptyMap<String, String>(), galat)
        assertEquals(1, isian!!.bahan.size)
        assertEquals(1, isian.bopItem.size)
        assertNull(isian.bahan.single().hargaSatuan)
        assertEquals("15000", isian.tenagaKerja.single().tarifPerJam.toPlainString())
    }

    @Test
    fun galatDitaruhPadaKolomnya() {
        val (isian, galat) = contoh.copy(
            produkId = 0,
            diproduksi = "",
            reject = "x",
            bahan = listOf(BarisBahanForm(qty = "0")),
            kerja = listOf(BarisKerjaForm("", "empat", "")),
        ).periksa()

        assertNull(isian)
        assertEquals(
            setOf(
                "produk", "diproduksi", "reject", "bahan.0.id", "bahan.0.qty",
                "kerja.0.keterangan", "kerja.0.jam", "kerja.0.tarif",
            ),
            galat.keys,
        )
    }

    @Test
    fun rejectHarusKurangDariDiproduksi() {
        assertEquals(setOf("reject"), contoh.copy(reject = "100").periksa().second.keys)
        assertEquals("0", contoh.copy(reject = "").periksa().first!!.jumlahReject.toString())
    }

    @Test
    fun pratinjauContohKerja() {
        val hasil = contoh.pratinjau(roti, harga)!!

        assertEquals("2577.32", hasil.hasil.hppPerUnit.toPlainString())
        assertEquals("3400.00", hasil.hasil.hargaJual.toPlainString())
        assertEquals(true, hasil.jumlahLengkap)
    }

    @Test
    fun pratinjauBerjalanSaatIsianBelumLengkap() {
        val hasil = contoh.copy(diproduksi = "", kerja = listOf(BarisKerjaForm("a", "4", ""))).pratinjau(roti, harga)!!

        assertEquals("150000.00", hasil.hasil.bbb.toPlainString())
        assertEquals("0.00", hasil.hasil.btkl.toPlainString())
        assertEquals(false, hasil.jumlahLengkap)
    }

    @Test
    fun hargaPratinjauMemakaiKetikanLaluSnapshotLaluMaster() {
        fun bbb(baris: BarisBahanForm) =
            contoh.copy(bahan = listOf(baris)).pratinjau(roti, harga)!!.hasil.bbb.toPlainString()

        assertEquals("20000.00", bbb(BarisBahanForm(1, "2", harga = "10000", hargaAwal = "12000")))
        assertEquals("24000.00", bbb(BarisBahanForm(1, "2", hargaAwal = "12000")))
        assertEquals("30000.00", bbb(BarisBahanForm(1, "2")))
    }
}
