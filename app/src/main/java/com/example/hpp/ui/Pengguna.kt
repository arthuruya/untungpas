package com.example.hpp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.example.hpp.domain.Peran

@Composable
fun DaftarPengguna(k: Konteks) {
    val daftar = pantau { k.w.akun.daftar() }

    Layar(
        "Pengguna",
        kembali = k.kembali,
        aksiUtama = "Tambah akun",
        padaAksiUtama = { k.buka("pengguna-form/0") },
    ) {
        Penjelasan("Setiap akun memakai satu peran. Peran menentukan apa yang boleh dilakukan.")
        daftar.orEmpty().forEach { akun ->
            Kartu(klik = { k.buka("pengguna-form/${akun.id}") }) {
                Text(akun.nama, style = MaterialTheme.typography.titleMedium)
                Penjelasan("${akun.username} · ${akun.peran.label}" + if (akun.aktif) "" else " · Nonaktif")
            }
        }
    }
}

@Composable
fun IsiPengguna(k: Konteks, id: Long) {
    var nama by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var peran by rememberSaveable { mutableStateOf(Peran.OPERATOR) }
    var aktif by rememberSaveable { mutableStateOf(true) }
    var password by rememberSaveable { mutableStateOf("") }
    var dimuat by rememberSaveable { mutableStateOf(false) }
    var hapus by rememberSaveable { mutableStateOf(false) }
    val pelaksana = ingatPelaksana()
    val sendiri = id == k.akun.id

    LaunchedEffect(Unit) {
        if (!dimuat && id != 0L) {
            k.w.db.pengguna().ambil(id)?.let {
                nama = it.nama
                username = it.username
                peran = it.peran
                aktif = it.aktif
            }
        }
        dimuat = true
    }

    Layar(
        if (id == 0L) "Akun baru" else "Ubah akun",
        kembali = k.kembali,
        aksiUtama = "Simpan",
        pelaksana = pelaksana,
        padaAksiUtama = {
            pelaksana.jalankan {
                k.w.akun.simpanPengguna(id, nama, username, peran, aktif, password)
                k.kembali()
            }
        },
    ) {
        Bidang("Nama", nama, { nama = it }, galat = pelaksana.galat["nama"])
        Bidang("Nama pengguna", username, { username = it }, galat = pelaksana.galat["username"], bantuan = "Dipakai untuk masuk")
        Bidang(
            if (id == 0L) "Password" else "Password baru",
            password,
            { password = it },
            galat = pelaksana.galat["password"],
            bantuan = if (id == 0L) "Paling sedikit 8 karakter" else "Kosongkan jika tidak diganti",
            papanKetik = KeyboardType.Password,
        )
        if (sendiri) {
            Penjelasan("Peran: ${peran.label}. Akun sendiri tidak bisa diganti perannya, dinonaktifkan, atau dihapus.")
        } else {
            Pilihan(
                "Peran",
                peran.label,
                Peran.entries.filter { it != Peran.PEMILIK },
                { it.label },
                { peran = it },
                galat = pelaksana.galat["peran"],
            )
            if (id != 0L) {
                Sakelar("Aktif (boleh masuk)", aktif) { aktif = it }
                TombolHapus("Hapus akun") { hapus = true }
            }
        }
    }
    if (hapus) {
        Konfirmasi("Hapus akun?", "Akun $nama akan dihapus.", "Hapus", batal = { hapus = false }) {
            hapus = false
            pelaksana.jalankan {
                k.w.akun.hapusPengguna(id)
                k.kembali()
            }
        }
    }
}
