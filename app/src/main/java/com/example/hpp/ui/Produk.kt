package com.example.hpp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.example.hpp.data.persen
import com.example.hpp.data.uang
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.Format

const val PENJELASAN_MARKUP =
    "Markup: persen keuntungan yang ditambahkan di atas HPP per unit. Contoh HPP Rp1.000, markup 30% = Rp1.300."

@Composable
fun DaftarProduk(k: Konteks) {
    val daftar = pantau { k.w.master.produk() }
    val kelola = k.boleh(Aksi.KELOLA_PRODUK_BAHAN)

    Layar(
        "Produk",
        kembali = k.kembali,
        aksiUtama = if (kelola) "Tambah produk" else null,
        padaAksiUtama = { k.buka("produk-form/0") },
    ) {
        Penjelasan(PENJELASAN_MARKUP)
        if (daftar?.isEmpty() == true) Kosong("Belum ada produk. Tambahkan barang yang Anda buat.")
        daftar.orEmpty().forEach { produk ->
            Kartu(klik = if (kelola) ({ k.buka("produk-form/${produk.id}") }) else null) {
                Text(produk.nama, style = MaterialTheme.typography.titleMedium)
                Angkanya("Markup default", "${Format.angka(produk.markupDefault.persen())}%")
                Angkanya("Harga dibulatkan ke atas", Format.rupiah(produk.kelipatanPembulatan.uang()))
                if (!produk.aktif) Penjelasan("Nonaktif")
                if (k.boleh(Aksi.ATUR_MARKUP)) {
                    TextButton(onClick = { k.buka("markup/${produk.id}") }) { Text("Atur markup dan pembulatan") }
                }
            }
        }
    }
}

@Composable
fun IsiProduk(k: Konteks, id: Long) {
    var nama by rememberSaveable { mutableStateOf("") }
    var satuan by rememberSaveable { mutableStateOf("pcs") }
    var aktif by rememberSaveable { mutableStateOf(true) }
    var dimuat by rememberSaveable { mutableStateOf(false) }
    var hapus by rememberSaveable { mutableStateOf(false) }
    val pelaksana = ingatPelaksana()

    LaunchedEffect(Unit) {
        if (!dimuat && id != 0L) {
            k.w.db.produk().ambil(id)?.let {
                nama = it.nama
                satuan = it.satuan
                aktif = it.aktif
            }
        }
        dimuat = true
    }

    Layar(
        if (id == 0L) "Produk baru" else "Ubah produk",
        kembali = k.kembali,
        aksiUtama = "Simpan",
        pelaksana = pelaksana,
        padaAksiUtama = {
            pelaksana.jalankan {
                k.w.master.simpanProduk(id.takeIf { it != 0L }, nama, satuan, aktif)
                k.kembali()
            }
        },
    ) {
        Bidang("Nama produk", nama, { nama = it }, galat = pelaksana.galat["nama"])
        Bidang("Satuan", satuan, { satuan = it }, galat = pelaksana.galat["satuan"], bantuan = "Misalnya pcs, kotak, toples")
        if (id == 0L) {
            Penjelasan("Produk baru memakai markup 30% dan pembulatan Rp100. Manajer atau Pemilik dapat mengubahnya.")
        } else {
            Sakelar("Aktif (muncul di pilihan)", aktif) { aktif = it }
            TombolHapus("Hapus produk") { hapus = true }
        }
    }
    if (hapus) {
        Konfirmasi("Hapus produk?", "$nama akan dihapus.", "Hapus", batal = { hapus = false }) {
            hapus = false
            pelaksana.jalankan {
                k.w.master.hapusProduk(id)
                k.kembali()
            }
        }
    }
}

@Composable
fun IsiMarkupProduk(k: Konteks, id: Long) {
    var nama by rememberSaveable { mutableStateOf("") }
    var markup by rememberSaveable { mutableStateOf("") }
    var kelipatan by rememberSaveable { mutableStateOf("") }
    var dimuat by rememberSaveable { mutableStateOf(false) }
    val pelaksana = ingatPelaksana()

    LaunchedEffect(Unit) {
        if (!dimuat) {
            k.w.db.produk().ambil(id)?.let {
                nama = it.nama
                markup = Format.isian(it.markupDefault.persen())
                kelipatan = Format.isian(it.kelipatanPembulatan.uang())
                dimuat = true
            }
        }
    }

    Layar(
        "Markup $nama",
        kembali = k.kembali,
        aksiUtama = "Simpan",
        pelaksana = pelaksana,
        padaAksiUtama = {
            pelaksana.jalankan {
                k.w.master.aturMarkupProduk(
                    id,
                    Format.baca(markup) ?: throw AturanDilanggar("markup_persen", "Isi dengan angka."),
                    Format.baca(kelipatan) ?: throw AturanDilanggar("kelipatan_pembulatan", "Isi dengan angka."),
                )
                k.kembali()
            }
        },
    ) {
        Bidang(
            "Markup default (%)", markup, { markup = it },
            galat = pelaksana.galat["markup_persen"], papanKetik = KeyboardType.Decimal,
        )
        Penjelasan(PENJELASAN_MARKUP)
        BidangUang(
            "Kelipatan pembulatan (Rp)", kelipatan, { kelipatan = it },
            galat = pelaksana.galat["kelipatan_pembulatan"],
        )
        Penjelasan("Harga jual selalu dibulatkan ke atas ke kelipatan ini.")
        Penjelasan(
            "Markup default dipakai batch yang menjadi Lengkap setelah ini. " +
                "Kelipatan pembulatan juga mengubah harga jual batch lama.",
        )
    }
}
