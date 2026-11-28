package com.example.hpp.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.example.hpp.data.keDomain
import com.example.hpp.data.keMaster
import com.example.hpp.data.qty
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.Format
import com.example.hpp.domain.Izin
import com.example.hpp.domain.ModeBop
import com.example.hpp.domain.Peran
import com.example.hpp.domain.StatusBatch

const val PENJELASAN_BBB = "BBB (Biaya Bahan Baku): jumlah bahan yang dipakai dikali harganya."
const val PENJELASAN_BTKL =
    "BTKL (Biaya Tenaga Kerja Langsung): upah pekerja yang membuat produk, jam kerja dikali tarif per jam. " +
        "Upah harian atau borongan: isi 1 jam dengan tarif sebesar upahnya."
const val PENJELASAN_BOP =
    "BOP (Biaya Overhead Pabrik): biaya produksi lain, misalnya gas, listrik, kemasan, penyusutan alat."

@Composable
fun DaftarBatch(k: Konteks) {
    val daftar = pantau { k.w.batch.daftar() }
    val produk = pantau { k.w.master.produk() }.orEmpty()
    val catat = k.boleh(Aksi.CATAT_BATCH)

    Layar(
        "Produksi",
        aksiUtama = if (catat) "Catat batch baru" else null,
        padaAksiUtama = { k.buka("batch-form/0/0") },
    ) {
        Penjelasan("Batch: satu kali proses produksi satu produk.")
        if (daftar?.isEmpty() == true) {
            Kosong(
                if (catat) "Belum ada batch. Pastikan produk dan bahan baku sudah ada, lalu catat batch pertama."
                else "Belum ada batch produksi.",
                if (catat) "Buka daftar produk" else null,
            ) { k.buka("produk") }
        }
        daftar.orEmpty().forEach { satu ->
            val induk = produk.firstOrNull { it.id == satu.batch.produkId } ?: return@forEach
            Kartu(klik = { k.buka("batch/${satu.batch.id}") }) {
                Text("#${satu.batch.id} ${induk.nama}", style = MaterialTheme.typography.titleMedium)
                Penjelasan(
                    "${Format.tanggal(satu.batch.tanggal)} · ${satu.batch.jumlahDiproduksi} ${induk.satuan}" +
                        " · ${satu.batch.status.label}",
                )
                if (satu.batch.status == StatusBatch.LENGKAP) {
                    val hasil = satu.keDomain().hitung(induk.keMaster())
                    Angkanya("HPP per ${induk.satuan}", Format.rupiah(hasil.hppPerUnit))
                    Angkanya("Harga jual", Format.rupiah(hasil.hargaJual), tebal = true)
                }
            }
        }
    }
}

