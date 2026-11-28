package com.example.hpp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows

/** Short helpers shared by the domain tests. */
fun d(nilai: String) = nilai.toBigDecimal()

fun sama(harap: String, nyata: java.math.BigDecimal) = assertEquals(harap, nyata.setScale(2).toPlainString())

fun ditolak(kolom: String, aksi: () -> Unit) =
    assertEquals(kolom, assertThrows(AturanDilanggar::class.java) { aksi() }.kolom)

fun terlarang(aksi: () -> Unit) {
    assertThrows(AksesDitolak::class.java) { aksi() }
}

fun bahan(qty: String, harga: String) = BiayaBahan(d(qty), d(harga))

fun kerja(jam: String, tarif: String) = BiayaTenagaKerja(d(jam), d(tarif))

fun hitung(
    bahan: List<BiayaBahan> = emptyList(),
    tenagaKerja: List<BiayaTenagaKerja> = emptyList(),
    modeBop: ModeBop? = ModeBop.LANGSUNG,
    bopPersentase: String? = null,
    bopItem: List<String> = emptyList(),
    diproduksi: Long = 100,
    reject: Long = 0,
    markup: String = "30",
    kelipatan: String = "100",
) = HitungHpp.hitung(
    DataHitung(
        bahan = bahan,
        tenagaKerja = tenagaKerja,
        modeBop = modeBop,
        bopPersentase = bopPersentase?.let(::d),
        bopItem = bopItem.map(::d),
        jumlahDiproduksi = diproduksi,
        jumlahReject = reject,
        markupPersen = d(markup),
        kelipatanPembulatan = d(kelipatan),
    ),
)
