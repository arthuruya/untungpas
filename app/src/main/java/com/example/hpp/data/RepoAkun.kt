package com.example.hpp.data

import androidx.room.withTransaction
import com.example.hpp.domain.Aksi
import com.example.hpp.domain.AturanDilanggar
import com.example.hpp.domain.AturanPengguna
import com.example.hpp.domain.Izin
import com.example.hpp.domain.KataSandi
import com.example.hpp.domain.KodePemulihan
import com.example.hpp.domain.Peran
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class RepoAkun(private val db: BasisData, private val sesi: Sesi) {
    fun pantau(id: Long): Flow<Pengguna?> = db.pengguna().pantau(id)

    suspend fun masuk(username: String, password: String) {
        val akun = db.pengguna().denganUsername(username.trim().lowercase())
        val cocok = akun != null && withContext(Dispatchers.Default) { KataSandi.cocok(password, akun.passwordHash) }
        if (akun == null || !cocok) throw AturanDilanggar("password", "Nama pengguna atau password salah.")
        if (!akun.aktif) throw AturanDilanggar("password", "Akun ini Nonaktif. Hubungi Pemilik.")
        sesi.masuk(akun.id)
    }

    fun keluar() = sesi.keluar()

    fun cobaDataContoh() = sesi.tandaiPilihanAwal(pakaiDataContoh = true)

    /**
     * "Mulai usaha saya": erases every row, Data contoh and demo accounts included,
     * and creates the first Pemilik. Returns the Kode pemulihan, shown only now.
     * Free on first launch; afterwards only a signed-in Pemilik may do it.
     */
    suspend fun mulaiUsahaSaya(nama: String, username: String, password: String): String {
        if (sesi.sudahPilihAwal.value) Izin.wajib(sesi.pelaku(), Aksi.HAPUS_DATA_CONTOH)
        val namaBersih = nama.trim()
        val usernameBersih = username.trim().lowercase()
        if (namaBersih.isEmpty()) throw AturanDilanggar("nama", "Isi nama Anda.")
        if (!usernameBersih.matches(POLA_USERNAME)) {
            throw AturanDilanggar("username", "3 sampai 30 huruf kecil, angka, titik, atau garis bawah.")
        }
        AturanPengguna.periksaPassword(password)

        val kode = KodePemulihan.buat()
        val akun = withContext(Dispatchers.Default) {
            Pengguna(
                nama = namaBersih,
                username = usernameBersih,
                passwordHash = KataSandi.buatHash(password),
                peran = Peran.PEMILIK,
                kodePemulihanHash = KataSandi.buatHash(KodePemulihan.rapikan(kode)),
            )
        }
        val id = db.withTransaction {
            val sql = db.openHelper.writableDatabase
            // Children first, so the RESTRICT foreign keys hold.
            URUTAN_HAPUS.forEach { sql.execSQL("DELETE FROM $it") }
            sql.execSQL("DELETE FROM sqlite_sequence")
            db.pengguna().tambah(akun)
        }
        sesi.tandaiPilihanAwal(pakaiDataContoh = false)
        sesi.masuk(id)
        return kode
    }

    /** Lupa password: only the Pemilik has a Kode pemulihan. */
    suspend fun pulihkanPassword(username: String, kode: String, passwordBaru: String) {
        AturanPengguna.periksaPassword(passwordBaru)
        val akun = db.pengguna().denganUsername(username.trim().lowercase())
        val hash = akun?.takeIf { it.peran == Peran.PEMILIK && it.aktif }?.kodePemulihanHash
        val cocok = hash != null &&
            withContext(Dispatchers.Default) { KataSandi.cocok(KodePemulihan.rapikan(kode), hash) }
        if (akun == null || !cocok) throw AturanDilanggar("kode", "Nama pengguna atau kode pemulihan salah.")

        val baru = withContext(Dispatchers.Default) { KataSandi.buatHash(passwordBaru) }
        db.withTransaction {
            db.pengguna().ubah(akun.copy(passwordHash = baru))
            db.catat(akun.id, "ubah_user", "pengguna", akun.id, "Password dipulihkan dengan kode pemulihan")
        }
    }

    private companion object {
        val POLA_USERNAME = Regex("[a-z0-9._]{3,30}")
        val URUTAN_HAPUS = listOf(
            "log_aktivitas", "pemakaian_bahan", "baris_tenaga_kerja", "bop_item", "batch_produksi",
            "resep_bahan", "resep_tenaga_kerja", "resep_bop_item", "resep",
            "bahan_baku", "produk", "pengguna",
        )
    }
}
