package com.example.hpp.ui

import com.example.hpp.domain.Angka
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.BarisBop
import com.example.hpp.domain.BarisKerja
import com.example.hpp.domain.BiayaBahan
import com.example.hpp.domain.BiayaTenagaKerja
import com.example.hpp.domain.DataHitung
import com.example.hpp.domain.Format
import com.example.hpp.domain.HasilHpp
import com.example.hpp.domain.HitungHpp
import com.example.hpp.domain.IsianBahan
import com.example.hpp.domain.IsianBatch
import com.example.hpp.domain.MasterProduk
import com.example.hpp.domain.ModeBop
import java.io.Serializable
import java.math.BigDecimal

/*
 * What is typed into the batch form, as text. Serializable, so that
 * rememberSaveable keeps it through rotation and process death.
 */

data class BarisBahanForm(
    val bahanId: Long = 0,
    val qty: String = "",
    /** Typed price; empty keeps [hargaAwal], or the master price. */
    val harga: String = "",
    /** The stored snapshot of an existing row. */
    val hargaAwal: String = "",
) : Serializable {
    val kosong get() = bahanId == 0L && qty.isBlank() && harga.isBlank()
}

data class BarisKerjaForm(val keterangan: String = "", val jam: String = "", val tarif: String = "") : Serializable {
    val kosong get() = keterangan.isBlank() && jam.isBlank() && tarif.isBlank()
}

data class BarisBopForm(val keterangan: String = "", val nominal: String = "") : Serializable {
    val kosong get() = keterangan.isBlank() && nominal.isBlank()
}

data class FormBatch(
    val produkId: Long = 0,
    val resepId: Long? = null,
    val tanggal: String,
    val diproduksi: String = "",
    val reject: String = "0",
    val bahan: List<BarisBahanForm> = listOf(BarisBahanForm()),
    val kerja: List<BarisKerjaForm> = emptyList(),
    val modeBop: ModeBop? = null,
    val persen: String = "",
    val bop: List<BarisBopForm> = emptyList(),
    /** The "ada bahan berubah?" answer. */
    val perbaruiMaster: Boolean = false,
    /** A notice for the user, such as a Nonaktif bahan left out of a Resep. */
    val catatan: String = "",
) : Serializable

/** The checked input, or null with a message per field. */
fun FormBatch.periksa(): Pair<IsianBatch?, Map<String, String>> {
    val galat = linkedMapOf<String, String>()

    fun angka(teks: String, jenis: Angka, kunci: String, lebihDariNol: Boolean = false): BigDecimal {
        val nilai = Format.baca(teks)
        if (nilai == null) {
            galat[kunci] = if (teks.isBlank()) "Wajib diisi." else "Isi dengan angka."
            return BigDecimal.ZERO
        }
        try {
            jenis.periksa(nilai, kunci, lebihDariNol)
        } catch (e: AturanDilanggar) {
            galat[kunci] = e.message.orEmpty()
        }
        return nilai
    }

    fun teks(isi: String, kunci: String): String {
        if (isi.isBlank()) galat[kunci] = "Wajib diisi."
        return isi.trim()
    }

    if (produkId == 0L) galat["produk"] = "Pilih produk."
    val jumlah = diproduksi.trim().toLongOrNull()?.takeIf { it in 1..MAKS_UNIT }
    if (jumlah == null) galat["diproduksi"] = "Isi angka bulat, paling sedikit 1."
    val gagal = if (reject.isBlank()) 0 else reject.trim().toLongOrNull()?.takeIf { it >= 0 }
    if (gagal == null) {
        galat["reject"] = "Isi angka bulat, 0 atau lebih."
    } else if (jumlah != null && gagal >= jumlah) {
        galat["reject"] = "Reject harus kurang dari jumlah diproduksi."
    }

    val barisBahan = bahan.withIndex().filterNot { it.value.kosong }.map { (i, baris) ->
        if (baris.bahanId == 0L) galat["bahan.$i.id"] = "Pilih bahan."
        IsianBahan(
            bahanBakuId = baris.bahanId,
            qty = angka(baris.qty, Angka.QTY, "bahan.$i.qty", lebihDariNol = true),
            hargaSatuan = baris.harga.takeIf { it.isNotBlank() }?.let { angka(it, Angka.UANG, "bahan.$i.harga") },
            perbaruiMaster = perbaruiMaster,
        )
    }
    if (barisBahan.isEmpty()) galat["bahan"] = "Isi paling sedikit satu bahan baku."

    val barisKerja = kerja.withIndex().filterNot { it.value.kosong }.map { (i, baris) ->
        BarisKerja(
            keterangan = teks(baris.keterangan, "kerja.$i.keterangan"),
            jam = angka(baris.jam, Angka.JAM, "kerja.$i.jam", lebihDariNol = true),
            tarifPerJam = angka(baris.tarif, Angka.UANG, "kerja.$i.tarif"),
        )
    }

    val nilaiPersen = if (modeBop == ModeBop.PERSENTASE_BTKL) angka(persen, Angka.PERSEN, "persen") else null
    val barisBop = if (modeBop != ModeBop.LANGSUNG) {
        emptyList()
    } else {
        bop.withIndex().filterNot { it.value.kosong }.map { (i, baris) ->
            BarisBop(
                keterangan = teks(baris.keterangan, "bop.$i.keterangan"),
                nominal = angka(baris.nominal, Angka.UANG, "bop.$i.nominal"),
            )
        }
    }

    if (galat.isNotEmpty()) return null to galat

    return IsianBatch(
        produkId = produkId,
        resepId = resepId,
        tanggal = tanggal,
        jumlahDiproduksi = jumlah!!,
        jumlahReject = gagal!!,
        bahan = barisBahan,
        tenagaKerja = barisKerja,
        modeBop = modeBop,
        bopPersentase = nilaiPersen,
        bopItem = barisBop,
    ) to galat
}

