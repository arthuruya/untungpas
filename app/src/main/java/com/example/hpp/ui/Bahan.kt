package com.example.hpp.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.example.hpp.data.BahanBaku
import com.example.hpp.data.qty
import com.example.hpp.data.uang
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.Format
import com.example.hpp.domain.Stok

private fun angkaWajib(teks: String, kolom: String) =
    Format.baca(teks) ?: throw AturanDilanggar(kolom, "Isi dengan angka.")

@Composable
fun DaftarBahan(k: Konteks) {
    val daftar = pantau { k.w.master.bahan() }
    var tambahKe by rememberSaveable { mutableLongStateOf(0) }
    val kelola = k.boleh(Aksi.KELOLA_PRODUK_BAHAN)

    Layar(
        "Bahan baku",
        aksiUtama = if (kelola) "Tambah bahan baku" else null,
        padaAksiUtama = { k.buka("bahan-form/0") },
    ) {
        if (daftar?.isEmpty() == true) {
            Kosong("Belum ada bahan baku. Tambahkan bahan yang Anda pakai untuk membuat produk.")
        }
        daftar.orEmpty().forEach { bahan ->
            Kartu(klik = if (kelola) ({ k.buka("bahan-form/${bahan.id}") }) else null) {
                Text(bahan.nama, style = MaterialTheme.typography.titleMedium)
                Angkanya("Stok", "${Format.angka(bahan.stok.qty())} ${bahan.satuan}")
                Angkanya("Harga per ${bahan.satuan}", Format.rupiah(bahan.hargaSatuan.uang()))
                if (!bahan.aktif) {
                    Penjelasan("Nonaktif")
                } else if (Stok.menipis(bahan.stok.qty(), bahan.stokMinimum.qty())) {
                    Peringatan(if (bahan.stok < 0) "stok minus" else "stok menipis")
                }
                if (bahan.aktif && k.boleh(Aksi.TAMBAH_STOK)) {
                    TextButton(onClick = { tambahKe = bahan.id }) { Text("Tambah stok") }
                }
            }
        }
    }
    daftar?.firstOrNull { it.id == tambahKe }?.let { DialogTambahStok(k, it) { tambahKe = 0 } }
}

@Composable
private fun DialogTambahStok(k: Konteks, bahan: BahanBaku, tutup: () -> Unit) {
    var jumlah by rememberSaveable { mutableStateOf("") }
    val pelaksana = ingatPelaksana()
    AlertDialog(
        onDismissRequest = tutup,
        title = { Text("Tambah stok ${bahan.nama}") },
        text = {
            Bidang(
                "Jumlah masuk (${bahan.satuan})", jumlah, { jumlah = it },
                galat = pelaksana.galat["jumlah"] ?: pelaksana.pesan,
                papanKetik = KeyboardType.Decimal,
            )
        },
        confirmButton = {
            TextButton(
                enabled = !pelaksana.sibuk,
                onClick = {
                    pelaksana.jalankan {
                        k.w.master.tambahStok(bahan.id, angkaWajib(jumlah, "jumlah"))
                        tutup()
                    }
                },
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = tutup) { Text("Batal") } },
    )
}

@Composable
fun IsiBahan(k: Konteks, id: Long) {
    var nama by rememberSaveable { mutableStateOf("") }
    var satuan by rememberSaveable { mutableStateOf("") }
    var harga by rememberSaveable { mutableStateOf("") }
    var minimum by rememberSaveable { mutableStateOf("0") }
    var aktif by rememberSaveable { mutableStateOf(true) }
    var dimuat by rememberSaveable { mutableStateOf(false) }
    var hapus by rememberSaveable { mutableStateOf(false) }
    val pelaksana = ingatPelaksana()
    val bolehHarga = k.boleh(Aksi.UBAH_HARGA_BAHAN)

    LaunchedEffect(Unit) {
        if (!dimuat && id != 0L) {
            k.w.db.bahan().ambil(id)?.let {
                nama = it.nama
                satuan = it.satuan
                harga = Format.isian(it.hargaSatuan.uang())
                minimum = Format.isian(it.stokMinimum.qty())
                aktif = it.aktif
            }
        }
        dimuat = true
    }

    Layar(
        if (id == 0L) "Bahan baku baru" else "Ubah bahan baku",
        kembali = k.kembali,
        aksiUtama = "Simpan",
        pelaksana = pelaksana,
        padaAksiUtama = {
            pelaksana.jalankan {
                k.w.master.simpanBahan(
                    id.takeIf { it != 0L },
                    nama,
                    satuan,
                    angkaWajib(minimum, "stok_minimum"),
                    aktif,
                    if (bolehHarga) angkaWajib(harga, "harga_satuan") else null,
                )
                k.kembali()
            }
        },
    ) {
        Bidang("Nama bahan", nama, { nama = it }, galat = pelaksana.galat["nama"])
        Bidang("Satuan", satuan, { satuan = it }, galat = pelaksana.galat["satuan"], bantuan = "Misalnya kg, butir, botol")
        BidangUang(
            "Harga per satuan (Rp)", harga, { harga = it },
            galat = pelaksana.galat["harga_satuan"],
            bantuan = if (bolehHarga) null else "Harga diisi Bagian keuangan",
            aktif = bolehHarga,
        )
        Bidang(
            "Stok minimum", minimum, { minimum = it },
            galat = pelaksana.galat["stok_minimum"],
            bantuan = "Stok pada atau di bawah angka ini disebut menipis",
            papanKetik = KeyboardType.Decimal,
        )
        if (id == 0L) {
            Penjelasan("Stok awal diisi lewat tombol Tambah stok setelah bahan disimpan.")
        } else {
            Sakelar("Aktif (muncul di pilihan)", aktif) { aktif = it }
            TombolHapus("Hapus bahan") { hapus = true }
        }
    }
    if (hapus) {
        Konfirmasi("Hapus bahan?", "$nama akan dihapus.", "Hapus", batal = { hapus = false }) {
            hapus = false
            pelaksana.jalankan {
                k.w.master.hapusBahan(id)
                k.kembali()
            }
        }
    }
}
