package com.example.hpp.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.hpp.domain.Aksi
import com.example.hpp.ui.theme.ModeTema
import com.example.hpp.ui.theme.WarnaTema
import java.time.LocalDate
import kotlin.system.exitProcess

@Composable
private fun <T> Opsi(daftar: List<T>, terpilih: T, label: (T) -> String, pilih: (T) -> Unit) {
    daftar.forEach { satu ->
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .selectable(selected = satu == terpilih, role = Role.RadioButton) { pilih(satu) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = satu == terpilih, onClick = null)
            Text(label(satu), modifier = Modifier.padding(start = 12.dp))
        }
    }
}

/** A restore replaces the open database, so the app starts again from scratch. */
private fun mulaiUlang(context: Context) {
    val awal = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
    context.startActivity(Intent.makeRestartActivityTask(awal.component))
    exitProcess(0)
}

@Composable
fun Pengaturan(k: Konteks) {
    val warnaTersimpan by k.w.sesi.warna.collectAsState()
    val modeTersimpan by k.w.sesi.mode.collectAsState()
    val dataContoh by k.w.sesi.dataContoh.collectAsState()
    var yakinPulihkan by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val pelaksana = ingatPelaksana()

    val simpan = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        if (uri != null) {
            pelaksana.jalankan {
                k.w.cadangan.cadangkan(uri)
                pelaksana.pesan = "Backup tersimpan."
            }
        }
    }
    val buka = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pelaksana.jalankan {
                k.w.cadangan.periksa(uri)
                yakinPulihkan = true
            }
        }
    }

    Layar("Pengaturan", kembali = k.kembali, pelaksana = pelaksana) {
        Judul("Warna")
        Opsi(WarnaTema.entries, WarnaTema.dari(warnaTersimpan), { it.label }) { k.w.sesi.pilihWarna(it.name) }
        Judul("Mode tampilan")
        Opsi(ModeTema.entries, ModeTema.dari(modeTersimpan), { it.label }) { k.w.sesi.pilihMode(it.name) }

        if (k.boleh(Aksi.BACKUP_PULIHKAN)) {
            Judul(
                "Backup dan pulihkan",
                "Backup adalah salinan seluruh data. Berkasnya tidak terkunci: simpan di tempat yang aman.",
            )
            TombolLain("Simpan backup") { simpan.launch("untungpas-${LocalDate.now()}.db") }
            TombolLain("Pulihkan dari backup") { buka.launch(arrayOf("*/*")) }
        }
        if (dataContoh && k.boleh(Aksi.HAPUS_DATA_CONTOH)) {
            Judul("Data contoh", "Hapus Roti Bu Sari beserta akun demo, lalu buat akun Pemilik milik Anda.")
            TombolLain("Mulai usaha saya", k.mulaiUsahaSaya)
        }
    }
    if (yakinPulihkan) {
        Konfirmasi(
            "Pulihkan data?",
            "Semua data di HP ini diganti dengan isi backup. Tindakan ini tidak bisa dibatalkan. " +
                "Aplikasi dibuka ulang dan Anda perlu masuk lagi.",
            "Ganti data",
            batal = { yakinPulihkan = false },
        ) {
            yakinPulihkan = false
            pelaksana.jalankan {
                k.w.cadangan.pulihkan()
                mulaiUlang(context)
            }
        }
    }
}