private const val MAKS_UNIT = 1_000_000_000L

/** [jumlahLengkap] is false while per-unit figures cannot be shown yet. */
data class Pratinjau(val hasil: HasilHpp, val jumlahLengkap: Boolean)

/**
 * Live totals from whatever is filled in so far. [hargaMaster] gives a bahan's current price.
 * [markup] is the batch's own markup, when it has one.
 */
fun FormBatch.pratinjau(
    produk: MasterProduk?,
    hargaMaster: (Long) -> BigDecimal?,
    markup: BigDecimal? = null,
): Pratinjau? {
    fun positif(teks: String) = Format.baca(teks)?.takeIf { it.signum() >= 0 && it.precision() <= 20 }

    val jumlah = diproduksi.trim().toLongOrNull()?.takeIf { it in 1..MAKS_UNIT }
    val gagal = if (reject.isBlank()) 0 else reject.trim().toLongOrNull()
    val jumlahLengkap = jumlah != null && gagal != null && gagal >= 0 && gagal < jumlah

    val data = DataHitung(
        bahan = bahan.mapNotNull { baris ->
            val qty = positif(baris.qty) ?: return@mapNotNull null
            val harga = positif(baris.harga) ?: positif(baris.hargaAwal) ?: hargaMaster(baris.bahanId)
            harga?.let { BiayaBahan(qty, it) }
        },
        tenagaKerja = kerja.mapNotNull {
            val jam = positif(it.jam) ?: return@mapNotNull null
            val tarif = positif(it.tarif) ?: return@mapNotNull null
            BiayaTenagaKerja(jam, tarif)
        },
        modeBop = modeBop.takeUnless { it == ModeBop.PERSENTASE_BTKL && positif(persen) == null },
        bopPersentase = positif(persen),
        bopItem = bop.mapNotNull { positif(it.nominal) },
        jumlahDiproduksi = if (jumlahLengkap) jumlah else 1,
        jumlahReject = if (jumlahLengkap) gagal else 0,
        markupPersen = markup ?: produk?.markupDefault ?: BigDecimal.ZERO,
        kelipatanPembulatan = produk?.kelipatanPembulatan ?: BigDecimal.ONE,
    )
    return Pratinjau(HitungHpp.hitung(data), jumlahLengkap && produk != null)
}
