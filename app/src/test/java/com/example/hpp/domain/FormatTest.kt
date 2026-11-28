package com.example.hpp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatTest {
    private fun baca(teks: String) = Format.baca(teks)?.stripTrailingZeros()?.toPlainString()

    @Test
    fun rupiahMemakaiFormatIndonesia() {
        assertEquals("Rp2.577,32", Format.rupiah(d("2577.32")))
        assertEquals("Rp3.400", Format.rupiah(d("3400.00")))
        assertEquals("Rp1.250.000,50", Format.rupiah(d("1250000.5")))
        assertEquals("-Rp500", Format.rupiah(d("-500")))
        assertEquals("1,5", Format.angka(d("1.500")))
        assertEquals("12.000", Format.angka(d("12000")))
        assertEquals("16 Nov 2026", Format.tanggal("2026-11-16"))
    }

    @Test
    fun isianKolomTanpaPemisahRibuan() {
        assertEquals("12000", Format.isian(d("12000.00")))
        assertEquals("0,25", Format.isian(d("0.250")))
    }

    @Test
    fun membacaAngkaKetikan() {
        assertEquals("15000", baca("15000"))
        assertEquals("15000", baca("15.000"))
        assertEquals("1250000.5", baca("1.250.000,50"))
        assertEquals("1.5", baca("1,5"))
        assertEquals("1.5", baca("1.5"))
        assertEquals("0.25", baca("0.250"))
        assertEquals("-2", baca(" -2 "))
        assertNull(baca(""))
        assertNull(baca("abc"))
        assertNull(baca("1,2,3"))
        assertNull(baca("1e5"))
    }

    @Test
    fun kodePemulihan() {
        val kode = KodePemulihan.buat()

        assertTrue(kode.matches(Regex("([A-Z2-9]{4}-){3}[A-Z2-9]{4}")))
        assertEquals("ABCD2345", KodePemulihan.rapikan(" abcd-23 45 "))
    }
}
