package com.example.hpp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The permission matrix of docs/KEPUTUSAN.md. Pemilik may do everything. */
class IzinTest {
    private val pemilik = Pelaku(1, Peran.PEMILIK)
    private val operator = Pelaku(2, Peran.OPERATOR)
    private val keuangan = Pelaku(3, Peran.KEUANGAN)
    private val manajer = Pelaku(4, Peran.MANAJER)

    @Test
    fun matriks() {
        val o = Peran.OPERATOR
        val k = Peran.KEUANGAN
        val m = Peran.MANAJER
        val harap = mapOf(
            Aksi.CATAT_BATCH to setOf(o, k),
            Aksi.ISI_BTKL_BOP to setOf(k),
            Aksi.UBAH_HARGA_BAHAN to setOf(k),
            Aksi.TAMBAH_STOK to setOf(o, k),
            Aksi.KELOLA_RESEP to setOf(o, k),
            Aksi.BACA_DATA to setOf(o, k, m),
            Aksi.BACA_LAPORAN to setOf(k, m),
            Aksi.ATUR_MARKUP to setOf(m),
            Aksi.KELOLA_PRODUK_BAHAN to setOf(o, k),
            Aksi.KELOLA_PENGGUNA to emptySet(),
            Aksi.BACKUP_PULIHKAN to emptySet(),
            Aksi.HAPUS_DATA_CONTOH to emptySet(),
        )
        assertEquals(Aksi.entries.toSet(), harap.keys)

        harap.forEach { (aksi, peran) ->
            Peran.entries.forEach { p ->
                assertEquals("$p $aksi", p == Peran.PEMILIK || p in peran, Izin.boleh(p, aksi))
            }
        }
    }

    @Test
    fun operatorHanyaBatchSendiri() {
        assertTrue(Izin.bolehLihatBatch(operator, dibuatOleh = 2))
        assertFalse(Izin.bolehLihatBatch(operator, dibuatOleh = 3))
        assertTrue(Izin.bolehUbahBatch(operator, dibuatOleh = 2))
        assertFalse(Izin.bolehUbahBatch(operator, dibuatOleh = 3))
        assertTrue(Izin.bolehUbahBatch(keuangan, dibuatOleh = 2))
        assertTrue(Izin.bolehLihatBatch(manajer, dibuatOleh = 2))
        assertFalse(Izin.bolehUbahBatch(manajer, dibuatOleh = 4))
    }

    @Test
    fun hapusDraftHanyaPembuatAtauPemilik() {
        assertTrue(Izin.bolehHapusBatch(operator, StatusBatch.DRAFT, dibuatOleh = 2))
        assertTrue(Izin.bolehHapusBatch(keuangan, StatusBatch.DRAFT, dibuatOleh = 3))
        assertTrue(Izin.bolehHapusBatch(pemilik, StatusBatch.DRAFT, dibuatOleh = 2))
        assertFalse(Izin.bolehHapusBatch(keuangan, StatusBatch.DRAFT, dibuatOleh = 2))
        assertFalse(Izin.bolehHapusBatch(operator, StatusBatch.DRAFT, dibuatOleh = 3))
        assertFalse(Izin.bolehHapusBatch(manajer, StatusBatch.DRAFT, dibuatOleh = 4))
    }

    @Test
    fun hapusLengkapHanyaPemilikAtauKeuangan() {
        assertTrue(Izin.bolehHapusBatch(pemilik, StatusBatch.LENGKAP, dibuatOleh = 2))
        assertTrue(Izin.bolehHapusBatch(keuangan, StatusBatch.LENGKAP, dibuatOleh = 2))
        assertFalse(Izin.bolehHapusBatch(operator, StatusBatch.LENGKAP, dibuatOleh = 2))
        assertFalse(Izin.bolehHapusBatch(manajer, StatusBatch.LENGKAP, dibuatOleh = 2))
    }

    @Test
    fun markupBatchHanyaSetelahLengkap() {
        assertTrue(Izin.bolehAturMarkupBatch(manajer, StatusBatch.LENGKAP))
        assertTrue(Izin.bolehAturMarkupBatch(pemilik, StatusBatch.LENGKAP))
        assertFalse(Izin.bolehAturMarkupBatch(manajer, StatusBatch.DRAFT))
        assertFalse(Izin.bolehAturMarkupBatch(keuangan, StatusBatch.LENGKAP))
    }

    @Test
    fun wajibMelemparBilaTidakBoleh() {
        Izin.wajib(keuangan, Aksi.ISI_BTKL_BOP)
        terlarang { Izin.wajib(operator, Aksi.ISI_BTKL_BOP) }
    }

    @Test
    fun pemilikTidakBisaMengunciDirinyaSendiri() {
        AturanPengguna.periksaUbah(pemilik, targetId = 1, peranBaru = Peran.PEMILIK, aktifBaru = true)
        ditolak("peran") { AturanPengguna.periksaUbah(pemilik, 1, Peran.OPERATOR, true) }
        ditolak("aktif") { AturanPengguna.periksaUbah(pemilik, 1, Peran.PEMILIK, false) }
        ditolak("hapus") { AturanPengguna.periksaHapus(pemilik, targetId = 1, pernahDipakai = false) }
        ditolak("hapus") { AturanPengguna.periksaHapus(pemilik, targetId = 2, pernahDipakai = true) }
        AturanPengguna.periksaHapus(pemilik, targetId = 2, pernahDipakai = false)
        terlarang { AturanPengguna.periksaUbah(keuangan, 2, Peran.OPERATOR, true) }
        terlarang { AturanPengguna.periksaHapus(manajer, 2, false) }
    }

    @Test
    fun passwordMinimalDelapanKarakter() {
        AturanPengguna.periksaPassword("contoh123")
        ditolak("password") { AturanPengguna.periksaPassword("pendek1") }
    }
}
