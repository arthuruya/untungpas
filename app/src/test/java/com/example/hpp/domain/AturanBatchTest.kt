package com.example.hpp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Behaviour ported from the web SimpanBatch service and its feature tests. */
class AturanBatchTest {
    private val operator = Pelaku(2, Peran.OPERATOR)
    private val keuangan = Pelaku(3, Peran.KEUANGAN)
    private val manajer = Pelaku(4, Peran.MANAJER)

    private val roti = MasterProduk(id = 1, markupDefault = d("30"), kelipatanPembulatan = d("100"), aktif = true)
    private val tepung = MasterBahan(id = 1, nama = "Tepung", hargaSatuan = d("15000.00"), aktif = true)
    private val master = mapOf(1L to tepung)

    private fun isian(
        qty: String = "10",
        harga: String? = null,
        perbaruiMaster: Boolean = false,
        tenagaKerja: List<BarisKerja> = listOf(BarisKerja("Pembuat adonan", d("4"), d("15000"))),
        modeBop: ModeBop? = ModeBop.LANGSUNG,
        reject: Long = 3,
    ) = IsianBatch(
        produkId = 1,
        tanggal = "2026-11-15",
        jumlahDiproduksi = 100,
        jumlahReject = reject,
        bahan = listOf(IsianBahan(1, d(qty), harga?.let(::d), perbaruiMaster)),
        tenagaKerja = tenagaKerja,
        modeBop = modeBop,
        bopItem = listOf(BarisBop("Gas dan listrik", d("40000"))),
    )

    private fun susun(
        isian: IsianBatch,
        pelaku: Pelaku = keuangan,
        lama: Batch? = null,
        produk: MasterProduk = roti,
        bahan: Map<Long, MasterBahan> = master,
    ) = AturanBatch.susun(pelaku, lama, isian, produk, bahan)

    private fun draft() = susun(isian(tenagaKerja = emptyList(), modeBop = null), pelaku = operator).batch.copy(id = 7)

    private fun lengkap() = susun(isian()).batch.copy(id = 7)

    @Test
    fun hanyaBahanMenjadiDraft() {
        val rencana = susun(isian(tenagaKerja = emptyList(), modeBop = null))

        assertEquals(StatusBatch.DRAFT, rencana.batch.status)
        assertNull(rencana.batch.markupPersen)
        assertNull(rencana.hasil)
        assertEquals(3L, rencana.batch.dibuatOleh)
        assertNull(rencana.batch.diubahOleh)
        sama("15000.00", rencana.batch.bahan.single().hargaSatuan)
        assertEquals("-10", rencana.perubahanStok.getValue(1).stripTrailingZeros().toPlainString())
        assertEquals(listOf("buat_batch"), rencana.log.map { it.aksi })
    }

    @Test
    fun contohKerjaMenjadiLengkapDenganSalinanMarkup() {
        // 10 x 15.000 + 4 x 15.000 + 40.000 = 250.000
        val rencana = susun(isian())

        assertEquals(StatusBatch.LENGKAP, rencana.batch.status)
        sama("30.00", rencana.batch.markupPersen!!)
        sama("2577.32", rencana.hasil!!.hppPerUnit)
        sama("3400.00", rencana.hasil.hargaJual)
        assertEquals(listOf("buat_batch", "lengkapi_batch"), rencana.log.map { it.aksi })
        assertEquals("HPP/unit 2577.32, harga jual 3400.00", rencana.log.last().keterangan)
    }

    @Test
    fun markupYangSudahAdaDipertahankan() {
        val lama = lengkap().copy(markupPersen = d("45"))

        val rencana = susun(isian(reject = 0), lama = lama, produk = roti.copy(markupDefault = d("50")))

        sama("45.00", rencana.batch.markupPersen!!)
        sama("2500.00", rencana.hasil!!.hppPerUnit)
        assertEquals(3L, rencana.batch.diubahOleh)
        assertEquals(listOf("ubah_batch"), rencana.log.map { it.aksi })
    }

    @Test
    fun draftMenjadiLengkapSaatKeuanganMengisi() {
        val rencana = susun(isian(), lama = draft(), bahan = mapOf(1L to tepung.copy(hargaSatuan = d("99000"))))

        assertEquals(StatusBatch.LENGKAP, rencana.batch.status)
        assertEquals(2L, rencana.batch.dibuatOleh)
        assertEquals(3L, rencana.batch.diubahOleh)
        // The snapshot from the Draft stays although the master price moved.
        sama("15000.00", rencana.batch.bahan.single().hargaSatuan)
        assertTrue(rencana.perubahanStok.isEmpty())
        assertEquals(listOf("ubah_batch", "lengkapi_batch"), rencana.log.map { it.aksi })
    }

    @Test
    fun batchLengkapTidakBolehKehilanganBtklAtauModeBop() {
        ditolak("tenaga_kerja") { susun(isian(tenagaKerja = emptyList()), lama = lengkap()) }
        ditolak("mode_bop") { susun(isian(modeBop = null), lama = lengkap()) }
    }

    @Test
    fun hargaBarisHanyaUntukBatchItu() {
        val rencana = susun(isian(harga = "16000"))

        sama("16000.00", rencana.batch.bahan.single().hargaSatuan)
        assertTrue(rencana.hargaMasterBaru.isEmpty())
    }

