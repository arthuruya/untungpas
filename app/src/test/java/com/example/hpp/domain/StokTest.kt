package com.example.hpp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StokTest {
    private fun baris(id: Long, qty: String) = BarisBahan(id, d(qty), d("1000"))

    private fun teks(perubahan: Map<Long, java.math.BigDecimal>) =
        perubahan.mapValues { it.value.stripTrailingZeros().toPlainString() }

    @Test
    fun batchBaruMengurangiStokDanBarisGandaDijumlah() {
        val perubahan = Stok.perubahan(lama = emptyList(), baru = listOf(baris(1, "2.5"), baris(1, "0.5"), baris(2, "1")))

        assertEquals(mapOf(1L to "-3", 2L to "-1"), teks(perubahan))
    }

    @Test
    fun editHanyaMenyesuaikanSelisih() {
        val perubahan = Stok.perubahan(
            lama = listOf(baris(1, "10"), baris(2, "3"), baris(3, "1")),
            baru = listOf(baris(1, "12"), baris(2, "3.000"), baris(4, "2")),
        )

        // bahan 2 is unchanged, so it is left out; bahan 3 comes back.
        assertEquals(mapOf(1L to "-2", 3L to "1", 4L to "-2"), teks(perubahan))
    }

    @Test
    fun hapusMengembalikanSemua() {
        assertEquals(mapOf(1L to "10"), teks(Stok.perubahan(lama = listOf(baris(1, "10")), baru = emptyList())))
    }

    @Test
    fun menipisPadaAtauDiBawahMinimum() {
        assertTrue(Stok.menipis(d("2"), d("2.000")))
        assertTrue(Stok.menipis(d("-1"), d("0")))
        assertFalse(Stok.menipis(d("2.001"), d("2")))
    }

    @Test
    fun tambahStok() {
        assertEquals("4.5", Stok.tambah(Pelaku(1, Peran.OPERATOR), d("-0.5"), d("5")).stripTrailingZeros().toPlainString())
        ditolak("jumlah") { Stok.tambah(Pelaku(1, Peran.KEUANGAN), d("1"), d("0")) }
        ditolak("jumlah") { Stok.tambah(Pelaku(1, Peran.KEUANGAN), d("1"), d("0.0001")) }
        terlarang { Stok.tambah(Pelaku(1, Peran.MANAJER), d("1"), d("1")) }
    }
}
