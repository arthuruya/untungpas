package com.example.hpp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class HitungHppTest {
    /** The worked example: total 250.000, 100 made, 3 reject, markup 30%, kelipatan 100. */
    @Test
    fun contohKerja() {
        val hasil = hitung(
            bahan = listOf(bahan("10.000", "15000")),
            tenagaKerja = listOf(kerja("4", "15000")),
            bopItem = listOf("40000"),
            reject = 3,
        )

        sama("150000.00", hasil.bbb)
        sama("60000.00", hasil.btkl)
        sama("40000.00", hasil.bop)
        sama("250000.00", hasil.totalHpp)
        assertEquals(97L, hasil.unitLayakJual)
        sama("2577.32", hasil.hppPerUnit)
        sama("3400.00", hasil.hargaJual)
        sama("822.68", hasil.labaPerUnit)
    }

    @Test
    fun bopPersentaseDihitungDariBtklDanMengabaikanItem() {
        val hasil = hitung(
            tenagaKerja = listOf(kerja("2", "25000"), kerja("1", "50000")),
            modeBop = ModeBop.PERSENTASE_BTKL,
            bopPersentase = "40",
            bopItem = listOf("999999"),
        )

        sama("100000.00", hasil.btkl)
        sama("40000.00", hasil.bop)
        sama("140000.00", hasil.totalHpp)
    }

    @Test
    fun bopPersentaseTanpaPersenDitolak() =
        ditolak("bop_persentase") { hitung(modeBop = ModeBop.PERSENTASE_BTKL) }

    @Test
    fun bopLangsungMenjumlahSemuaItemDanMengabaikanPersen() {
        val hasil = hitung(
            tenagaKerja = listOf(kerja("1", "100000")),
            bopPersentase = "50",
            bopItem = listOf("12500", "7500.50"),
        )

        sama("20000.50", hasil.bop)
    }

    @Test
    fun tanpaBtklDanBopHanyaBbb() {
        val hasil = hitung(bahan = listOf(bahan("0.250", "12000")), modeBop = null, diproduksi = 50)

        sama("3000.00", hasil.bbb)
        sama("0.00", hasil.btkl)
        sama("0.00", hasil.bop)
        sama("60.00", hasil.hppPerUnit)
    }

    @Test
    fun jumlahTidakValidDitolak() {
        ditolak("jumlah_reject") { hitung(diproduksi = 10, reject = 10) }
        ditolak("jumlah_reject") { hitung(diproduksi = 10, reject = 11) }
        ditolak("jumlah_reject") { hitung(diproduksi = 10, reject = -1) }
        ditolak("jumlah_diproduksi") { hitung(diproduksi = 0) }
        ditolak("kelipatan_pembulatan") { hitung(kelipatan = "0") }
    }

    @Test
    fun hargaTepatDiKelipatanTidakDinaikkan() {
        val hasil = hitung(bahan = listOf(bahan("1", "200000")), markup = "50")

        sama("2000.00", hasil.hppPerUnit)
        sama("3000.00", hasil.hargaJual)
        sama("1000.00", hasil.labaPerUnit)
    }

    /** 2577.32 x 1.3 = 3350.516, rounded up to each kelipatan; HPP itself stays. */
    @Test
    fun kelipatanLain() {
        listOf(
            Triple("1", "3351.00", "773.68"),
            Triple("50", "3400.00", "822.68"),
            Triple("500", "3500.00", "922.68"),
            Triple("1000", "4000.00", "1422.68"),
        ).forEach { (kelipatan, harga, laba) ->
            val hasil = hitung(bahan = listOf(bahan("1", "250000")), reject = 3, kelipatan = kelipatan)

            sama("2577.32", hasil.hppPerUnit)
            sama(harga, hasil.hargaJual)
            sama(laba, hasil.labaPerUnit)
        }
    }

    @Test
    fun markupNolTetapDibulatkanKeAtas() {
        val hasil = hitung(bahan = listOf(bahan("1", "10000")), diproduksi = 3, markup = "0")

        sama("3333.33", hasil.hppPerUnit)
        sama("3400.00", hasil.hargaJual)
        sama("66.67", hasil.labaPerUnit)
    }

    @Test
    fun komponenDibulatkanHalfUpKeSen() {
        sama("50000.00", hitung(tenagaKerja = listOf(kerja("1.50", "33333.33")), diproduksi = 1).btkl)
    }

    /** The Data contoh batches (db/seed.sql) and the numbers written in its log. */
    @Test
    fun batchDataContoh() {
        val kedua = hitung(
            bahan = listOf(bahan("10", "13000"), bahan("3", "20000")),
            tenagaKerja = listOf(kerja("4", "10000")),
            bopItem = listOf("30000"),
        )
        sama("2600.00", kedua.hppPerUnit)
        sama("3400.00", kedua.hargaJual)

        fun donat(markup: String) = hitung(
            bahan = listOf(bahan("5", "13000"), bahan("2", "16000"), bahan("0.5", "22000")),
            tenagaKerja = listOf(kerja("1", "60000")),
            modeBop = ModeBop.PERSENTASE_BTKL,
            bopPersentase = "50",
            diproduksi = 60,
            reject = 2,
            markup = markup,
            kelipatan = "500",
        )
        sama("3413.79", donat("25").hppPerUnit)
        sama("4500.00", donat("25").hargaJual)
        sama("5000.00", donat("40").hargaJual)
    }

    @Test
    fun rekapitulasiMemakaiRataRataTertimbang() {
        val roti = hitung(
            bahan = listOf(bahan("10", "15000")),
            tenagaKerja = listOf(kerja("4", "15000")),
            bopItem = listOf("40000"),
            reject = 3,
        )
        val kue = hitung(
            bahan = listOf(bahan("10", "10000")),
            tenagaKerja = listOf(kerja("2", "25000")),
            bopItem = listOf("50000"),
            diproduksi = 50,
        )

        val rekap = Rekapitulasi.susun(listOf(roti, kue))

        assertEquals(150L, rekap.totalDiproduksi)
        assertEquals(3L, rekap.totalReject)
        assertEquals(147L, rekap.totalUnitLayakJual)
        sama("250000.00", rekap.totalBbb)
        sama("110000.00", rekap.totalBtkl)
        sama("90000.00", rekap.totalBop)
        sama("450000.00", rekap.totalHpp)
        // 450.000 / 147, not the mean of 2.577,32 and 4.000.
        sama("3061.22", rekap.rataRataHppPerUnit!!)
    }

    @Test
    fun rekapitulasiKosongTanpaRataRata() {
        val rekap = Rekapitulasi.susun(emptyList())

        sama("0.00", rekap.totalHpp)
        assertEquals(null, rekap.rataRataHppPerUnit)
    }
}
