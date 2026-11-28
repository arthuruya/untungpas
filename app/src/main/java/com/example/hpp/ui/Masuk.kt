package com.example.hpp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import com.example.hpp.Wadah

@Composable
fun PilihanAwal(cobaContoh: () -> Unit, mulaiSendiri: () -> Unit) {
    Layar("UntungPas", aksiUtama = "Mulai usaha saya", padaAksiUtama = mulaiSendiri) {
        Text("Hitung modal per produk dan harga jual yang pas.", style = MaterialTheme.typography.titleLarge)
        Text(
            "UntungPas menghitung HPP (Harga Pokok Produksi), yaitu seluruh biaya membuat satu produk, " +
                "lalu menyarankan harga jualnya. Semua data tersimpan di HP ini, tanpa internet.",
        )
        Kartu(klik = cobaContoh) {
            Text("Coba data contoh", style = MaterialTheme.typography.titleMedium)
            Text("Lihat-lihat dulu memakai usaha fiktif Roti Bu Sari.")
        }
        Penjelasan("Mulai usaha saya: data kosong dan akun Pemilik milik Anda.")
    }
}

@Composable
fun UsahaBaru(kembali: () -> Unit, pelaksana: Pelaksana, buat: (nama: String, username: String, password: String) -> Unit) {
    var nama by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var ulang by rememberSaveable { mutableStateOf("") }
    var yakin by rememberSaveable { mutableStateOf(false) }
    BackHandler(onBack = kembali)

    Layar(
        "Buat akun Pemilik",
        kembali = kembali,
        aksiUtama = "Buat akun",
        pelaksana = pelaksana,
        padaAksiUtama = {
            if (password == ulang) yakin = true else pelaksana.galat = mapOf("ulang" to "Password tidak sama.")
        },
    ) {
        Bidang("Nama Anda", nama, { nama = it }, galat = pelaksana.galat["nama"])
        Bidang(
            "Nama pengguna", username, { username = it },
            galat = pelaksana.galat["username"], bantuan = "Dipakai untuk masuk, misalnya: sari",
        )
        Bidang(
            "Password", password, { password = it },
            galat = pelaksana.galat["password"], bantuan = "Paling sedikit 8 karakter",
            papanKetik = KeyboardType.Password,
        )
        Bidang("Ulangi password", ulang, { ulang = it }, galat = pelaksana.galat["ulang"], papanKetik = KeyboardType.Password)
    }
    if (yakin) {
        Konfirmasi(
            "Mulai usaha sendiri?",
            "Semua data contoh dan akun demo akan dihapus. Tindakan ini tidak bisa dibatalkan.",
            "Hapus dan buat akun",
            batal = { yakin = false },
        ) {
            yakin = false
            buat(nama, username, password)
        }
    }
}

/** Shown once, right after the Pemilik account is created. */
@Composable
fun TampilKode(kode: String, selesai: () -> Unit) {
    var dicatat by rememberSaveable { mutableStateOf(false) }
    BackHandler {} // leaving would lose the code for good
    Layar(
        "Kode pemulihan",
        aksiUtama = if (dicatat) "Lanjutkan" else null,
        padaAksiUtama = selesai,
    ) {
        Text("Catat kode ini dan simpan di tempat aman. Kode hanya ditampilkan sekali.")
        Kartu { Text(kode, style = MaterialTheme.typography.headlineSmall) }
        Penjelasan("Jika lupa password, kode ini dipakai untuk membuat password baru.")
        Sakelar("Sudah saya catat", dicatat) { dicatat = it }
    }
}

@Composable
fun Masuk(w: Wadah, dataContoh: Boolean) {
    var lupa by rememberSaveable { mutableStateOf(false) }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val pelaksana = ingatPelaksana()

    if (lupa) {
        LupaPassword(w) { lupa = false }
        return
    }
    Layar(
        "Masuk",
        aksiUtama = "Masuk",
        pelaksana = pelaksana,
        padaAksiUtama = { pelaksana.jalankan { w.akun.masuk(username, password) } },
    ) {
        Bidang("Nama pengguna", username, { username = it })
        Bidang(
            "Password", password, { password = it },
            galat = pelaksana.galat["password"], papanKetik = KeyboardType.Password,
        )
        TextButton(onClick = { lupa = true }) { Text("Lupa password?") }
        if (dataContoh) {
            Kartu {
                Text("Akun demo", style = MaterialTheme.typography.titleMedium)
                Text("Nama pengguna: pemilik, operator, keuangan, atau manajer")
                Text("Password: contoh123")
            }
        }
    }
}

@Composable
private fun LupaPassword(w: Wadah, kembali: () -> Unit) {
    var username by rememberSaveable { mutableStateOf("") }
    var kode by rememberSaveable { mutableStateOf("") }
    var baru by rememberSaveable { mutableStateOf("") }
    val pelaksana = ingatPelaksana()
    BackHandler(onBack = kembali)

    Layar(
        "Lupa password",
        kembali = kembali,
        aksiUtama = "Simpan password baru",
        pelaksana = pelaksana,
        padaAksiUtama = {
            pelaksana.jalankan {
                w.akun.pulihkanPassword(username, kode, baru)
                kembali()
            }
        },
    ) {
        Text("Khusus Pemilik. Akun lain: minta Pemilik mengatur ulang password Anda.")
        Bidang("Nama pengguna", username, { username = it })
        Bidang("Kode pemulihan", kode, { kode = it }, galat = pelaksana.galat["kode"])
        Bidang(
            "Password baru", baru, { baru = it },
            galat = pelaksana.galat["password"], papanKetik = KeyboardType.Password,
        )
    }
}
