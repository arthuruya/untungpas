package com.example.hpp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.CsvRekap
import com.example.hpp.domain.FilterRekap
import com.example.hpp.domain.Format
import com.example.hpp.domain.Rekapitulasi

@Composable
fun Laporan(k: Konteks) {
    var dari by rememberSaveable { mutableStateOf<String?>(null) }
    var sampai by rememberSaveable { mutableStateOf<String?>(null) }
    var produkId by rememberSaveable { mutableLongStateOf(0L) }
    val filter = FilterRekap(dari, sampai, produkId.takeIf { it != 0L })
    val salah = try {
        filter.periksa()
        null
    } catch (e: AturanDilanggar) {
        e.message
    }
    val produk = pantau { k.w.master.produk() }.orEmpty()
    val baris = if (salah == null) pantau(filter) { k.w.batch.rekap(filter) } else null
    val context = LocalContext.current
    val pelaksana = ingatPelaksana()

    Layar(
        "Laporan",
        aksiUtama = if (baris.isNullOrEmpty()) null else "Bagikan CSV",
        pelaksana = pelaksana,
        padaAksiUtama = {
            pelaksana.jalankan {
                bagikanCsv(context, CsvRekap.namaBerkas(filter), CsvRekap.tulis(baris.orEmpty()))
            }
        },
    ) {
        TombolLain("Log aktivitas") { k.buka("log") }
        Judul("Rekapitulasi", "Gabungan batch Lengkap per periode dan produk. Batch Draft tidak dihitung.")
        PilihTanggal("Dari tanggal", dari) { dari = it }
        PilihTanggal("Sampai tanggal", sampai) { sampai = it }
        if (salah != null) Peringatan(salah)
        Pilihan(
            "Produk",
            produk.firstOrNull { it.id == produkId }?.nama ?: "Semua produk",
            listOf(0L) + produk.map { it.id },
            { id -> produk.firstOrNull { it.id == id }?.nama ?: "Semua produk" },
            { produkId = it },
        )
        if (dari != null || sampai != null || produkId != 0L) {
            TextButton(onClick = { dari = null; sampai = null; produkId = 0L }) { Text("Hapus filter") }
        }

        if (baris == null) return@Layar
        if (baris.isEmpty()) {
            Kosong("Tidak ada batch Lengkap pada filter ini. Ubah periode atau lengkapi batch Draft.")
            return@Layar
        }
        val rekap = Rekapitulasi.susun(baris.map { it.hasil })
        Kartu {
            Angkanya("Jumlah batch", Format.angka(baris.size.toBigDecimal()))
            Angkanya("Diproduksi", Format.angka(rekap.totalDiproduksi.toBigDecimal()))
            Angkanya("Reject", Format.angka(rekap.totalReject.toBigDecimal()))
            Angkanya("Unit layak jual", Format.angka(rekap.totalUnitLayakJual.toBigDecimal()))
            Angkanya("Total BBB", Format.rupiah(rekap.totalBbb))
            Angkanya("Total BTKL", Format.rupiah(rekap.totalBtkl))
            Angkanya("Total BOP", Format.rupiah(rekap.totalBop))
            Angkanya("Total HPP", Format.rupiah(rekap.totalHpp), tebal = true)
            rekap.rataRataHppPerUnit?.let { Angkanya("Rata-rata HPP per unit", Format.rupiah(it), tebal = true) }
            Penjelasan("Rata-rata = total HPP dibagi total unit layak jual.")
        }
        baris.forEach { (batch, nama, hasil) ->
            Kartu(klik = { k.buka("batch/${batch.id}") }) {
                Text("#${batch.id} $nama", style = MaterialTheme.typography.titleMedium)
                Penjelasan("${Format.tanggal(batch.tanggal)} · ${hasil.unitLayakJual} unit layak jual")
                Angkanya("Total HPP", Format.rupiah(hasil.totalHpp))
                Angkanya("HPP per unit", Format.rupiah(hasil.hppPerUnit))
                Angkanya("Harga jual", Format.rupiah(hasil.hargaJual))
            }
        }
    }
}

private val LABEL_AKSI = mapOf(
    "buat_batch" to "Membuat batch",
    "ubah_batch" to "Mengubah batch",
    "lengkapi_batch" to "Melengkapi batch (HPP dihitung)",
    "hapus_batch" to "Menghapus batch",
    "buat_resep" to "Membuat resep",
    "ubah_resep" to "Mengubah resep",
    "hapus_resep" to "Menghapus resep",
    "buat_produk" to "Membuat produk",
    "ubah_produk" to "Mengubah produk",
    "hapus_produk" to "Menghapus produk",
    "buat_bahan" to "Membuat bahan baku",
    "ubah_bahan" to "Mengubah bahan baku",
    "hapus_bahan" to "Menghapus bahan baku",
    "tambah_stok" to "Menambah stok",
    "ubah_harga_bahan" to "Mengubah harga bahan baku",
    "ubah_markup_produk" to "Mengubah markup produk",
    "ubah_markup_batch" to "Mengubah markup batch",
    "buat_user" to "Membuat akun",
    "ubah_user" to "Mengubah akun",
    "hapus_user" to "Menghapus akun",
)

private const val HALAMAN_LOG = 50

@Composable
fun LogAktivitasLayar(k: Konteks) {
    var batas by rememberSaveable { mutableIntStateOf(HALAMAN_LOG) }
    val daftar = pantau(batas) { k.w.batch.log(batas) }

    Layar("Log aktivitas", kembali = k.kembali) {
        Penjelasan("Siapa mengubah apa dan kapan. Terbaru di atas.")
        if (daftar?.isEmpty() == true) Kosong("Belum ada aktivitas.")
        daftar.orEmpty().forEach { (log, nama) ->
            Kartu {
                val subjek = if (log.subjekJenis == "batch_produksi") " #${log.subjekId}" else ""
                Text((LABEL_AKSI[log.aksi] ?: log.aksi) + subjek, style = MaterialTheme.typography.titleMedium)
                log.keterangan?.let { Text(it) }
                Penjelasan("${nama ?: "Akun terhapus"} · ${Format.waktu(log.dibuatPada)}")
            }
        }
        if (daftar != null && daftar.size == batas) {
            TombolLain("Tampilkan lebih banyak") { batas += HALAMAN_LOG }
        }
    }
}