@Composable
fun DetailBatch(k: Konteks, id: Long) {
    val satu = pantau(id) { k.w.batch.pantau(id) }
    val produk = pantau { k.w.master.produk() }.orEmpty()
    val bahan = pantau { k.w.master.bahan() }.orEmpty()
    var hapus by rememberSaveable { mutableStateOf(false) }
    var simpanResep by rememberSaveable { mutableStateOf(false) }
    var aturMarkup by rememberSaveable { mutableStateOf(false) }
    val pelaksana = ingatPelaksana()

    val induk = produk.firstOrNull { it.id == satu?.batch?.produkId }
    if (satu == null || induk == null) {
        Layar("Batch", kembali = k.kembali) {}
        return
    }
    val batch = satu.keDomain()
    val lengkap = batch.status == StatusBatch.LENGKAP
    val bolehUbah = Izin.bolehUbahBatch(k.pelaku, batch.dibuatOleh)
    val bolehMarkup = Izin.bolehAturMarkupBatch(k.pelaku, batch.status)
    val bolehResep = k.boleh(Aksi.KELOLA_RESEP) &&
        (k.akun.peran != Peran.OPERATOR || batch.dibuatOleh == k.akun.id)
    val aksiUtama = when {
        bolehUbah && !lengkap && k.boleh(Aksi.ISI_BTKL_BOP) -> "Lengkapi biaya"
        bolehUbah -> "Ubah batch"
        bolehMarkup -> "Ubah markup batch ini"
        else -> null
    }
    val hasil = if (lengkap) batch.hitung(induk.keMaster()) else null
    fun nama(bahanId: Long) = bahan.firstOrNull { it.id == bahanId }

    Layar(
        "Batch #$id",
        kembali = k.kembali,
        aksiUtama = aksiUtama,
        pelaksana = pelaksana,
        padaAksiUtama = { if (bolehUbah) k.buka("batch-form/$id/0") else aturMarkup = true },
    ) {
        Text(induk.nama, style = MaterialTheme.typography.titleLarge)
        Penjelasan(
            "${Format.tanggal(batch.tanggal)} · ${batch.status.label} · " +
                "${batch.jumlahDiproduksi} ${induk.satuan}, reject ${batch.jumlahReject}",
        )

        if (hasil != null) {
            Kartu {
                Angkanya("HPP per ${induk.satuan}", Format.rupiah(hasil.hppPerUnit))
                Angkanya("Harga jual (markup ${Format.angka(hasil.markupPersen)}%)", Format.rupiah(hasil.hargaJual), tebal = true)
                Angkanya("Laba per ${induk.satuan}", Format.rupiah(hasil.labaPerUnit))
                Angkanya("Total HPP", Format.rupiah(hasil.totalHpp))
                Angkanya("Unit layak jual", Format.angka(hasil.unitLayakJual.toBigDecimal()))
            }
            Penjelasan(PENJELASAN_MARKUP)
        } else {
            Penjelasan("Masih Draft: HPP dihitung setelah Bagian keuangan mengisi BTKL dan BOP.")
        }

        Judul("Bahan baku dipakai", PENJELASAN_BBB)
        Kartu {
            batch.bahan.forEach {
                val master = nama(it.bahanBakuId)
                Angkanya(
                    "${master?.nama.orEmpty()}\n${Format.angka(it.qty)} ${master?.satuan.orEmpty()} × ${Format.rupiah(it.hargaSatuan)}",
                    Format.rupiah(it.qty * it.hargaSatuan),
                )
            }
            hasil?.let { Angkanya("Total BBB", Format.rupiah(it.bbb), tebal = true) }
        }
        batch.bahan.mapNotNull { nama(it.bahanBakuId) }.distinct().filter { it.stok < 0 }.forEach {
            Peringatan("stok ${it.nama} minus (${Format.angka(it.stok.qty())} ${it.satuan}). Catat lewat Tambah stok.")
        }

        if (batch.tenagaKerja.isNotEmpty()) {
            Judul("Tenaga kerja", PENJELASAN_BTKL)
            Kartu {
                batch.tenagaKerja.forEach {
                    Angkanya(
                        "${it.keterangan}\n${Format.angka(it.jam)} jam × ${Format.rupiah(it.tarifPerJam)}",
                        Format.rupiah(it.jam * it.tarifPerJam),
                    )
                }
                hasil?.let { Angkanya("Total BTKL", Format.rupiah(it.btkl), tebal = true) }
            }
        }

        if (batch.modeBop != null) {
            Judul("Overhead", PENJELASAN_BOP)
            Kartu {
                if (batch.modeBop == ModeBop.PERSENTASE_BTKL) {
                    Text("${Format.angka(batch.bopPersentase!!)}% dari BTKL")
                }
                batch.bopItem.forEach { Angkanya(it.keterangan, Format.rupiah(it.nominal)) }
                hasil?.let { Angkanya("Total BOP", Format.rupiah(it.bop), tebal = true) }
            }
        }

        if (bolehMarkup && bolehUbah) TombolLain("Ubah markup batch ini") { aturMarkup = true }
        if (bolehResep) TombolLain("Simpan sebagai resep") { simpanResep = true }
        if (Izin.bolehHapusBatch(k.pelaku, batch.status, batch.dibuatOleh)) TombolHapus("Hapus batch") { hapus = true }
    }

    if (hapus) {
        Konfirmasi(
            "Hapus batch #$id?",
            "Batch dihapus dan bahan yang dipakai dikembalikan ke stok.",
            "Hapus",
            batal = { hapus = false },
        ) {
            hapus = false
            pelaksana.jalankan {
                k.w.batch.hapus(id)
                k.kembali()
            }
        }
    }
    if (simpanResep) {
        DialogSatuIsian("Simpan sebagai resep", "Nama resep", tutup = { simpanResep = false }) {
            k.w.batch.simpanResep(id, it)
            pelaksana.pesan = "Resep tersimpan."
        }
    }
    if (aturMarkup) {
        DialogSatuIsian(
            "Markup batch #$id",
            "Markup (%)",
            awal = batch.markupPersen?.let(Format::isian).orEmpty(),
            papanKetik = KeyboardType.Decimal,
            tutup = { aturMarkup = false },
        ) {
            k.w.batch.aturMarkup(id, Format.baca(it) ?: throw AturanDilanggar("markup_persen", "Isi dengan angka."))
        }
    }
}

/** A dialog with one field; closes only when [simpan] succeeds. */
@Composable
fun DialogSatuIsian(
    judul: String,
    label: String,
    tutup: () -> Unit,
    awal: String = "",
    papanKetik: KeyboardType = KeyboardType.Text,
    simpan: suspend (String) -> Unit,
) {
    var isi by rememberSaveable { mutableStateOf(awal) }
    val pelaksana = ingatPelaksana()
    AlertDialog(
        onDismissRequest = tutup,
        title = { Text(judul) },
        text = { Bidang(label, isi, { isi = it }, galat = pelaksana.pesan, papanKetik = papanKetik) },
        confirmButton = {
            TextButton(
                enabled = !pelaksana.sibuk,
                onClick = {
                    pelaksana.jalankan {
                        simpan(isi)
                        tutup()
                    }
                },
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = tutup) { Text("Batal") } },
    )
}
