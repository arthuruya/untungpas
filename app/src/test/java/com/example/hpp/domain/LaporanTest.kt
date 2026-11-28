package com.example.hpp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private val roti = MasterProduk(1, d("30.00"), d("100.00"), true)

/** The worked example: BBB 150.000 + BTKL 60.000 + BOP 40.000, 100 produced, 3 reject. */
private fun contoh(tanggal: String = "2026-11-10", produkId: Long = 1, status: StatusBatch = StatusBatch.LENGKAP) = Batch(
    id = 7,
    produkId = produkId,
    tanggal = tanggal,
    jumlahDiproduksi = 100,
    jumlahReject = 3,
    status = status,
    modeBop = ModeBop.LANGSUNG,
    bopPersentase = null,
    markupPersen = d("30.00"),
    dibuatOleh = 1,
    bahan = listOf(BarisBahan(1, d("10.000"), d("15000.00"))),
    tenagaKerja = listOf(BarisKerja("Adonan", d("4.00"), d("15000.00"))),
    bopItem = listOf(BarisBop("Gas", d("40000.00"))),
)

class LaporanTest {
    private val namaBahan = mapOf(1L to ("Tepung" to "kg"))

    private fun dokumen(batch: Batch) = LaporanBatch.susun(batch, roti, "Roti coklat", "buah", namaBahan)

    private fun Dokumen.nilai(bagian: String, label: String) =
        this.bagian.single { it.judul == bagian }.baris.single { it.label == label }.nilai

    @Test
    fun batchLengkapPunyaTigaLaporan() {
        val dokumen = dokumen(contoh())

        assertEquals(
            listOf("Laporan Rincian Biaya", "Laporan HPP", "Laporan Harga Jual"),
            dokumen.bagian.map { it.judul },
        )
        assertEquals("Rp150.000", dokumen.nilai("Laporan Rincian Biaya", "Total BBB"))
        assertEquals("97 buah", dokumen.nilai("Laporan HPP", "Unit layak jual"))
        assertEquals("Rp2.577,32", dokumen.nilai("Laporan HPP", "HPP per buah"))
        assertEquals("Rp3.400", dokumen.nilai("Laporan Harga Jual", "Harga jual"))
        assertEquals("Rp822,68", dokumen.nilai("Laporan Harga Jual", "Laba per buah"))
    }

    @Test
    fun batchDraftHanyaRincianBiayaTanpaTotal() {
        val dokumen = dokumen(contoh(status = StatusBatch.DRAFT))

        assertEquals(listOf("Laporan Rincian Biaya"), dokumen.bagian.map { it.judul })
        assertTrue(dokumen.bagian.single().baris.none { it.label.startsWith("Total") })
    }

    private fun baris(batch: Batch, nama: String = "Roti coklat") = BarisRekap(batch, nama, batch.hitung(roti))

    @Test
    fun filterMembuangDraftDanYangDiLuarPeriodeAtauProduk() {
        val semua = listOf(
            contoh("2026-10-31"),
            contoh("2026-11-01"),
            contoh("2026-11-30"),
            contoh("2026-12-01"),
            contoh("2026-11-10", produkId = 2),
            contoh("2026-11-10", status = StatusBatch.DRAFT),
        )
        val filter = FilterRekap("2026-11-01", "2026-11-30", produkId = 1)

        assertEquals(listOf("2026-11-01", "2026-11-30"), semua.filter(filter::cocok).map { it.tanggal })
    }

    @Test
    fun tanggalAkhirTidakBolehSebelumAwal() {
        ditolak("sampai") { FilterRekap("2026-11-30", "2026-11-01").periksa() }
        FilterRekap("2026-11-01", "2026-11-01").periksa()
        FilterRekap(sampai = "2026-11-01").periksa()
    }

    @Test
    fun csvSatuBarisPerBatchDanBarisTotal() {
        val csv = CsvRekap.tulis(listOf(baris(contoh()))).trim().lines()

        assertEquals(3, csv.size)
        assertTrue(csv[0].startsWith("Batch,Tanggal,Produk,"))
        assertEquals(
            "7,2026-11-10,Roti coklat,100,3,97,150000.00,60000.00,40000.00,250000.00,2577.32,30.00,3400.00,822.68",
            csv[1],
        )
        assertEquals("Total,,,100,3,97,150000.00,60000.00,40000.00,250000.00,2577.32,,,", csv[2])
    }

    @Test
    fun csvMengutipKomaDanMenetralkanRumus() {
        assertTrue(CsvRekap.tulis(listOf(baris(contoh(), "Roti, \"isi\""))).contains(",\"Roti, \"\"isi\"\"\","))
        assertTrue(CsvRekap.tulis(listOf(baris(contoh(), "=1+1"))).contains(",'=1+1,"))
    }

    @Test
    fun namaBerkasCsvMengikutiPeriode() {
        assertEquals("rekapitulasi-hpp-awal-sd-2026-11-30.csv", CsvRekap.namaBerkas(FilterRekap(sampai = "2026-11-30")))
    }
}
