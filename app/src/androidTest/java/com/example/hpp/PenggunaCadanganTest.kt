package com.example.hpp

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.hpp.data.BasisData
import com.example.hpp.data.Sesi
import com.example.hpp.domain.AksesDitolak
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.FilterRekap
import com.example.hpp.domain.Peran
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Accounts, backup and restore on a real database. */
@RunWith(AndroidJUnit4::class)
class PenggunaCadanganTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val namaDb = "uji-cadangan.db"
    private val namaSesi = "uji-sesi-cadangan"
    private val salinan = File(context.cacheDir, "uji-salinan.db")
    private lateinit var w: Wadah

    @Before
    fun siapkan() {
        context.deleteDatabase(namaDb)
        context.deleteSharedPreferences(namaSesi)
        salinan.delete()
        buka()
    }

    private fun buka() {
        val db = BasisData.buka(context, namaDb)
        w = Wadah(context, db, Sesi(context, db, namaSesi))
    }

    @After
    fun tutup() {
        w.db.close()
        context.deleteDatabase(namaDb)
        context.deleteSharedPreferences(namaSesi)
        salinan.delete()
    }

    private suspend fun sebagai(username: String) = w.akun.masuk(username, "contoh123")

    private inline fun <reified T : Throwable> gagal(kerja: () -> Unit) {
        val galat = runCatching(kerja).exceptionOrNull()
        assertTrue("diharapkan ${T::class.simpleName}, dapat $galat", galat is T)
    }

    private suspend fun akun(username: String) = w.db.pengguna().denganUsername(username)

    @Test
    fun pemilikMengelolaAkun() = runBlocking {
        sebagai("pemilik")
        w.akun.simpanPengguna(0, "Dewi", "dewi", Peran.OPERATOR, true, "rahasia-123")
        val dewi = akun("dewi")!!

        gagal<AturanDilanggar> { w.akun.simpanPengguna(0, "Lain", "dewi", Peran.OPERATOR, true, "rahasia-123") }
        w.akun.simpanPengguna(dewi.id, "Dewi", "dewi", Peran.KEUANGAN, true, "")
        assertEquals(dewi.passwordHash, akun("dewi")!!.passwordHash)

        w.akun.hapusPengguna(dewi.id)
        assertNull(akun("dewi"))
        // Wrote batches, so only Nonaktif.
        gagal<AturanDilanggar> { w.akun.hapusPengguna(akun("operator")!!.id) }
    }

    @Test
    fun selainPemilikDitolak() = runBlocking {
        sebagai("keuangan")
        gagal<AksesDitolak> { w.akun.daftar().first() }
        gagal<AksesDitolak> { w.akun.simpanPengguna(0, "X", "xxx", Peran.OPERATOR, true, "rahasia-123") }
        gagal<AksesDitolak> { w.cadangan.cadangkan(Uri.fromFile(salinan)) }
        gagal<AksesDitolak> { w.cadangan.periksa(Uri.fromFile(salinan)) }
        gagal<AksesDitolak> { w.cadangan.pulihkan() }
    }

    @Test
    fun rekapDanLogSesuaiPeran() = runBlocking {
        sebagai("manajer")
        assertEquals(3, w.batch.rekap(FilterRekap()).first().size)
        assertTrue(w.batch.log(5).first().size == 5)
        sebagai("operator")
        gagal<AksesDitolak> { w.batch.rekap(FilterRekap()).first() }
        gagal<AksesDitolak> { w.batch.log(5).first() }
    }

    @Test
    fun backupLaluPulihkanMengembalikanData() = runBlocking {
        sebagai("pemilik")
        w.cadangan.cadangkan(Uri.fromFile(salinan))
        w.akun.simpanPengguna(0, "Dewi", "dewi", Peran.OPERATOR, true, "rahasia-123")

        w.cadangan.periksa(Uri.fromFile(salinan))
        assertNotNull("periksa tidak mengubah data", akun("dewi"))
        w.cadangan.pulihkan()

        buka()
        assertEquals("perlu masuk lagi", 0L, w.sesi.penggunaId.value)
        assertNull(akun("dewi"))
        assertNotNull(akun("pemilik"))
    }

    @Test
    fun berkasAsingDitolak() = runBlocking {
        sebagai("pemilik")
        salinan.writeText("bukan database")
        gagal<AturanDilanggar> { w.cadangan.periksa(Uri.fromFile(salinan)) }

        // A real backup with something added to it.
        salinan.delete()
        w.cadangan.cadangkan(Uri.fromFile(salinan))
        SQLiteDatabase.openDatabase(salinan.path, null, SQLiteDatabase.OPEN_READWRITE).use {
            it.execSQL("CREATE TRIGGER jahat AFTER INSERT ON log_aktivitas BEGIN DELETE FROM produk; END")
        }
        gagal<AturanDilanggar> { w.cadangan.periksa(Uri.fromFile(salinan)) }
        gagal<AturanDilanggar> { w.cadangan.pulihkan() }
    }
}
