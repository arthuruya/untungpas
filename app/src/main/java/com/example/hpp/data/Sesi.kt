package com.example.hpp.data

import android.content.Context
import androidx.core.content.edit
import com.example.hpp.domain.AksesDitolak
import com.example.hpp.domain.Pelaku
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Who is signed in, and whether the first-launch choice has been made. */
class Sesi(context: Context, private val db: BasisData, nama: String = "sesi") {
    private val simpanan = context.applicationContext.getSharedPreferences(nama, Context.MODE_PRIVATE)
    private val masukSebagai = MutableStateFlow(simpanan.getLong(ID, 0))
    private val awalSelesai = MutableStateFlow(simpanan.getBoolean(AWAL, false))
    private val contoh = MutableStateFlow(simpanan.getBoolean(CONTOH, true))

    /** 0 when nobody is signed in. */
    val penggunaId: StateFlow<Long> = masukSebagai.asStateFlow()
    val sudahPilihAwal: StateFlow<Boolean> = awalSelesai.asStateFlow()

    /** True while the database still holds the Data contoh. */
    val dataContoh: StateFlow<Boolean> = contoh.asStateFlow()

    private val warnaTema = MutableStateFlow(simpanan.getString(WARNA, null).orEmpty())
    private val modeTema = MutableStateFlow(simpanan.getString(MODE, null).orEmpty())

    /** Theme choices of this device, as enum names; empty means the default. */
    val warna: StateFlow<String> = warnaTema.asStateFlow()
    val mode: StateFlow<String> = modeTema.asStateFlow()

    fun pilihWarna(nama: String) {
        simpanan.edit { putString(WARNA, nama) }
        warnaTema.value = nama
    }

    fun pilihMode(nama: String) {
        simpanan.edit { putString(MODE, nama) }
        modeTema.value = nama
    }

    /** After a restore: the database is another one, so sign in again. Written before the restart. */
    fun setelahPulihkan() = simpanan.edit(commit = true) {
        putLong(ID, 0)
        putBoolean(AWAL, true)
        putBoolean(CONTOH, false)
    }

    fun masuk(id: Long) {
        simpanan.edit { putLong(ID, id) }
        masukSebagai.value = id
    }

    fun keluar() = masuk(0)

    fun tandaiPilihanAwal(pakaiDataContoh: Boolean) {
        simpanan.edit {
            putBoolean(AWAL, true)
            putBoolean(CONTOH, pakaiDataContoh)
        }
        contoh.value = pakaiDataContoh
        awalSelesai.value = true
    }

    /**
     * The signed-in Pengguna, read from the database each time so that a changed
     * role or a Nonaktif account takes effect at once.
     */
    suspend fun pelaku(): Pelaku {
        val akun = db.pengguna().ambil(masukSebagai.value)?.takeIf { it.aktif }
            ?: throw AksesDitolak("Silakan masuk kembali.")
        return Pelaku(akun.id, akun.peran)
    }

    private companion object {
        const val ID = "pengguna_id"
        const val AWAL = "pilihan_awal"
        const val CONTOH = "data_contoh"
        const val WARNA = "warna_tema"
        const val MODE = "mode_tema"
    }
}

private val formatWaktu = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

fun sekarang(): String = LocalDateTime.now().format(formatWaktu)

suspend fun BasisData.catat(
    penggunaId: Long,
    aksi: String,
    jenis: String,
    subjekId: Long,
    keterangan: String? = null,
) = log().tambah(
    LogAktivitas(
        penggunaId = penggunaId,
        aksi = aksi,
        subjekJenis = jenis,
        subjekId = subjekId,
        keterangan = keterangan,
        dibuatPada = sekarang(),
    ),
)