    @Test
    fun adaBahanBerubahMemperbaruiHargaMaster() {
        val rencana = susun(isian(harga = "16000", perbaruiMaster = true))

        sama("16000.00", rencana.hargaMasterBaru.getValue(1))
        val log = rencana.log.single { it.aksi == "ubah_harga_bahan" }
        assertEquals("Harga Tepung: 15000.00 → 16000.00", log.keterangan)
        assertEquals(1L, log.bahanBakuId)
    }

    @Test
    fun hargaSamaTidakDicatatSebagaiPerubahan() {
        assertTrue(susun(isian(harga = "15000", perbaruiMaster = true)).hargaMasterBaru.isEmpty())
    }

    @Test
    fun operatorTidakMengisiBtklBopAtauHarga() {
        val rencana = susun(isian(harga = "99", perbaruiMaster = true), pelaku = operator)

        assertEquals(StatusBatch.DRAFT, rencana.batch.status)
        assertTrue(rencana.batch.tenagaKerja.isEmpty())
        assertTrue(rencana.batch.bopItem.isEmpty())
        assertNull(rencana.batch.modeBop)
        sama("15000.00", rencana.batch.bahan.single().hargaSatuan)
        assertTrue(rencana.hargaMasterBaru.isEmpty())
    }

    @Test
    fun operatorMengubahBatchLengkapMiliknyaTanpaMenyentuhBtklBop() {
        val lama = lengkap().copy(dibuatOleh = 2)

        val rencana = susun(isian(qty = "12", tenagaKerja = emptyList(), modeBop = null), pelaku = operator, lama = lama)

        assertEquals(StatusBatch.LENGKAP, rencana.batch.status)
        assertEquals(ModeBop.LANGSUNG, rencana.batch.modeBop)
        assertEquals(lama.tenagaKerja, rencana.batch.tenagaKerja)
        assertEquals(lama.bopItem, rencana.batch.bopItem)
        assertEquals("-2", rencana.perubahanStok.getValue(1).stripTrailingZeros().toPlainString())
    }

    @Test
    fun hakAksesDiperiksa() {
        terlarang { susun(isian(), pelaku = manajer) }
        terlarang { susun(isian(), pelaku = operator, lama = lengkap()) }
    }

    @Test
    fun isianTidakValidDitolak() {
        ditolak("jumlah_reject") { susun(isian(reject = 100)) }
        // The reject rule holds for a Draft too.
        ditolak("jumlah_reject") { susun(isian(reject = 100, tenagaKerja = emptyList(), modeBop = null)) }
        ditolak("bahan") { susun(isian().copy(bahan = emptyList())) }
        ditolak("qty") { susun(isian(qty = "0")) }
        ditolak("qty") { susun(isian(qty = "1.0001")) }
        ditolak("harga_satuan") { susun(isian(harga = "-1")) }
        ditolak("jam") { susun(isian(tenagaKerja = listOf(BarisKerja("a", d("0"), d("1"))))) }
        ditolak("keterangan") { susun(isian(tenagaKerja = listOf(BarisKerja(" ", d("1"), d("1"))))) }
        ditolak("bop_persentase") { susun(isian(modeBop = ModeBop.PERSENTASE_BTKL)) }
        ditolak("tanggal") { susun(isian().copy(tanggal = "2026-02-30")) }
        ditolak("bahan") { susun(isian(), bahan = emptyMap()) }
    }

    @Test
    fun masterNonaktifTidakBisaDipilihTetapiBarisLamaBoleh() {
        val nonaktif = mapOf(1L to tepung.copy(aktif = false))

        ditolak("bahan") { susun(isian(), bahan = nonaktif) }
        ditolak("produk") { susun(isian(), produk = roti.copy(aktif = false)) }
        susun(isian(), lama = lengkap(), bahan = nonaktif, produk = roti.copy(aktif = false))
    }

    @Test
    fun hapusMengembalikanStokDanDicatat() {
        val rencana = AturanBatch.hapus(keuangan, lengkap())

        assertEquals("10", rencana.perubahanStok.getValue(1).stripTrailingZeros().toPlainString())
        assertEquals("hapus_batch", rencana.log.single().aksi)
        terlarang { AturanBatch.hapus(operator, lengkap().copy(dibuatOleh = 2)) }
        terlarang { AturanBatch.hapus(keuangan, draft()) }
        AturanBatch.hapus(operator, draft())
    }

    @Test
    fun markupBatchDiaturManajer() {
        val rencana = AturanBatch.aturMarkup(manajer, lengkap(), d("40"))

        sama("40.00", rencana.batch.markupPersen!!)
        assertEquals(4L, rencana.batch.diubahOleh)
        assertEquals("ubah_markup_batch", rencana.log.single().aksi)
        assertTrue(rencana.perubahanStok.isEmpty())
        terlarang { AturanBatch.aturMarkup(keuangan, lengkap(), d("40")) }
        terlarang { AturanBatch.aturMarkup(manajer, draft(), d("40")) }
        ditolak("markup_persen") { AturanBatch.aturMarkup(manajer, lengkap(), d("-1")) }
    }
}
