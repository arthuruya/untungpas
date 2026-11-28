package com.example.hpp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.hpp.domain.Aksi

@Composable
fun Lainnya(k: Konteks) {
    var keluar by rememberSaveable { mutableStateOf(false) }
    Layar("Lainnya") {
        Kartu {
            Text(k.akun.nama, style = MaterialTheme.typography.titleMedium)
            Penjelasan(k.akun.peran.label)
        }
        if (k.boleh(Aksi.BACA_DATA)) {
            Kartu(klik = { k.buka("produk") }) { Text("Produk") }
            Kartu(klik = { k.buka("resep") }) { Text("Resep") }
        }
        if (k.boleh(Aksi.KELOLA_PENGGUNA)) {
            Kartu(klik = { k.buka("pengguna") }) { Text("Pengguna") }
        }
        Kartu(klik = { k.buka("pengaturan") }) { Text("Pengaturan") }
        TombolLain("Keluar") { keluar = true }
    }
    if (keluar) {
        Konfirmasi("Keluar?", "Anda perlu password untuk masuk lagi.", "Keluar", batal = { keluar = false }) {
            keluar = false
            k.w.akun.keluar()
        }
    }
}
