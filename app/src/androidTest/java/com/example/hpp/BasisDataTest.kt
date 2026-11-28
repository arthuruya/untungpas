package com.example.hpp

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.hpp.data.BasisData
import com.example.hpp.domain.KataSandi
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Proves that assets/hpp.db (db/build.sh) is what Room expects. */
@RunWith(AndroidJUnit4::class)
class BasisDataTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val nama = "uji-hpp.db"
    private lateinit var basisData: BasisData
    private lateinit var db: SupportSQLiteDatabase

    @Before
    fun buka() {
        context.deleteDatabase(nama)
        basisData = BasisData.buka(context, nama)
        // Room validates every table of the asset against the entities here.
        db = basisData.openHelper.writableDatabase
    }

    @After
    fun tutup() {
        basisData.close()
        context.deleteDatabase(nama)
    }

    private fun SupportSQLiteDatabase.baris(sql: String): List<List<String?>> =
        query(sql).use { kursor ->
            buildList {
                while (kursor.moveToNext()) {
                    add((0 until kursor.columnCount).map { kursor.getString(it) })
                }
            }
        }

    private fun SupportSQLiteDatabase.skema() = baris(
        "SELECT type, name, sql FROM sqlite_master " +
            "WHERE type IN ('table', 'index') AND sql IS NOT NULL " +
            "AND name NOT IN ('android_metadata', 'room_master_table', 'sqlite_sequence') " +
            "ORDER BY type, name",
    )

    @Test
    fun skemaAssetSamaPersisDenganSkemaRoom() {
        val buatanRoom = Room.inMemoryDatabaseBuilder(context, BasisData::class.java).build()
        try {
            val skemaRoom = buatanRoom.openHelper.writableDatabase.skema()
            assertEquals(12, skemaRoom.count { it[0] == "table" })
            assertEquals(skemaRoom, db.skema())
        } finally {
            buatanRoom.close()
        }
    }

    @Test
    fun versiSatuDanForeignKeyAktif() {
        assertEquals(1, db.version)
        assertEquals("1", db.baris("PRAGMA foreign_keys").single().single())
        assertTrue(db.baris("PRAGMA foreign_key_check").isEmpty())
    }

    @Test
    fun dataContohTerisi() {
        fun jumlah(sql: String) = db.baris("SELECT COUNT(*) FROM $sql").single().single()!!.toInt()

        assertEquals(4, jumlah("pengguna"))
        assertEquals(2, jumlah("produk"))
        assertEquals(8, jumlah("bahan_baku"))
        assertEquals(1, jumlah("bahan_baku WHERE aktif = 1 AND stok <= stok_minimum"))
        assertEquals(1, jumlah("batch_produksi WHERE status = 'draft'"))
        assertEquals(1, jumlah("batch_produksi WHERE resep_id IS NOT NULL"))
        assertTrue(jumlah("batch_produksi WHERE jumlah_reject > 0") > 0)
        assertEquals(2, jumlah("(SELECT DISTINCT mode_bop FROM batch_produksi WHERE mode_bop IS NOT NULL)"))
    }

    @Test
    fun akunDemoMemakaiPasswordContoh123() {
        val hash = db.baris("SELECT password_hash FROM pengguna").map { it.single()!! }

        assertTrue(hash.all { KataSandi.cocok("contoh123", it) })
        assertFalse(KataSandi.cocok("contoh124", hash.first()))
        assertTrue(KataSandi.cocok("rahasia", KataSandi.buatHash("rahasia")))
    }
}
