package com.example.hpp

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.hpp.data.BasisData
import com.example.hpp.data.Sesi
import com.example.hpp.data.keDomain
import com.example.hpp.data.keMaster
import com.example.hpp.domain.AksesDitolak
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.BarisBop
import com.example.hpp.domain.BarisKerja
import com.example.hpp.domain.IsianBahan
import com.example.hpp.domain.IsianBatch
import com.example.hpp.domain.ModeBop
import com.example.hpp.domain.StatusBatch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The data layer on a real database: transactions, stok and permissions. */
@RunWith(AndroidJUnit4::class)
class RepoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val namaDb = "uji-repo.db"
    private val namaSesi = "uji-sesi"
    private lateinit var w: Wadah

    private val tepung = 1L
    private val coklat = 2L

    @Before
    fun buka() {
        context.deleteDatabase(namaDb)
        context.deleteSharedPreferences(namaSesi)
        val db = BasisData.buka(context, namaDb)
        w = Wadah(context, db, Sesi(context, db, namaSesi))
    }

    @After
    fun tutup() {
        w.db.close()
        context.deleteDatabase(namaDb)
        context.deleteSharedPreferences(namaSesi)
    }

    private suspend fun sebagai(username: String) = w.akun.masuk(username, "contoh123")

    private suspend fun stok(id: Long) = w.db.bahan().ambil(id)!!.stok

    private fun isian(qty: String = "2", lengkap: Boolean = false) = IsianBatch(
        produkId = 1,
        tanggal = "2026-11-28",
        jumlahDiproduksi = 10,
        bahan = listOf(IsianBahan(tepung, qty.toBigDecimal())),
        tenagaKerja = if (lengkap) listOf(BarisKerja("Kerja", "1".toBigDecimal(), "10000".toBigDecimal())) else emptyList(),
        modeBop = if (lengkap) ModeBop.LANGSUNG else null,
        bopItem = if (lengkap) listOf(BarisBop("Gas", "5000".toBigDecimal())) else emptyList(),
    )

    private inline fun <reified T : Throwable> gagal(kerja: () -> Unit) {
        val galat = runCatching(kerja).exceptionOrNull()
        assertTrue("diharapkan ${T::class.simpleName}, dapat $galat", galat is T)
    }

    @Test
    fun stokMengikutiSimpanEditDanHapus() = runBlocking {
        sebagai("operator")
        val awal = stok(tepung)

        val id = w.batch.simpan(null, isian("2"))
        assertEquals(awal - 2000, stok(tepung))

        w.batch.simpan(id, isian("5"))
        assertEquals(awal - 5000, stok(tepung))

        w.batch.hapus(id)
        assertEquals(awal, stok(tepung))
        assertNull(w.db.batch().ambil(id))
    }

    @Test
    fun gagalDiTengahTidakMeninggalkanApaPun() = runBlocking {
        sebagai("keuangan")
        val awal = stok(tepung)
        val jumlah = w.batch.daftar().first().size
        // Make the very last write of the save fail.
        w.db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER uji_gagal BEFORE INSERT ON log_aktivitas BEGIN SELECT RAISE(ABORT, 'uji'); END",
        )

        gagal<Exception> { w.batch.simpan(null, isian("2", lengkap = true)) }

        assertEquals(awal, stok(tepung))
        assertEquals(jumlah, w.batch.daftar().first().size)
    }

    @Test
    fun hakAksesDitegakkanDiLapisanData() = runBlocking {
        sebagai("manajer")
        gagal<AksesDitolak> { w.batch.simpan(null, isian()) }
        gagal<AksesDitolak> { w.master.tambahStok(tepung, "1".toBigDecimal()) }
        gagal<AksesDitolak> { w.master.simpanProduk(null, "X", "pcs", true) }
        gagal<AksesDitolak> { w.batch.hapusResep(1) }

        sebagai("operator")
        gagal<AksesDitolak> { w.batch.ambil(2) } // made by keuangan
        gagal<AksesDitolak> { w.batch.hapus(1) } // own, but Lengkap
        gagal<AksesDitolak> { w.master.aturMarkupProduk(1, "10".toBigDecimal(), "100".toBigDecimal()) }
        assertEquals(setOf(1L, 4L), w.batch.daftar().first().map { it.batch.id }.toSet())

        val harga = w.db.bahan().ambil(coklat)!!.hargaSatuan
        w.master.simpanBahan(coklat, "Coklat", "kg", "2".toBigDecimal(), true, "99".toBigDecimal())
        assertEquals(harga, w.db.bahan().ambil(coklat)!!.hargaSatuan)

        w.akun.keluar()
        gagal<AksesDitolak> { w.batch.simpan(null, isian()) }
    }

    @Test
    fun draftDilengkapiKeuanganLaluMenjadiResep() = runBlocking {
        sebagai("operator")
        val id = w.batch.simpan(null, isian())
        assertEquals(StatusBatch.DRAFT, w.batch.ambil(id).batch.status)

        sebagai("keuangan")
        w.batch.simpan(id, isian(lengkap = true))
        val satu = w.batch.ambil(id)
        // 2 x 13.000 + 10.000 + 5.000 = 41.000 / 10 = 4.100, x 1,3 -> 5.400
        val hasil = satu.keDomain().hitung(w.db.produk().ambil(1)!!.keMaster())
        assertEquals("5400.00", hasil.hargaJual.toPlainString())

        val resep = w.batch.ambilResep(w.batch.simpanResep(id, "Uji"))!!
        assertEquals(10L, resep.resep.hasilStandar)
        assertEquals(1, resep.bahan.size)
        assertEquals(1, resep.tenagaKerja.size)
        assertEquals(1, resep.bopItem.size)
    }

    @Test
    fun masterYangDipakaiTidakBisaDihapus() = runBlocking {
        sebagai("keuangan")
        gagal<AturanDilanggar> { w.master.hapusBahan(tepung) }
        gagal<AturanDilanggar> { w.master.hapusProduk(1) }

        w.master.hapusProduk(w.master.simpanProduk(null, "Baru", "pcs", true))
    }

    @Test
    fun mulaiUsahaSayaMengosongkanDanMembuatPemilik() = runBlocking {
        w.akun.cobaDataContoh()
        sebagai("operator")
        gagal<AksesDitolak> { w.akun.mulaiUsahaSaya("A", "andi", "rahasia123") }

        sebagai("pemilik")
        val kode = w.akun.mulaiUsahaSaya("Andi", "Andi", "rahasia123")

        assertEquals(listOf("andi"), w.db.pengguna().semua().first().map { it.username })
        assertTrue(w.master.produk().first().isEmpty())
        assertTrue(w.batch.daftar().first().isEmpty())
        assertEquals(false, w.sesi.dataContoh.value)

        w.akun.keluar()
        gagal<AturanDilanggar> { w.akun.pulihkanPassword("andi", "SALAH", "passwordbaru") }
        w.akun.pulihkanPassword("andi", kode.lowercase(), "passwordbaru")
        w.akun.masuk("andi", "passwordbaru")
    }
}
