package com.example.hpp.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.hpp.Wadah

/** First launch, sign-in, or the app itself. */
@Composable
fun UntungPas(w: Wadah) {
    val sudahPilih by w.sesi.sudahPilihAwal.collectAsState()
    val penggunaId by w.sesi.penggunaId.collectAsState()
    val dataContoh by w.sesi.dataContoh.collectAsState()
    var buatUsaha by rememberSaveable { mutableStateOf(false) }
    var kodeBaru by rememberSaveable { mutableStateOf<String?>(null) }
    val pelaksana = ingatPelaksana()

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val kode = kodeBaru
        when {
            kode != null -> TampilKode(kode) { kodeBaru = null }
            buatUsaha -> UsahaBaru({ buatUsaha = false }, pelaksana) { nama, username, password ->
                pelaksana.jalankan {
                    kodeBaru = w.akun.mulaiUsahaSaya(nama, username, password)
                    buatUsaha = false
                }
            }
            !sudahPilih -> PilihanAwal(w.akun::cobaDataContoh) { buatUsaha = true }
            penggunaId == 0L -> Masuk(w, dataContoh)
            else -> {
                val akun = pantau(penggunaId) { w.akun.pantau(penggunaId) }
                when {
                    akun == null -> Unit // loading
                    !akun.aktif -> Masuk(w, dataContoh)
                    // A change of account or role starts the navigation afresh.
                    else -> key(akun.id, akun.peran) { Kerangka(w, akun) { buatUsaha = true } }
                }
            }
        }
    }
}
