package com.example.hpp.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.example.hpp.data.Resep
import com.example.hpp.domain.Aksi

@Composable
fun DaftarResep(k: Konteks) {
    val daftar = pantau { k.w.batch.daftarResep() }
    val produk = pantau { k.w.master.produk() }.orEmpty()
    var ubah by rememberSaveable { mutableLongStateOf(0) }
    var hapus by rememberSaveable { mutableLongStateOf(0) }
    val pelaksana = ingatPelaksana()

    Layar("Resep", kembali = k.kembali, pelaksana = pelaksana) {
        Penjelasan("Resep: contoh batch yang disimpan supaya batch berikutnya terisi otomatis.")
        if (daftar?.isEmpty() == true) {
            Kosong("Belum ada resep. Buka sebuah batch, lalu pilih Simpan sebagai resep.")
        }
        daftar.orEmpty().forEach { satu ->
            val induk = produk.firstOrNull { it.id == satu.resep.produkId }
            Kartu {
                Text(satu.resep.nama, style = MaterialTheme.typography.titleMedium)
                Penjelasan("${induk?.nama.orEmpty()} · hasil ${satu.resep.hasilStandar} ${induk?.satuan.orEmpty()}")
                if (k.boleh(Aksi.CATAT_BATCH) && induk?.aktif == true) {
                    TombolLain("Pakai untuk batch baru") { k.buka("batch-form/0/${satu.resep.id}") }
                }
                if (k.boleh(Aksi.KELOLA_RESEP)) {
                    TextButton(onClick = { ubah = satu.resep.id }) { Text("Ubah nama dan hasil") }
                    TombolHapus("Hapus resep") { hapus = satu.resep.id }
                }
            }
        }
    }
    daftar?.firstOrNull { it.resep.id == ubah }?.let { DialogUbahResep(k, it.resep) { ubah = 0 } }
    daftar?.firstOrNull { it.resep.id == hapus }?.let { satu ->
        Konfirmasi(
            "Hapus resep?",
            "${satu.resep.nama} dihapus. Batch yang sudah dibuat tidak berubah.",
            "Hapus",
            batal = { hapus = 0 },
        ) {
            hapus = 0
            pelaksana.jalankan { k.w.batch.hapusResep(satu.resep.id) }
        }
    }
}

@Composable
private fun DialogUbahResep(k: Konteks, resep: Resep, tutup: () -> Unit) {
    var nama by rememberSaveable { mutableStateOf(resep.nama) }
    var hasil by rememberSaveable { mutableStateOf(resep.hasilStandar.toString()) }
    val pelaksana = ingatPelaksana()
    AlertDialog(
        onDismissRequest = tutup,
        title = { Text("Ubah resep") },
        text = {
            androidx.compose.foundation.layout.Column {
                Bidang("Nama resep", nama, { nama = it }, galat = pelaksana.galat["nama"])
                Bidang(
                    "Hasil standar", hasil, { hasil = it },
                    galat = pelaksana.galat["hasil_standar"], papanKetik = KeyboardType.Number,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !pelaksana.sibuk,
                onClick = {
                    pelaksana.jalankan {
                        k.w.batch.ubahResep(resep.id, nama, hasil.trim().toLongOrNull() ?: 0)
                        tutup()
                    }
                },
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = tutup) { Text("Batal") } },
    )
}
